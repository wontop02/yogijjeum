// 프론트 경계 데이터에서 지역 목록과 중심점을 뽑아 백엔드 CSV로 쓴다.
//   동네 모드: frontend/data/dong.topo.json            → backend/.../regions/dong.csv
//   세계 1단계: frontend/data/world/countries.topo.json → backend/.../regions/world/countries.csv
//   세계 2단계: frontend/data/world/{ISO}.topo.json     → backend/.../regions/world/{ISO}.csv
// 중심점은 프론트와 같은 d3.geoCentroid(구면 중심)로 계산해서 서버와 화면의 거리가 같게 한다.
// 사용: cd scripts && npm install && node export-regions.mjs
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { geoCentroid } from 'd3-geo';
import { feature } from 'topojson-client';
import { COUNTRIES } from './world-countries.mjs';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const resources = join(root, 'backend/src/main/resources/regions');
const dataDir = join(root, 'frontend/data');

// 원본 이름에 줄바꿈·여러 칸 공백이 섞인 경우가 있어서 한 칸 공백으로 정리한다
const clean = v => String(v ?? '').replace(/\s+/g, ' ').trim();
const csvField = v => { const c = clean(v); return /[",]/.test(c) ? `"${c.replace(/"/g, '""')}"` : c; };
const readFeatures = (file, object) => {
  const topo = JSON.parse(readFileSync(join(dataDir, file), 'utf8'));
  return feature(topo, topo.objects[object]).features;
};

// rowOf: 속성 → { code, name, area, full }
function writeCsv(outFile, features, rowOf) {
  const rows = features
    .map(f => {
      const r = rowOf(f.properties);
      const [lng, lat] = geoCentroid(f);
      return [r.code, r.name, r.area, r.full, lat.toFixed(6), lng.toFixed(6)];
    })
    .sort((a, b) => (a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0));
  const out = ['code,name,area_name,full_name,lat,lng', ...rows.map(r => r.map(csvField).join(','))].join('\n') + '\n';
  mkdirSync(dirname(outFile), { recursive: true });
  writeFileSync(outFile, out);
  return rows.length;
}

// 동네 모드
const dongCount = writeCsv(join(resources, 'dong.csv'), readFeatures('dong.topo.json', 'dong'), p => {
  const parts = p.adm_nm.split(' ');
  return { code: p.adm_cd2, name: parts[parts.length - 1], area: `${p.sidonm} ${p.sggnm}`, full: p.adm_nm };
});
console.log(`dong: ${dongCount}개`);

// 세계 1단계: 나라
const countries = readFeatures('world/countries.topo.json', 'region');
const countryName = new Map(countries.map(f => [f.properties.code, f.properties.name]));
const countryCount = writeCsv(join(resources, 'world/countries.csv'), countries,
  p => ({ code: p.code, name: p.name, area: '', full: p.name }));
console.log(`world/countries: ${countryCount}개`);

// 세계 2단계: 나라별 세부 지역. 지도 파일이 없거나 지역이 너무 적은 나라는 정답 후보에서 뺀다
const MIN_DETAILS = 15;
const answerCountries = [];
for (const iso of Object.keys(COUNTRIES)) {
  const country = countryName.get(iso);
  const topoFile = join(dataDir, `world/${iso}.topo.json`);
  if (!country || !existsSync(topoFile)) { console.warn(`world/${iso}: 지도 파일이나 나라 이름이 없어 뺌`); continue; }
  const features = readFeatures(`world/${iso}.topo.json`, 'region');
  if (features.length < MIN_DETAILS) { console.warn(`world/${iso}: 지역이 ${features.length}개뿐이라 뺌`); continue; }
  const n = writeCsv(join(resources, `world/${iso}.csv`), features,
    // 한국은 "대한민국 서울특별시 종로구 사직동", 다른 나라는 "Lancaster, South Carolina, 미국" 순서
    p => ({
      code: p.code, name: p.name, area: p.parent,
      full: iso === 'KOR' ? [country, p.parent, p.name].join(' ') : [p.name, p.parent, country].filter(Boolean).join(', '),
    }));
  answerCountries.push(iso);
  console.log(`world/${iso}: ${n}개`);
}
// 정답 나라 목록. 순서가 정답 순서에 쓰인다 (world-countries.mjs 순서 그대로)
writeFileSync(join(resources, 'world/answer-countries.txt'), answerCountries.join('\n') + '\n');
console.log(`정답 나라 ${answerCountries.length}개`);
