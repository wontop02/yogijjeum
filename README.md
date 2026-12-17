# 요기쯤

매일 하나씩 숨겨진 장소를 지도에서 찾는 게임. 지역을 고를 때마다 정답까지의 거리(중심점 사이, km)를 알려 준다. 방향은 기본으로 알려 주지 않고, 방향 가이드를 켜고 고른 추측에만 정답 쪽을 가리키는 화살표를 보여 준다. 가이드를 쓴 횟수는 결과와 공유 글에 남는다. 게임을 끝내면 결과 아래에 지금까지 기록(며칠 연속 찾았는지, 도전한 날·가이드 없이 찾은 날·가이드 쓰고 찾은 날 수, 평균 시도와 최단 기록)이 보인다. 기록은 브라우저 저장소에만 있다.

| 모드 | 진행 | 주소 |
|---|---|---|
| 동네 | 전국 행정동 3,559개 가운데 정답 동을 찾는다 | `#dong` (기본) |
| 세계 | 1단계: 나라·영토 257개 가운데 정답 나라를 찾는다 → 2단계: 그 나라의 세부 지역(시·군 수준) 가운데 정답 지역을 찾는다 | `#world` |

모드마다 매일 정답이 따로 있다. 세계 모드의 정답은 세부 지역 자료가 있는 183개 나라 안에서 나오고, 183일마다 모든 나라가 한 번씩 나온다. 정답 후보 목록은 `scripts/world-countries.mjs`로 만든다. 실제 출제 순서는 서버 비밀키로 정하며, 이미 출제한 날짜의 답은 DB에 고정한다(결정 015).

## 구조

| 폴더 | 내용 |
|---|---|
| `frontend/` | 웹 화면. 정적 페이지(`index.html` + `data/`의 경계 파일). 정답·거리는 백엔드 API에 묻는다 (로컬에서는 http://localhost:8080) |
| `backend/` | 정답 관리·거리 계산 API. Java 21, Spring Boot 4, Gradle |
| `scripts/` | 경계 데이터 가공(`build-boundaries.sh`, `build-world.sh`), 백엔드용 지역 목록 만들기(`export-regions.mjs`). 세계 모드 나라 목록은 `world-countries.mjs` |
| `docs/` | 문서 (`decisions/`: 무엇을 왜 골랐는지, 결정 하나당 파일 하나) |

## 로컬 실행

백엔드 (http://localhost:8080, 로컬은 메모리 H2 사용):

```bash
cd backend && ./gradlew bootRun
```

프론트엔드 (http://localhost:5173):

```bash
python3 scripts/dev-server.py   # /world 주소도 열리게 하는 정적 서버
```

테스트:

```bash
cd backend && ./gradlew test
```

## API

| 메서드 | 경로 | 설명 |
|---|---|---|
`{mode}` 는 `dong` 또는 `world`.

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/api/puzzles/{mode}/today` | 오늘 문제 번호·날짜·전체 지역 수. 정답은 주지 않는다 |
| POST | `/api/puzzles/{mode}/today/guesses` | 본문 `{"regionCode": "1111051500"}`. 정답까지 거리(km)와 정답 여부. 맞혔을 때만 정답 지역 정보를 준다. 본문에 `"guide": true` 를 넣으면 틀렸을 때 고른 곳에서 본 정답 쪽 방위(`bearing`: 북쪽에서 시계 방향, 0·45·…·315 도의 8방향)도 준다. 세계 모드는 나라 코드(`JPN`)를 보내면 1단계, `나라:지역` 코드를 보내면 2단계이고, 1단계 응답의 `countryCorrect`로 정답 나라인지 알려 준다 |
| POST | `/api/puzzles/{mode}/today/give-up` | 오늘 정답 지역 정보 |
| POST | `/api/puzzles/{mode}/today/results` | 정답을 찾으면 보낸다. 본문 `{"playerId": "<브라우저 무작위 번호>", "number": 5, "guesses": 4, "guideUses": 0}`. 오늘 찾은 사람 가운데 지금 순위 `{"rank": 2, "tied": true, "solved": 7}`. 같은 `playerId` 가 다시 보내면 처음 기록으로 센 지금 순위를 답한다 (결정 014) |

- "오늘"은 한국 시간 기준이고 두 모드 모두 2026-12-03 이 1번 문제다 (12-02~12-03 시험 기간 기록은 `V2__reset_to_day1.sql` 로 지웠다).
- 정답은 모드·날짜별로 처음 요청이 왔을 때 정해서 DB에 저장한다. `AnswerSchedule`이 기존 순회 기록을 고정하고 `AnswerPicker`가 서버 비밀키로 나머지 순서를 정한다. 코드와 지역 목록만으로 미출제 순서를 재현할 수 없으며, 이미 DB에 저장된 답은 다시 뽑지 않는다.
- 방향은 두 중심점 사이의 항정선 방위(메르카토르 지도에서 두 점을 이은 직선 방향)를 45도 단위(8방향)로 반올림한 것이다. 경도는 날짜변경선을 넘는 짧은 쪽으로 잰다.
- 거리는 두 지역 중심점 사이의 대원 거리다. 세계 1단계는 고른 나라의 중심에서 정답 나라의 중심까지다. 중심점은 `backend/src/main/resources/regions/` 의 CSV에 있고, 경계 데이터를 바꾸면 `scripts/export-regions.mjs` 로 다시 만든다.
- 운영(`prod` 프로필)은 PostgreSQL(Neon)을 쓰고 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `PUZZLE_ANSWER_KEY` 환경 변수가 필요하다. 정답 키는 32바이트 이상 난수의 Base64 값이며 서버 비밀값으로만 등록한다. 없거나 잘못되면 운영 서버는 시작하지 않는다. 테이블은 Flyway가 만든다. 로컬과 테스트는 H2를 PostgreSQL 모드로 쓰고 임시 난수 키를 사용하므로 운영 키 없이 실행할 수 있다.
- 배포 방법은 [docs/deploy.md](docs/deploy.md) (Cloudflare Pages + Fly.io + Neon).

## 이용 통계 (PostHog)

PostHog **요기쯤 조직 > Default project** (US Cloud)에 쌓는다. 키는 `frontend/index.html` 맨 위 스크립트의 `POSTHOG.key`에 있다(비우면 꺼짐). 프로젝트 키는 원래 공개되는 값이다.

- 로컬(`localhost`)에서는 보내지 않는다. 확인하려면 주소에 `?ph=1`을 붙인다.
- 자동 클릭 수집은 끄고, 페이지 방문과 아래 이벤트만 보낸다. 사람 프로필은 만들지 않는다(`person_profiles: 'identified_only'`).

| 이벤트 | 언제 | 주요 속성 |
|---|---|---|
| `$pageview` | 페이지를 열 때 | |
| `game_opened` | 오늘 문제를 불러왔을 때 | `mode`, `puzzle`, `state`(new/resumed/finished) |
| `guess_made` | 추측할 때마다 | `stage`, `guess_no`, `km`, `correct`, `country_correct`, `guide`(화살표를 받았는지), `via`(어떻게 골랐는지: `map` 지도 누름, `double_tap` 두 번 눌러 바로, `search` 검색, `list` 고른 곳 목록) |
| `guide_toggled` | 방향 가이드를 켜거나 껐을 때 | `on`, `guesses` |
| `country_found` | 세계 모드에서 정답 나라를 맞혔을 때 | `country`, `guesses` |
| `game_won` | 정답을 맞혔을 때 | `guesses`, `country_guesses`, `detail_guesses`, `guide_uses` |
| `rank_received` | 정답을 찾고, 또는 끝낸 게임을 다시 열어 지금 순위를 받았을 때 | `rank`, `tied`, `solved`, `again`(다시 열어 받은 것), `guesses`, `guide_uses` |
| `giveup_clicked` | 포기하기 버튼을 눌러 확인 창이 떴을 때 | `guesses`, `stage` |
| `giveup_canceled` | 확인 창에서 계속 찾기를 골랐을 때 | `guesses`, `stage` |
| `game_given_up` | 포기했을 때 | `guesses`, `stage`, `guide_uses` |
| `result_copied` | 결과 복사를 눌렀을 때 | `status`, `guesses`, `guide_uses` |
| `feedback_opened` | 의견 보내기 창이 열렸을 때 | `status`, `guesses` |
| `credits_opened` | 전체 출처 창을 열었을 때 | |
| `load_failed` | 게임을 불러오지 못했을 때 | `message` |
| `$exception` | 처리 못 한 자바스크립트 에러가 났을 때 (PostHog 에러 추적, `capture_exceptions`) | 에러 종류, 메시지, 스택 |
| `survey sent` | 의견 보내기를 했을 때 (PostHog 설문 '요기쯤 의견함') | 종류, 내용, `mode`, `puzzle`, `stage`, `guesses` |

- 대시보드: PostHog **요기쯤 한눈에 보기** (방문자, 모드별 플레이, 완주 퍼널, 문제별 평균 추측 수, 세계 모드 단계별 추측 수, 공유율, 리텐션, 불러오기 실패, 의견함)
- 의견함: 게임 화면 아래 "의견 보내기" → PostHog > Surveys > **요기쯤 의견함**. 설문 ID와 질문 ID는 `index.html`의 `FEEDBACK_SURVEY`에 있다.

## 데이터 출처

- 행정동 경계: [vuski/admdongkor](https://github.com/vuski/admdongkor) `ver20261001` (통계청 SGIS 원자료, CC BY 4.0)
- 세계 나라 경계: [Natural Earth](https://www.naturalearthdata.com) 1:10m Admin 0 (퍼블릭 도메인)
- 세계 나라별 세부 지역: [geoBoundaries](https://www.geoboundaries.org) gbOpen. 나라마다 라이선스가 다르다(`frontend/data/world/sources.json`)

가공 방법은 [docs/data.md](docs/data.md) 참고.
