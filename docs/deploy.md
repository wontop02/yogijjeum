# 배포

| 부분 | 어디에 | 주소 |
|---|---|---|
| 도메인 | Cloudflare Registrar | yogijjeum.com |
| 프론트 (`frontend/`) | Cloudflare Pages | https://yogijjeum.com |
| 백엔드 (`backend/`) | Fly.io, 도쿄(nrt) | https://api.yogijjeum.com |
| DB | Neon (PostgreSQL) | |

프론트는 로컬이 아니면 `https://api.yogijjeum.com`으로 요청한다(`frontend/index.html`의 `API_BASE`).
백엔드는 `prod` 프로필로 뜨고, 테이블은 Flyway(`backend/src/main/resources/db/migration`)가 만든다.

## 1. 도메인

1. Cloudflare 대시보드 → Domain Registration → Register Domains → `yogijjeum.com` 구매 (자동 갱신 켜기)
2. 구매하면 DNS도 Cloudflare에서 관리된다.

## 2. DB (Neon)

1. https://neon.tech 가입 → 새 프로젝트, 지역은 아시아(싱가포르 등 가까운 곳)
2. 접속 정보(Connection string)에서 호스트, DB 이름, 사용자, 비밀번호를 확인한다.
3. JDBC 주소 형식: `jdbc:postgresql://<host>/<db>?sslmode=require`

## 3. 백엔드 (Fly.io)

```bash
brew install flyctl
fly auth login
cd backend
fly apps create yogijjeum-api --org personal
cd .. && scripts/fly-set-db.sh && cd backend   # Neon 접속 문자열을 붙여 넣으면 DB_URL·DB_USERNAME·DB_PASSWORD 로 등록 (화면에 안 보임)
# 처음 한 번만 정답 키를 등록한다. 실제 값은 화면·파일·명령 인자에 남기지 않는다.
(
  set +x
  set -euo pipefail
  answer_key="$(openssl rand -base64 32)"
  printf 'PUZZLE_ANSWER_KEY=%s\n' "$answer_key" | fly secrets import --app yogijjeum-api --stage >/dev/null
)
fly deploy --ha=false              # 서버 1대만 (기본은 2대라 비용이 두 배)
fly certs add api.yogijjeum.com        # 안내되는 DNS 레코드를 Cloudflare DNS에 추가
```

### 자동 배포 (GitHub Actions)

정답 선택 방식 변경(결정 015)을 처음 배포하기 전에 사용자가 자기 터미널에서 위의 정답 키 등록 명령을 한 번 실행한다. 32바이트 난수 키를 생성해 `PUZZLE_ANSWER_KEY`로 Fly.io에 등록하며 `--stage`를 사용해 이 단계에서는 배포·서버 재시작을 하지 않는다. 실제 값은 출력·파일 저장·명령 인자 전달을 하지 않는다. 운영 서버는 유효한 키가 없으면 시작하지 않는다.

키는 모든 운영 인스턴스와 재시작에서 같아야 한다. 등록 명령은 새 키를 만들기 때문에 재배포 때마다 실행하지 않는다. 이미 출제한 답은 DB에 남지만, 키를 바꾸면 미출제 순서가 달라진다. 기존 DB를 유지하고 등록한 키로 다음 배포를 진행한다. 배포 뒤에는 문제 번호·날짜·기존 당일 정답이 유지되는지 확인한 다음 저장소 공개 여부를 판단한다.

PR에 `backend/**`나 워크플로가 바뀌면 `.github/workflows/ci.yml`이 백엔드 테스트(`./gradlew test`)를 돌린다.

`main`에 `backend/**`가 바뀐 채로 머지되면 `.github/workflows/deploy-backend.yml`이 같은 테스트(`ci.yml`)를 다시 돌린 뒤 `flyctl deploy --remote-only --ha=false`로 배포한다. Actions 탭에서 `Deploy backend` → Run workflow로 손으로 돌릴 수도 있다.

처음 한 번 배포 토큰을 저장소 비밀값으로 등록한다 (토큰이 화면에 안 보이게 바로 넘긴다, 1년짜리):

```bash
fly tokens create deploy -a yogijjeum-api -x 8760h | gh secret set FLY_API_TOKEN -R wontop02/yogijjeum
```

토큰이 만료되면 같은 명령으로 다시 등록한다. 위의 `fly deploy --ha=false`는 첫 배포나 급할 때만 손으로 쓴다.

- 서버는 항상 1대 켜 둔다(`min_machines_running = 1`). 매일 첫 접속이 느려지지 않게 하려고.
- 상태 확인: `https://api.yogijjeum.com/actuator/health`. 서버가 응답하는지만 보고(`ping`) DB 는 검사하지 않는다. 30초마다 DB 를 건드리면 Neon 이 잠들지 못해 무료 사용량을 다 쓴다 (`docs/incidents/2026-12-18-neon-compute-exhausted.md`)
- CORS 허용 주소는 `fly.toml`의 `CORS_ALLOWED_ORIGINS`

### 에러 추적 (Sentry)

백엔드에서 처리하지 못한 에러(500)를 Sentry에 모아 두고 메일로 알림을 받는다. Fly 로그는 최근 것만 남아서 지나간 에러를 다시 볼 수 없기 때문이다.

- `prod` 프로필에서 `SENTRY_DSN`이 있을 때만 켜진다. 없으면 Sentry만 꺼지고 서버는 그대로 뜬다 (로컬·테스트는 늘 꺼짐).
- 일부러 내는 400(`BadRequestException` 등)은 보내지 않는다.
- 개인정보는 보내지 않는다: 요청 헤더·쿠키·본문·IP를 지우고 주소와 요청 방식만 보낸다 (`SentryConfig`).
- 성능 추적은 쓰지 않는다 (무료 사용량 절약).
- 프론트 자바스크립트 에러는 Sentry 가 아니라 PostHog 에러 추적으로 모은다 (`index.html` 의 `capture_exceptions`, PostHog > Error tracking 에서 본다).
  - 디스코드 알림: PostHog > Error tracking > Configuration > Alerting > New notification > Discord. 새 에러가 생기거나 다시 생길 때 알린다. 디스코드 채널 설정 > 연동 > 웹후크에서 만든 주소를 **PostHog 화면에 직접** 붙여 넣는다 (웹후크 주소도 비밀값이라 채팅·저장소에 남기지 않는다).
- 사용자가 게임을 못 불러오면(`load_failed`) PostHog Destination `불러오기 실패 알림 → 디스코드` 가 알린다. 같은 알림은 30분에 한 번만 보낸다(Trigger options). 서버가 200 을 줘도 브라우저에서 실패하는 경우를 잡는다. 페이지를 떠나며 끊긴 요청은 프론트에서 세지 않는다.
  - 알림은 디스코드 `fe-error` 채널 웹훅으로 간다 (설문 알림 `의견 알림 → 디스코드` 와 다른 웹훅).
  - 처음 불러오는 조회(GET)가 연결 단계에서 실패하면 1초 뒤 한 번 더 시도하고, 그것도 실패해야 `load_failed` 를 남긴다 (PR #52). 답 보내기(POST)는 두 번 세지 않게 다시 하지 않는다.

#### `load_failed` 알림이 오면

알림의 "원래 오류"를 본다.

| 원래 오류 | 뜻 |
|---|---|
| `TypeError: Load failed` (Safari) / `TypeError: Failed to fetch` (Chrome) | 둘 다 같은 뜻이다. **서버에서 응답을 하나도 못 받았다.** 서버가 500 같은 오류라도 응답을 주면 이게 아니라 "서버 오류가 났어요 (500)" 이 뜬다 |
| 없음 | 원래 오류를 남기기 전(PR #48 전) 코드가 캐시에 남은 브라우저다 |

응답을 못 받는 경우는 이렇다.

- 사용자 쪽 연결이 순간 안 됨: 와이파이↔LTE 바뀜, 지하철, 오래 둔 탭·홈 화면 앱을 다시 열어 네트워크가 아직 안 붙음, 브라우저가 이미 닫힌 연결을 다시 씀
- 서버가 죽어서 Fly 가 대신 502 를 줌: 이 응답에는 CORS 허락이 없어 브라우저가 응답을 버린다
- 광고 차단 같은 확장 프로그램이 막음
- 페이지를 떠나며 요청이 취소됨 (지금은 세지 않는다)

서버 탓인지는 이렇게 가린다.

- **서버 탓:** 여러 사람에게 한꺼번에 나고, Fly 에 5xx·재시작이 찍히고, 시간당 점검 알림도 같이 온다. → 메모리·로그를 본다.
- **사용자 쪽 연결:** 한 사람씩 드문드문 나고(예: 12/10·11, 세계 모드 열기 301번 중 3번), 그 시각 Fly 지표가 깨끗하고 경계(edge)에 그 요청 기록도 없다. → 할 일 없다. 자주 늘면 다시 본다.

처음 한 번 설정:

1. https://sentry.io 가입 (무료 Developer 플랜이면 충분)
2. Projects → Create Project → 플랫폼 **Spring Boot** → 이름 `yogijjeum-api`
3. 프로젝트 Settings → Client Keys (DSN) → DSN 복사
4. **자기 터미널에서** 비밀값으로 등록한다 (DSN을 채팅·저장소에 붙여 넣지 않는다):

   ```bash
   cd backend
   fly secrets set SENTRY_DSN='복사한 DSN'
   ```

   비밀값을 넣으면 Fly가 서버를 다시 띄운다. 등록됐는지는 `fly secrets list`로 이름만 확인한다.
5. (권장) 프로젝트 Settings → Security & Privacy에서 **Prevent Storing of IP Addresses** 켜기
6. 알림: 프로젝트 Alerts에서 새 에러(issue)가 생기면 메일로 오게 한다 (기본 알림 규칙이 있으면 그대로 쓴다). 개인 Settings → Notifications에서 메일 수신이 켜져 있는지 확인.

### 메모리·재시작·지연·오류 감시

서버가 메모리 부족(OOM)으로 죽으면 Sentry 에 아무것도 안 남는다. 그래서 GitHub Actions(`.github/workflows/memory-check.yml`)가 1시간마다 `scripts/fly-memory-check.sh` 를 돌린다. 실행 시간은 GitHub 예약 실행이 아니라 Cloudflare Worker `yogijjeum-check-cron`(`workers/check-cron`)의 크론(매시 7분)이 `workflow_dispatch` 로 잡는다. GitHub 예약 실행이 등록 뒤 하루 가까이 한 번도 안 돌았기 때문이다(2026-12-09). 메모리 95% 이상, 스왑 150MB 이상, 최근 스스로 죽은 적, 상태 확인 실패 가운데 하나라도 있으면 디스코드로 알린다. 자바는 힙 상한까지 메모리를 잡아 두고 안 놓아서 88~92% 에서 머무는 게 정상이라 95% 로 둔다. 손으로 돌릴 때(Actions > Memory check > Run workflow) 기준을 낮추면 알림이 가는지 시험할 수 있다. 배경은 [2026-12-08 OOM 기록](incidents/2026-12-08-backend-oom.md).

- 지연·오류도 같은 검사에서 본다. 최근 60분 동안 5초 넘게 걸린 요청이 한 건이라도 있거나, 1초 넘게 걸린 요청이 5건 이상이고 전체의 5% 이상이면(요청 50건 이상일 때만) 느리다고 알린다. p99 는 메시지에 적기만 한다: 요청이 시간당 수십 건이라 p99 가 가장 느린 한 건이 되고, Fly 구간이 1초·5초로 넓어 1~5초 한 건이 p99 2.4~4초로 부풀었다(2026-12-16·18 오탐). Neon 이 잠들 수 있게 된 뒤(PR #54) 쉬다 온 첫 요청은 DB 를 깨우느라 1~2초 걸리는데, 이것만으로는 울리지 않는다. 5xx 비율이 2% 이상이고 5건 이상이면 알린다. 값은 Fly 지표(`fly_app_http_response_time_seconds`, `fly_edge_http_responses_count`)에서 읽는다. 5xx 는 Fly 앞단 기준이라 서버가 죽어 Fly 가 대신 준 502 도 센다. 평소 p99 는 0.8초 안팎이다(2026-12-08, DB 를 쓰는 요청이 0.2~1초).
- CPU 는 스로틀(Fly 가 CPU 를 묶음)이 최근 60분에 한 번이라도 걸리면 알린다(`fly_instance_cpu_throttle`). shared-cpu-1x 는 평소 6.25% 만 보장받고 모아 둔 크레딧으로 더 쓰는데, 크레딧이 바닥나면 묶인다. 평소 사용률은 0.2% 안팎, 스로틀 0번이다(2026-12-08).
- DB 커넥션 풀은 풀이 다 찬 채로 기다린 요청이 있거나(`hikaricp_connections_active` = 최대, `hikaricp_connections_pending` > 0) 기다리다 포기(`hikaricp_connections_timeout_total`)하면 알린다. 기다린 요청만으로는 울리지 않는다: 쉬는 연결을 30초 뒤 닫아서 다음 요청이 새 연결을 만드는 0.6~0.9초 동안 `pending` 으로 잡히기 때문이다(2026-12-09 오탐). 평소 p99 가 0.6~0.9초인 것도 이 새 연결 시간이다. 이 지표는 서버가 관리 포트 9091 의 `/actuator/prometheus` 로 내보내고, Fly 가 `fly.toml` 의 `[metrics]` 로 읽어 가 같은 Fly 지표 저장소에 쌓인다. 9091 은 `http_service` 가 아니라서 인터넷에는 안 열린다(`api.yogijjeum.com/actuator/prometheus` 는 404). 상태 확인 `/actuator/health` 는 지금처럼 8080 에 남겨 둔다(`additional-path`).
- 자바 힙은 머신 메모리의 40%만 쓴다(`Dockerfile` 의 `MaxRAMPercentage`). 스프링 부트는 힙 밖에서도 190MB 쯤 써서 75% 로 두면 넘친다.
- 저장소 비밀값은 **자기 터미널에서** 넣는다:

  ```bash
  fly tokens create readonly personal | gh secret set FLY_METRICS_TOKEN
  gh secret set DISCORD_WEBHOOK_URL
  ```
- Worker 배포와 비밀값 (`workers/check-cron` 폴더에서, 비밀값은 **자기 터미널에서**):

  ```bash
  npx wrangler deploy
  npx wrangler secret put GH_DISPATCH_TOKEN
  npx wrangler secret put DISCORD_WEBHOOK_URL
  ```

  `GH_DISPATCH_TOKEN` 은 GitHub > Settings > Developer settings > Fine-grained tokens 에서 만든다. Repository access 는 `wontop02/yogijjeum` 하나만, Permissions 는 **Actions: Read and write** 하나만 준다. 만료되면 Worker 가 실행을 못 시켰다고 디스코드로 알린다. 그때 새로 만들어 다시 넣는다.

## 4. 프론트 (Cloudflare Pages)

1. Cloudflare 대시보드 → Workers & Pages → Create → Pages → GitHub `wontop02/yogijjeum` 연결
2. 빌드 명령: 없음, 출력 폴더: `frontend`, 배포 브랜치: `main`
3. Custom domains에 `yogijjeum.com`(과 `www.yogijjeum.com`) 추가

## 배포 후 확인

- https://yogijjeum.com 에서 동네·세계 모드가 열리는지
- PostHog '요기쯤 한눈에 보기'에 방문이 찍히는지
- 의견 보내기가 PostHog 'Surveys > 요기쯤 의견함'에 들어오는지

## 현재 상태 (2026-12-03 첫 배포)

- 백엔드: Fly.io 앱 `yogijjeum-api`, 도쿄 1대, https://api.yogijjeum.com (인증서 발급 완료)
- DB: Neon 싱가포르, 풀러 주소 사용
- 프론트: Cloudflare Pages 프로젝트 `yogijjeum`, main 브랜치에 푸시하면 자동 배포
- 도메인: yogijjeum.com, www.yogijjeum.com
