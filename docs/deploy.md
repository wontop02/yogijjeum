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
fly deploy --ha=false              # 서버 1대만 (기본은 2대라 비용이 두 배)
fly certs add api.yogijjeum.com        # 안내되는 DNS 레코드를 Cloudflare DNS에 추가
```

- 서버는 항상 1대 켜 둔다(`min_machines_running = 1`). 매일 첫 접속이 느려지지 않게 하려고.
- 상태 확인: `https://api.yogijjeum.com/actuator/health`
- CORS 허용 주소는 `fly.toml`의 `CORS_ALLOWED_ORIGINS`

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
