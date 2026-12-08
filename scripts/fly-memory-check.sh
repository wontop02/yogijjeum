#!/usr/bin/env bash
# 백엔드(Fly.io yogijjeum-api) 메모리·재시작 검사. 문제가 있으면 디스코드로 알린다.
# GitHub Actions(.github/workflows/memory-check.yml)가 1시간마다 돌린다. 손으로도 돌릴 수 있다.
#
# 보는 것
#   1. 메모리 사용률이 MEMORY_ALERT_PERCENT(기본 95%) 이상인지 (Fly 지표)
#      자바는 힙 상한까지 메모리를 잡아 두고 잘 안 놓아서 88~92% 에서 머무는 게 정상이다. 그래서 95% 로 둔다
#   1-1. 스왑을 SWAP_ALERT_MB(기본 150MB) 이상 쓰는지. 메모리가 정말 모자라 디스크로 버티고 있다는 뜻이다
#   2. 최근 LOOKBACK_MINUTES(기본 65분) 안에 서버가 스스로 죽은 적이 있는지 (OOM 이면 따로 표시)
#   3. 지금 /actuator/health 가 UP 인지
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
HEALTH_URL="${HEALTH_URL:-https://api.yogijjeum.com/actuator/health}"

: "${FLY_METRICS_TOKEN:?FLY_METRICS_TOKEN 이 필요합니다}"
# fly tokens create 결과는 "FlyV1 " 로 시작한다. 그 앞부분이 없으면 붙인다
case "$FLY_METRICS_TOKEN" in
  FlyV1\ *) AUTH="$FLY_METRICS_TOKEN" ;;
  *) AUTH="FlyV1 $FLY_METRICS_TOKEN" ;;
esac

problems=()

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
