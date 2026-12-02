# 경계 데이터

## 동네 모드: 행정동

- 원본: `vuski/admdongkor` 저장소의 `ver20261001/HangJeongDong_ver20261001.geojson` (약 34MB, 3,559개 행정동, 섬 조각 4,600개)
- 라이선스: CC BY 4.0, 원자료 통계청 SGIS. 화면에 출처 표기 필요.
- 결과물: `frontend/data/dong.topo.json` (TopoJSON, 약 1.2MB)

### 가공 방식

`scripts/build-boundaries.sh`로 다시 만들 수 있다.

1. 울릉군을 뺀 나머지는 섬 조각 단위로 쪼갠 뒤(`-explode`) 점 수를 5%로 줄이고(`keep-shapes`로 작은 섬도 남김) 다시 행정동 코드로 합친다.
   - 동 단위로 바로 줄이면 작은 섬 900여 개가 사라진다.
2. 울릉군(독도 포함)은 줄이지 않고 원본 그대로 둔다.
3. 필드는 `adm_nm`, `sidonm`, `sggnm`, `adm_cd2`만 남긴다.

### 주의

- 정답 순서는 `adm_cd2` 정렬 순서에 의존한다. 데이터 버전을 바꾸면 정답 순서도 바뀐다.
- 독도는 별도 행정동이 아니라 울릉읍에 속한 섬 2개로 들어 있다.

## 세계 모드

`scripts/build-world.sh`로 다시 만든다. 이미 만든 나라는 건너뛰고, `--force`를 주면 전부 다시 만든다.

### 1단계: 나라

- 원본: Natural Earth 1:10m `ne_10m_admin_0_countries` (퍼블릭 도메인)
- 결과물: `frontend/data/world/countries.topo.json` (257개, 약 0.6MB)
- 남극은 뺀다. 이름은 `NAME_KO`를 쓰되 흔히 부르는 이름으로 바꾼 나라가 있다(중국, 대만, 북한). `scripts/prepare-world.mjs` 참고.
- 독도는 원본에서 이미 대한민국에 들어 있다.

### 2단계: 나라별 세부 지역

- 원본: geoBoundaries gbOpen 간략화 경계.
- 나라와 단계는 `scripts/world-countries.mjs`에 있다. 처음 20개 나라는 직접 골랐고, 나머지는 세부 지역이 15~9,000개인 가장 세밀한 단계를 자동으로 골랐다. 지역이 15개보다 적은 작은 나라(모나코, 바레인, 안도라 등 20여 개)는 정답 후보에서 빠지고 1단계에서 고르기만 할 수 있다.
- geoBoundaries 와 Natural Earth 의 나라 코드가 다른 코소보·남수단·팔레스타인은 `GEOBOUNDARIES_ISO`로 맞춘다.
- 한국은 geoBoundaries 대신 행정동 데이터(`dong.topo.json`)를 그대로 쓴다.
- 결과물: `frontend/data/world/{ISO}.topo.json` (183개 나라, 세부 지역 약 12만 6천 개, 합계 약 39MB. 2단계에 들어갈 때 그 나라 파일만 불러온다)
- 원본 이름에 줄바꿈이 섞인 경우가 있어서 백엔드 CSV와 화면에서는 공백 하나로 정리한다. 체코 일부 지역처럼 원본 이름 글자가 깨진 경우도 있다.
- 각 지역에 중심점이 들어가는 ADM1 이름을 `parent`로 붙인다. 이름 없는 지역은 뺀다(일본 24개, 중국 1개).
- 지역 이름은 원본 그대로(영어·로마자)다. 한국어 이름은 없다.
- 독도 근처 20km 안의 땅은 한국 울릉읍에만 들어 있는 것을 183개 나라 전부에서 확인했다.

### 라이선스

나라마다 다르다. 출처·라이선스는 `frontend/data/world/sources.json`에 있다. 화면 아래에는 지금 지도의 출처(2단계는 geoBoundaries·원자료·라이선스 링크, 오픈스트리트맵이면 © OpenStreetMap contributors)와 "단순화해서 씀" 표시가 나오고, "전체 출처"를 누르면 세 데이터와 183개 나라 원자료·라이선스 목록이 창으로 뜬다.

- ODbL(인도·캐나다·러시아·튀르키예 등), CC BY-SA(일본·대만)는 동일 조건 변경 허락(share-alike) 조건이 있다. 가공한 경계 파일을 공개할 때 같은 라이선스로 내야 한다.
- CC BY, CC BY 3.0 IGO, Etalab, OGL 등은 출처 표기가 필요하다.
