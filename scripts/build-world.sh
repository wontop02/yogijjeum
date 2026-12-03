#!/usr/bin/env bash
# 세계 모드 지도를 만든다.
#   1단계 나라 경계: Natural Earth 1:10m admin-0 → frontend/data/world/countries.topo.json
#   2단계 나라별 세부 지역: geoBoundaries → frontend/data/world/{ISO}.topo.json (build-world-detail.mjs)
# 필요: node(npx), scripts 폴더에서 npm install. 사용: scripts/build-world.sh [--force]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$ROOT/frontend/data/world"

curl -sSL --retry 4 -o "$TMP/admin0.geojson" \
  https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_10m_admin_0_countries.geojson
node "$ROOT/scripts/prepare-world.mjs" "$TMP/admin0.geojson" "$TMP/countries.geojson"

# 섬 조각 단위로 쪼개서 줄인 뒤 다시 합친다 (작은 섬나라가 사라지지 않게)
npx -y mapshaper@0.6.102 "$TMP/countries.geojson" -explode -simplify 8% keep-shapes \
  -dissolve code copy-fields=name,name_en -rename-layers region \
  -o format=topojson quantization=100000 "$ROOT/frontend/data/world/countries.topo.json"
echo "wrote frontend/data/world/countries.topo.json"

node "$ROOT/scripts/build-world-detail.mjs" "$@"
# 원본에서 글자가 사라지거나 바뀐 이름(체코·포르투갈·베냉·헝가리)을 위키데이터 이름으로 되살린다
node "$ROOT/scripts/repair-lost-names.mjs"
