#!/usr/bin/env bash
# 백엔드(Fly.io yogijjeum-api) 메모리·재시작·지연·오류 검사. 문제가 있으면 디스코드로 알린다.
# GitHub Actions(.github/workflows/memory-check.yml)가 1시간마다 돌린다. 손으로도 돌릴 수 있다.
#
# 보는 것
#   1. 메모리 사용률이 MEMORY_ALERT_PERCENT(기본 95%) 이상인지 (Fly 지표)
#      자바는 힙 상한까지 메모리를 잡아 두고 잘 안 놓아서 88~92% 에서 머무는 게 정상이다. 그래서 95% 로 둔다
#   1-1. 스왑을 SWAP_ALERT_MB(기본 150MB) 이상 쓰는지. 메모리가 정말 모자라 디스크로 버티고 있다는 뜻이다
#   2. 최근 LOOKBACK_MINUTES(기본 65분) 안에 서버가 스스로 죽은 적이 있는지 (OOM 이면 따로 표시)
#   3. 지금 /actuator/health 가 UP 인지
#   4. 지연: 최근 WINDOW_MINUTES(기본 60분) 동안
#      - 5초 넘게 걸린 요청이 한 건이라도 있거나
#      - 1초 넘게 걸린 요청이 SLOW_MIN_COUNT(기본 5)건 이상이고 전체의 SLOW_ALERT_PERCENT(기본 5%) 이상인지
#      p99 는 메시지에 같이 적기만 한다. 요청이 시간당 수십 건이라 p99 가 사실상 가장 느린 한 건이고,
#      Fly 구간이 1초·5초로 넓어 1~5초 사이 한 건이 p99 2.4~4초로 부풀어 보인다(2026-12-16·18 오탐).
#      Neon 이 5분 쉬면 잠들어서(PR #54) 쉬다 온 첫 요청은 DB 를 깨우느라 1~2초 걸린다. 몇 판마다 한 건이라 넘긴다
#      요청이 MIN_REQUESTS(기본 50) 보다 적으면 비율 검사는 건너뛴다(5초 넘은 요청은 그래도 본다)
#   5. 오류: 같은 시간 동안 5xx 비율이 ERROR_ALERT_PERCENT(기본 2%) 이상이고 MIN_ERRORS(기본 5)건 이상인지
#      Fly 앞단(edge) 기준으로 센다. 서버가 죽어 있을 때 Fly 가 대신 돌려준 502 도 잡힌다
#   6. CPU: 같은 시간 동안 CPU 스로틀(제한)이 한 번이라도 걸렸는지
#      shared-cpu 는 평소 6.25% 만 보장받고 모아 둔 크레딧(balance)으로 더 쓴다. 크레딧이 바닥나면 Fly 가
#      6.25% 로 묶어서 서버는 살아 있는데 모든 응답이 느려진다. 크레딧 양은 재시작 직후 낮게 시작해
#      잘못 울리기 쉬워서 알림 기준으로 쓰지 않고 메시지에 같이 적기만 한다
#   7. DB 커넥션 풀: 같은 시간 동안 풀이 다 찼는지(동시 사용 = 최대), 기다리다 포기했는지(timeout)
#      기다린 요청(pending)만으로는 울리지 않는다. 쉬는 연결을 30초 뒤 닫아서(minimum-idle 0, Neon 이 잠들게)
#      다음 요청은 새 연결을 만드는 0.7초쯤 pending 으로 잡힌다. 풀이 모자란 게 아니다 (2026-12-09 오탐)
#      서버가 /actuator/prometheus(관리 포트 9091)로 내보내고 Fly 가 fly.toml [metrics] 로 읽어 간 값이다
#
# 환경 변수
#   FLY_METRICS_TOKEN    Fly 읽기 전용 토큰 (fly tokens create readonly personal). 필수
#   DISCORD_WEBHOOK_URL  디스코드 웹후크 주소. 없으면 알림 대신 화면에만 찍는다
# 배경: docs/incidents/2026-12-08-backend-oom.md
set -euo pipefail

APP="${FLY_APP:-yogijjeum-api}"
ORG="${FLY_ORG:-personal}"
THRESHOLD="${MEMORY_ALERT_PERCENT:-95}"
SWAP_THRESHOLD_MB="${SWAP_ALERT_MB:-150}"
LOOKBACK_MINUTES="${LOOKBACK_MINUTES:-65}"
WINDOW_MINUTES="${WINDOW_MINUTES:-60}"
SLOW_MIN_COUNT="${SLOW_MIN_COUNT:-5}"
SLOW_ALERT_PERCENT="${SLOW_ALERT_PERCENT:-5}"
ERROR_ALERT_PERCENT="${ERROR_ALERT_PERCENT:-2}"
MIN_REQUESTS="${MIN_REQUESTS:-50}"
MIN_ERRORS="${MIN_ERRORS:-5}"
HEALTH_URL="${HEALTH_URL:-https://api.yogijjeum.com/actuator/health}"

: "${FLY_METRICS_TOKEN:?FLY_METRICS_TOKEN 이 필요합니다}"
# fly tokens create 결과는 "FlyV1 " 로 시작한다. 그 앞부분이 없으면 붙인다
case "$FLY_METRICS_TOKEN" in
  FlyV1\ *) AUTH="$FLY_METRICS_TOKEN" ;;
  *) AUTH="FlyV1 $FLY_METRICS_TOKEN" ;;
esac

problems=()

# Fly 지표(Prometheus)에 질의해 첫 값만 돌려준다. 못 읽거나 비어 있으면 빈 문자열
prom() {
  curl -sS --fail -G -H "Authorization: $AUTH" \
    "https://api.fly.io/prometheus/$ORG/api/v1/query" --data-urlencode "query=$1" |
    jq -r '.data.result[0].value[1] // empty' 2>/dev/null || true
}

# 1. 메모리 사용률 (머신 안에서 쓸 수 있는 메모리 대비 쓰는 양)
query="max((fly_instance_memory_mem_total{app=\"$APP\"} - fly_instance_memory_mem_available{app=\"$APP\"}) / fly_instance_memory_mem_total{app=\"$APP\"}) * 100"
mem_json=$(curl -sS --fail -G -H "Authorization: $AUTH" \
  "https://api.fly.io/prometheus/$ORG/api/v1/query" --data-urlencode "query=$query") || {
  problems+=("Fly 지표를 읽지 못했어요 (토큰 확인)")
  mem_json=""
}
if [ -n "$mem_json" ]; then
  mem=$(jq -r '.data.result[0].value[1] // empty' <<<"$mem_json")
  if [ -n "$mem" ]; then
    mem_int=$(printf '%.0f' "$mem")
    echo "메모리 사용률: ${mem_int}%"
    if [ "$mem_int" -ge "$THRESHOLD" ]; then
      problems+=("메모리 사용률 ${mem_int}% (기준 ${THRESHOLD}%). 곧 OOM 으로 죽을 수 있어요")
    fi
  else
    problems+=("메모리 지표가 비어 있어요 (서버가 꺼져 있나요?)")
  fi
fi

# 1-1. 스왑 사용량 (스왑이 꺼져 있으면 0)
swap_query="max(fly_instance_memory_swap_total{app=\"$APP\"} - fly_instance_memory_swap_free{app=\"$APP\"}) / 1048576"
swap_json=$(curl -sS --fail -G -H "Authorization: $AUTH" \
  "https://api.fly.io/prometheus/$ORG/api/v1/query" --data-urlencode "query=$swap_query") || swap_json='{}'
swap=$(jq -r '.data.result[0].value[1] // empty' <<<"$swap_json")
if [ -n "$swap" ]; then
  swap_int=$(printf '%.0f' "$swap")
  echo "스왑 사용: ${swap_int}MB"
  if [ "$swap_int" -ge "$SWAP_THRESHOLD_MB" ]; then
    problems+=("스왑을 ${swap_int}MB 쓰고 있어요 (기준 ${SWAP_THRESHOLD_MB}MB). 메모리가 모자라 디스크로 버티는 중이라 느려질 수 있어요")
  fi
fi

# 2. 최근에 스스로 죽은 적 (사람이 끈 것·배포는 requested_stop=true 라 빠진다)
since_ms=$(( ($(date +%s) - LOOKBACK_MINUTES * 60) * 1000 ))
machines=$(curl -sS --fail -H "Authorization: $AUTH" "https://api.machines.dev/v1/apps/$APP/machines") || {
  problems+=("Fly 머신 정보를 읽지 못했어요 (토큰 확인)")
  machines="[]"
}
exits=$(jq -r --argjson since "$since_ms" '
  .[] | .id as $id | (.events // [])[]
  | select(.type == "exit" and .timestamp >= $since)
  | .request.exit_event // {} | select(.requested_stop != true)
  | "\($id) \(.exited_at // "?") exit_code=\(.exit_code // "?") \(if .oom_killed then "OOM(메모리 부족)" else "" end)"
' <<<"$machines")
if [ -n "$exits" ]; then
  while IFS= read -r line; do
    problems+=("서버가 스스로 죽고 다시 떴어요: $line")
  done <<<"$exits"
fi

# 4·5. 최근 한 시간 요청 수, 5xx 수, p99 지연
w="${WINDOW_MINUTES}m"
total=$(prom "sum(increase(fly_edge_http_responses_count{app=\"$APP\"}[$w]))")
errors=$(prom "sum(increase(fly_edge_http_responses_count{app=\"$APP\",status=~\"5..\"}[$w]))")
p99=$(prom "histogram_quantile(0.99, sum by (le) (rate(fly_app_http_response_time_seconds_bucket{app=\"$APP\"}[$w])))")
total_int=$(printf '%.0f' "${total:-0}")
errors_int=$(printf '%.0f' "${errors:-0}")
echo "최근 ${WINDOW_MINUTES}분 요청: ${total_int}건, 5xx: ${errors_int}건"
if [ "$total_int" -gt 0 ]; then
  error_pct=$(awk -v e="$errors_int" -v t="$total_int" 'BEGIN{printf "%.1f", e*100/t}')
  echo "5xx 비율: ${error_pct}%"
  if [ "$errors_int" -ge "$MIN_ERRORS" ] &&
     awk -v p="$error_pct" -v th="$ERROR_ALERT_PERCENT" 'BEGIN{exit !(p >= th)}'; then
    problems+=("5xx 오류 ${errors_int}건 / 요청 ${total_int}건 (${error_pct}%, 기준 ${ERROR_ALERT_PERCENT}%). 서버가 죽었거나 에러를 내고 있어요")
  fi
fi
# 구간 경계(le)는 0.5·1·5·15초... 라서 1초·5초 넘은 요청 수를 센다
over1=$(prom "sum(increase(fly_app_http_response_time_seconds_count{app=\"$APP\"}[$w])) - sum(increase(fly_app_http_response_time_seconds_bucket{app=\"$APP\",le=\"1\"}[$w]))")
over5=$(prom "sum(increase(fly_app_http_response_time_seconds_count{app=\"$APP\"}[$w])) - sum(increase(fly_app_http_response_time_seconds_bucket{app=\"$APP\",le=\"5\"}[$w]))")
over1_int=$(printf '%.0f' "${over1:-0}")
over5_int=$(printf '%.0f' "${over5:-0}")
p99_note=""
if [ -n "$p99" ] && [ "$p99" != "NaN" ]; then
  p99_ms=$(awk -v s="$p99" 'BEGIN{printf "%.0f", s*1000}')
  p99_note=", p99 ${p99_ms}ms"
fi
echo "느린 요청: 1초 넘음 ${over1_int}건, 5초 넘음 ${over5_int}건${p99_note}"
if [ "$over5_int" -gt 0 ]; then
  problems+=("응답이 느려요: 5초 넘게 걸린 요청 ${over5_int}건 (최근 ${WINDOW_MINUTES}분 요청 ${total_int}건${p99_note}). DB·메모리(스왑)를 확인해 주세요")
elif [ "$total_int" -ge "$MIN_REQUESTS" ] && [ "$over1_int" -ge "$SLOW_MIN_COUNT" ]; then
  slow_pct=$(awk -v s="$over1_int" -v t="$total_int" 'BEGIN{printf "%.1f", s*100/t}')
  if awk -v p="$slow_pct" -v th="$SLOW_ALERT_PERCENT" 'BEGIN{exit !(p >= th)}'; then
    problems+=("응답이 느려요: 1초 넘게 걸린 요청 ${over1_int}건 / ${total_int}건 (${slow_pct}%, 기준 ${SLOW_MIN_COUNT}건·${SLOW_ALERT_PERCENT}%${p99_note}). DB·메모리(스왑)를 확인해 주세요")
  fi
fi

# 6. CPU 스로틀
throttle=$(prom "sum(increase(fly_instance_cpu_throttle{app=\"$APP\"}[$w]))")
cpu_busy=$(prom "sum(rate(fly_instance_cpu{app=\"$APP\",mode!=\"idle\"}[$w]))")
cpu_balance=$(prom "max(fly_instance_cpu_balance{app=\"$APP\"})")
echo "CPU 사용률(평균): $(printf '%.1f' "${cpu_busy:-0}")%, 크레딧: $(printf '%.0f' "${cpu_balance:-0}"), 스로틀: $(printf '%.1f' "${throttle:-0}")"
if awk -v t="${throttle:-0}" 'BEGIN{exit !(t > 0)}'; then
  problems+=("CPU 스로틀이 걸렸어요 (최근 ${WINDOW_MINUTES}분 평균 사용률 $(printf '%.1f' "${cpu_busy:-0}")%, 남은 크레딧 $(printf '%.0f' "${cpu_balance:-0}")). 공유 CPU 크레딧이 바닥나 응답이 느려질 수 있어요")
fi

# 7. DB 커넥션 풀 (지표가 아직 없으면 건너뛴다)
pool_max=$(prom "max(hikaricp_connections_max{app=\"$APP\"})")
if [ -n "$pool_max" ]; then
  pending_max=$(prom "max(max_over_time(hikaricp_connections_pending{app=\"$APP\"}[$w]))")
  active_max=$(prom "max(max_over_time(hikaricp_connections_active{app=\"$APP\"}[$w]))")
  timeouts=$(prom "sum(increase(hikaricp_connections_timeout_total{app=\"$APP\"}[$w]))")
  acquire_avg=$(prom "sum(rate(hikaricp_connections_acquire_seconds_sum{app=\"$APP\"}[$w])) / sum(rate(hikaricp_connections_acquire_seconds_count{app=\"$APP\"}[$w]))")
  pending_int=$(printf '%.0f' "${pending_max:-0}")
  timeouts_int=$(printf '%.0f' "${timeouts:-0}")
  acquire_ms=$(awk -v s="${acquire_avg:-0}" 'BEGIN{ if (s != s+0 || s == "NaN") s = 0; printf "%.0f", s*1000 }')
  create_max=$(prom "max(max_over_time(hikaricp_connections_creation_seconds_max{app=\"$APP\"}[$w]))")
  echo "새 연결 만드는 데 최대 $(awk -v s="${create_max:-0}" 'BEGIN{printf "%.0f", s*1000}')ms"
  echo "커넥션 풀: 최대 동시 사용 $(printf '%.0f' "${active_max:-0}")/$(printf '%.0f' "$pool_max"), 기다린 요청 최대 ${pending_int}, 포기 ${timeouts_int}번, 연결 받는 데 평균 ${acquire_ms}ms"
  if [ "$timeouts_int" -gt 0 ]; then
    problems+=("DB 연결을 기다리다 포기한 요청이 ${timeouts_int}번 있어요. 커넥션 풀($(printf '%.0f' "$pool_max")개)이 모자라거나 DB 가 멈췄어요")
  elif [ "$pending_int" -gt 0 ] && [ "$(printf '%.0f' "${active_max:-0}")" -ge "$(printf '%.0f' "$pool_max")" ]; then
    problems+=("DB 커넥션 풀 $(printf '%.0f' "$pool_max")개가 다 차서 기다린 요청이 있어요 (최대 ${pending_int}개 대기). 느린 쿼리나 풀 크기를 확인해 주세요")
  fi
fi

# 3. 지금 살아 있는지
if ! curl -sS --fail --max-time 10 "$HEALTH_URL" | grep -q '"UP"'; then
  problems+=("지금 상태 확인($HEALTH_URL)이 실패해요")
fi

if [ ${#problems[@]} -eq 0 ]; then
  echo "문제 없음"
  exit 0
fi

message="🚨 **요기쯤 백엔드 경고** ($APP)"
for p in "${problems[@]}"; do message+=$'\n'"- $p"; done
message+=$'\n'"확인: \`fly machine status -a $APP\`, https://fly.io/apps/$APP/monitoring"
echo "$message"

if [ -n "${DISCORD_WEBHOOK_URL:-}" ]; then
  jq -n --arg content "$message" '{content: $content}' |
    curl -sS --fail -H 'Content-Type: application/json' -d @- "$DISCORD_WEBHOOK_URL" >/dev/null
  echo "디스코드로 보냄"
fi
