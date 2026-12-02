// frontend/data/dong.topo.json 에서 행정동 목록과 중심점을 뽑아
// backend/src/main/resources/regions.csv 로 쓴다.
// 중심점은 프론트와 같은 d3.geoCentroid(구면 중심)로 계산해서 서버와 화면의 거리가 같게 한다.
// 사용: cd scripts && npm install && node export-regions.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { geoCentroid } from 'd3-geo';
import { feature } from 'topojson-client';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const topo = JSON.parse(readFileSync(join(root, 'frontend/data/dong.topo.json'), 'utf8'));
const fc = feature(topo, topo.objects.dong);

const csvField = v => (/[",\n]/.test(v) ? `"${v.replace(/"/g, '""')}"` : v);
const rows = fc.features
  .map(f => {
    const p = f.properties;
    const [lng, lat] = geoCentroid(f);
    const parts = p.adm_nm.split(' ');
    return [p.adm_cd2, p.adm_nm, p.sidonm, p.sggnm, parts[parts.length - 1], lat.toFixed(6), lng.toFixed(6)];
  })
  .sort((a, b) => a[0].localeCompare(b[0]));

const out = ['code,full_name,sido_name,sgg_name,name,lat,lng', ...rows.map(r => r.map(csvField).join(','))].join('\n') + '\n';
writeFileSync(join(root, 'backend/src/main/resources/regions.csv'), out);
console.log(`wrote ${rows.length} regions`);
