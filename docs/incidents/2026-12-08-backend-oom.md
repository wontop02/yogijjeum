# 2026-12-08 백엔드 메모리 부족(OOM)으로 API 1분 끊김

- 날짜: 2026-12-08 (화)
- 영향: 13:51:48 ~ 13:52:37 (KST) 약 1분, 게임을 불러오지 못한 사용자 5명(`load_failed` 10번)
- 원인: 자바 힙 상한을 머신 메모리의 75%로 잡아, 힙 + 힙 밖 메모리가 머신 메모리(461MB)를 넘었다
- 상태: 설정 고침(PR), 감시 알림 추가. 코드 최적화는 할 일로 남김

## 무슨 일이 있었나

사용자가 "방금 지도 불러올 때 로딩이 오래 걸렸다"고 알려 와서 PostHog를 보다가 찾았다.

| 시각 (KST) | 일 | 어디서 봤나 |
|---|---|---|
| 12/7 03:40 | 마지막 백엔드 배포(PR #39). 이때부터 34시간 켜져 있었다 | Fly 머신 이벤트 |
| 12/7 ~ 12/8 | 메모리 사용량이 417MB → 453MB 로 조금씩 오름 (머신 한도 461MB) | Fly 지표 |
| 13:51:48 | 사용자 화면에 "서버에 연결하지 못했어요" 가 나기 시작 | PostHog `load_failed` |
| 13:51:49 | Fly 상태 확인 실패 "Your app is not responding properly" | `fly logs` |
| 13:52:23 | 리눅스가 메모리 부족으로 `java` 를 강제 종료 (`anon-rss:407740kB`) | `fly logs` |
| 13:52:24 | `exit_code=137, oom_killed=true`, Fly 가 머신을 다시 띄움 | `fly machine status` |
| 13:52:32 | 스프링 부트·DB 연결 다시 올라옴 | `fly logs` |
| 13:53 | 정상. 막혔던 요청이 몰려 들어옴(분당 44개) | Fly 지표, PostHog |

이 1분 동안 PostHog 에서 `game_opened`·`rank_received` 가 0이 됐다. 그 시각 요청은 분당 12개로 평소와 같았다. 사람이 몰려서 생긴 일이 아니다.

## 왜 났나

**코드에서 메모리가 새는 게 아니라 JVM 메모리 설정이 머신보다 컸다.**

운영과 같은 조건(`-XX:MaxRAM=461m`)으로 로컬에서 띄우고, 힙을 상한까지 채운 뒤 `jcmd VM.native_memory` 로 쟀다.

| | 75% (원래) | 40% (고친 뒤) |
|---|---|---|
| 머신 안에서 쓸 수 있는 메모리 | 461MB | 461MB |
| 자바 힙 상한 | 352MB | 184MB |
| 힙 밖 (클래스 정보 82MB, JIT 코드 34MB, 심볼 20MB 등) | 약 190MB | 약 190MB |
| **합계 (힙이 다 찼을 때)** | **약 545MB, 461MB 를 넘음** | **약 375MB** |
| 실제로 살아 있는 데이터 | 80~85MB | 80~85MB |

- [`Dockerfile`](../../backend/Dockerfile) 의 `-XX:MaxRAMPercentage=75` 는 **힙만** 75%를 쓰라는 뜻이다. 스프링 부트, Hibernate, Sentry를 쓰면 힙 밖에서도 190MB 쯤 쓴다. 512MB 머신이면 남는 25%(115MB)로는 모자란다.
- SerialGC 는 힙을 한번 늘리면 잘 돌려주지 않는다. JIT 코드도 시간이 지나며 쌓인다. 그래서 켜 둔 시간만큼 메모리가 조금씩 올라 한도 7MB 앞까지 갔다가 넘쳤다.
- 재시작 1시간 뒤 메모리가 이미 91%였다. 설정을 그대로 두면 며칠마다 또 난다.

### 코드에서 메모리를 가장 많이 쓰는 곳

살아 있는 데이터 80MB 가운데 약 55MB가 지역 목록이다(`Region` 13만 개, 문자열 62만 개).

- [`RegionCatalog`](../../backend/src/main/java/com/yogijjeum/region/RegionCatalog.java): 서버가 뜰 때 정답 나라 180여 개의 세부 지역(약 12만 7천 줄)을 **모두** 메모리에 올린다. 하루에 쓰는 건 정답 나라 하나뿐이다.
- [`Region`](../../backend/src/main/java/com/yogijjeum/region/Region.java): 한 줄마다 문자열 4개(`code`, `name`, `areaName`, `fullName`)를 들고 있다. `fullName` 은 `areaName + name` 과 거의 같다. `areaName`("Chiba, 일본" 같은 값)은 수천 줄이 같은 내용인데 줄마다 따로 만든다.

이건 OOM 의 직접 원인은 아니다(설정이 그대로면 힙이 상한까지 차는 순간 또 넘친다). 그래서 최적화 할 일로 남겼다.

## 왜 알림이 안 왔나

디스코드 알림이 셋 있었지만 이번 일은 어느 것도 잡을 수 없었다.

| 알림 | 보는 것 | 안 울린 이유 |
|---|---|---|
| PostHog 에러 추적 → 디스코드 | 처리 못 한 자바스크립트 에러로 새 이슈가 생길 때 | 연결 실패는 코드가 잡아서 `load_failed` 이벤트로만 남긴다. 에러가 아니다 |
| Sentry → 디스코드 | 서버가 살아서 500 을 냈을 때 | 서버가 죽어서 Sentry까지 아무것도 안 갔다 |
| PostHog 의견 알림 | `survey sent` | 관계없음 |

**서버가 죽었거나 메모리가 꽉 찬 것을 보는 알림이 없었다.**

## 해결

### 1. JVM 메모리 설정 ([`backend/Dockerfile`](../../backend/Dockerfile))

```diff
-    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k"
+    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=40 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError"
```

- 힙 상한 352MB → 184MB. 살아 있는 데이터(85MB)의 두 배라 충분하다.
- 50%도 재 봤는데 합계가 445MB로 한도(461MB)에 너무 붙어서 40%로 정했다.
- `ExitOnOutOfMemoryError`: 힙이 정말 모자라면 반쯤 죽은 채로 버티지 않고 바로 끝낸다. 그러면 Fly 가 곧장 다시 띄운다.

### 2. 스왑 ([`backend/fly.toml`](../../backend/fly.toml))

```toml
swap_size_mb = 512
```

메모리가 잠깐 넘쳐도 바로 OOM 으로 죽지 않고 디스크로 버틴다. 느려지기는 하지만 끊기지는 않는다.

### 3. 감시 알림 ([`scripts/fly-memory-check.sh`](../../scripts/fly-memory-check.sh), [`.github/workflows/memory-check.yml`](../../.github/workflows/memory-check.yml))

GitHub Actions 가 매시 7분에 아래를 보고, 문제가 있으면 디스코드로 알린다.

- 메모리 사용률이 95% 이상인지 (Fly 지표 `fly_instance_memory_mem_total`, `fly_instance_memory_mem_available`). 처음엔 90% 로 뒀다가 바꿨다. 힙 상한을 낮춘 뒤에는 88~92% 에서 머무는 게 정상이라 90% 면 위험하지 않아도 울린다
- 스왑을 150MB 이상 쓰는지 (`fly_instance_memory_swap_total - swap_free`). 메모리가 정말 모자라면 이게 먼저 오른다
- 최근 65분 안에 서버가 스스로 죽은 적이 있는지 (Fly 머신 이벤트, OOM 이면 따로 표시)
- 지금 `/actuator/health` 가 UP 인지

비공개 저장소라 Actions 무료 시간(월 2,000분)을 아끼려고 1시간 간격으로 뒀다. 메모리는 시간당 1MB 쯤씩 천천히 차서 이걸로 충분하다. 1분 단위로 "죽었다"를 바로 알고 싶으면 UptimeRobot 같은 외부 가동 확인을 더한다.

필요한 저장소 비밀값(사용자가 자기 터미널에서 넣는다):

```bash
fly tokens create readonly personal | gh secret set FLY_METRICS_TOKEN
gh secret set DISCORD_WEBHOOK_URL   # 붙여 넣으라고 물어본다
```

손으로 돌려 보기: `FLY_METRICS_TOKEN="$(fly auth token)" bash scripts/fly-memory-check.sh` (웹후크가 없으면 화면에만 찍는다)

## 결과

- 로컬 검증 (운영과 같은 461MB 조건, 동시 20개씩 요청 2,500번, 힙을 상한까지 채움): 합계 약 545MB → **약 375MB**, 한도까지 약 85MB 여유. 상태 확인 UP.
- 감시 스크립트를 운영에 대고 돌려 봤다: 오늘 OOM(`exit_code=137 OOM(메모리 부족)`)과 메모리 91%를 잡아냈다.
- 운영 배포 뒤: _(PR 머지 뒤 채운다: 배포 직후와 하루 뒤 메모리 사용률)_

## 남은 일

- [x] **지역 목록 메모리 줄이기 (최적화)**: 아래 "후속: 지역 목록 최적화" 참고
- [ ] 연결 실패(`load_failed`) 를 PostHog → 디스코드로 알릴지
- [ ] 프론트에서 API 연결이 실패하면 몇 번 다시 시도하기, 지도 파일을 API 응답과 같이 받기

## 후속: 지역 목록 최적화

설정을 고친 뒤 살아 있는 데이터 자체도 줄였다.

- [`RegionCatalog`](../../backend/src/main/java/com/yogijjeum/region/RegionCatalog.java): 세계 세부 지역은 서버가 뜰 때 **줄 수만** 세어 둔다. 목록은 처음 쓸 때 읽고, 최근 4나라만 들고 있는다(LRU). 정답을 고를 때는 나라별 줄 수만 있으면 된다(`worldDetailSize`). 파일이 깨졌으면 지금처럼 서버가 뜰 때 바로 알 수 있게 한 번은 끝까지 읽는다.
- [`Regions`](../../backend/src/main/java/com/yogijjeum/region/Regions.java): 속한 곳 이름(`areaName`)이 같으면 문자열 하나를 같이 쓴다.
- `fullName` 은 동네·세계 형식이 달라 그대로 뒀다.

같은 조건(461MB, 힙 40%, 동네·세계 요청 1,500번, Full GC 두 번 뒤)에서 잰 값:

| | 전 | 후 | 차이 |
|---|---|---|---|
| 살아 있는 힙 | 78MB | **33MB** | -45MB (-58%) |
| `Region` 객체 | 130,316개 | **4,176개** | -97% |
| `String` 객체 | 62만 6천 개 (14MB) | **11만 9천 개 (2MB)** | -81% |
| `byte[]` (문자열 내용) | 29MB | **7MB** | -76% |
| JVM 전체 committed | 370MB | **261MB** | -109MB |
| 서버 시작 시간 | 2.07초 | 2.11초 | 같음 |
| 세계 첫 요청 (세부 지역 읽기 포함) | 0.059초 | 0.062초 | 같음 |

- 힙 상한(184MB)에 견줘 살아 있는 데이터가 33MB 라, GC 가 덜 돌고 힙이 상한까지 자라는 일도 줄어든다.
- 가장 큰 나라(스페인, 8,206줄)도 처음 한 번만 읽고 그 뒤로는 캐시에서 꺼낸다.

## 같이 본 것

### 12/8 02:00 `Script error.` (PostHog)

- 인스타그램 프로필 링크로 들어온 **iOS 인스타 앱 안 브라우저**에서 `/world` 를 열고 0.3초 뒤 1번 났다.
- `Script error.` 는 다른 주소의 스크립트(인스타가 넣는 스크립트, 또는 cdnjs 의 d3·topojson) 안에서 오류가 나면 브라우저가 내용을 가리고 보내는 메시지라 스택이 없다.
- 같은 사람이 06:43 에 다시 왔을 땐 괜찮았고, 인스타로 들어온 239번 중 1번뿐이다. 게임에 영향이 없어 그냥 둔다.
- 안드로이드 인스타 앱 안 브라우저의 `Error invoking postMessage: Java object is gone`(7일 26번)도 앱 쪽 문제라 우리 코드와 관계없다.

### 지도 로딩이 느리게 느껴질 수 있는 구조

끊기지 않았을 때 첫 화면까지 약 1.3초 걸린다. 다만 아래 때문에 폰에서는 느려질 수 있다.

- 지도 파일을 받기 시작하는 게 API 응답이 온 **다음**이다 (차례로 받아서 시간이 더해진다).
- 지도 데이터가 `cache-control: max-age=0, must-revalidate` 라 열 때마다 다시 확인한다.
- 세계 모드의 큰 나라 지도가 무겁다 (캐나다는 압축해도 620KB).
