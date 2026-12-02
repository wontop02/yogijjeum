#!/usr/bin/env bash
# 행정동 경계 원본(GeoJSON)을 받아서 frontend/data/dong.topo.json 을 만든다.
# 필요: node(npx). 사용: scripts/build-boundaries.sh
set -euo pipefail
VER=ver20261001
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
MS="npx -y mapshaper@0.6.102"

curl -sL -o "$TMP/dong.geojson" \
  "https://raw.githubusercontent.com/vuski/admdongkor/master/$VER/HangJeongDong_$VER.geojson"

$MS "$TMP/dong.geojson" -filter 'sggnm!="울릉군"' -explode -simplify 5% keep-shapes \
  -dissolve adm_cd2 copy-fields=adm_nm,sidonm,sggnm -o "$TMP/main.json" format=geojson
$MS "$TMP/dong.geojson" -filter 'sggnm=="울릉군"' -o "$TMP/ull.json" format=geojson
$MS -i "$TMP/main.json" "$TMP/ull.json" combine-files -merge-layers force \
  -filter-fields adm_nm,sidonm,sggnm,adm_cd2 -rename-layers dong \
  -o format=topojson quantization=60000 "$ROOT/frontend/data/dong.topo.json"
echo "wrote frontend/data/dong.topo.json"
