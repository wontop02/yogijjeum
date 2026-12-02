# 행정동 경계 데이터

- 원본: `vuski/admdongkor` 저장소의 `ver20261001/HangJeongDong_ver20261001.geojson` (약 34MB, 3,559개 행정동, 섬 조각 4,600개)
- 라이선스: CC BY 4.0, 원자료 통계청 SGIS. 화면에 출처 표기 필요.
- 결과물: `frontend/data/dong.topo.json` (TopoJSON, 약 1.2MB)

## 가공 방식

`scripts/build-boundaries.sh`로 다시 만들 수 있다.

1. 울릉군을 뺀 나머지는 섬 조각 단위로 쪼갠 뒤(`-explode`) 점 수를 5%로 줄이고(`keep-shapes`로 작은 섬도 남김) 다시 행정동 코드로 합친다.
   - 동 단위로 바로 줄이면 작은 섬 900여 개가 사라진다.
2. 울릉군(독도 포함)은 줄이지 않고 원본 그대로 둔다.
3. 필드는 `adm_nm`, `sidonm`, `sggnm`, `adm_cd2`만 남긴다.

## 주의

- 정답 순서는 `adm_cd2` 정렬 순서에 의존한다. 데이터 버전을 바꾸면 정답 순서도 바뀐다.
- 독도는 별도 행정동이 아니라 울릉읍에 속한 섬 2개로 들어 있다.
