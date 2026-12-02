# 요기쯤

매일 하나씩 숨겨진 장소를 지도에서 찾는 게임. 첫 모드는 전국 3,559개 행정동 가운데 오늘의 동네 찾기이고, 나중에 세계 지도로 넓힐 예정.
동네를 고를 때마다 정답 동네까지의 거리(동 중심점 사이, km)만 알려 준다. 방향은 알려 주지 않는다.

## 구조

| 폴더 | 내용 |
|---|---|
| `frontend/` | 웹 화면. 정적 페이지(`index.html` + `data/dong.topo.json`). 정답·거리는 백엔드 API에 묻는다 (로컬에서는 http://localhost:8080) |
| `backend/` | 정답 관리·거리 계산 API. Java 21, Spring Boot 4, Gradle |
| `scripts/` | 경계 데이터 가공(`build-boundaries.sh`), 백엔드용 동 목록 만들기(`export-regions.mjs`) |
| `docs/` | 문서 |

## 로컬 실행

백엔드 (http://localhost:8080, 로컬은 메모리 H2 사용):

```bash
cd backend && ./gradlew bootRun
```

프론트엔드 (http://localhost:5173):

```bash
cd frontend && python3 -m http.server 5173
```

테스트:

```bash
cd backend && ./gradlew test
```

## API

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/api/puzzles/today` | 오늘 문제 번호·날짜·전체 동 개수. 정답은 주지 않는다 |
| POST | `/api/puzzles/today/guesses` | 본문 `{"regionCode": "1111051500"}`. 정답까지 거리(km)와 정답 여부. 맞혔을 때만 정답 동 정보를 준다 |
| POST | `/api/puzzles/today/give-up` | 오늘 정답 동 정보 |

- "오늘"은 한국 시간 기준이고 2026-12-02 가 1번 문제다.
- 정답은 날짜별로 처음 요청이 왔을 때 정해서 DB에 저장한다. 공식은 프로토타입과 같다(`AnswerPicker`).
- 거리는 두 동 중심점 사이의 대원 거리다. 중심점은 `backend/src/main/resources/regions.csv` 에 있고, 경계 데이터를 바꾸면 `scripts/export-regions.mjs` 로 다시 만든다.
- 운영(`prod` 프로필)은 MySQL을 쓰고 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS` 환경 변수가 필요하다.

## 데이터 출처

행정동 경계: [vuski/admdongkor](https://github.com/vuski/admdongkor) `ver20261001` (통계청 SGIS 원자료, CC BY 4.0).
가공 방법은 [docs/data.md](docs/data.md) 참고.
