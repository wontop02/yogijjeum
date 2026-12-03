// 세계 모드 2단계(나라 안 세부 지역)용 나라별 지도를 만든다.
//   frontend/data/world/{ISO}.topo.json  — 세부 지역 경계 (code, name, parent)
//   frontend/data/world/sources.json     — 나라별 출처·라이선스 (화면 출처 표기용)
// 한국은 geoBoundaries 대신 행정동 데이터(dong.topo.json)를 쓴다.
// 다른 나라는 geoBoundaries(gbOpen)의 간략화 경계를 받아 더 줄이고, 상위 행정구역(ADM1) 이름을 parent 로 붙인다.
// 필요: node, curl, npx(mapshaper). 사용: cd scripts && npm install && node build-world-detail.mjs
import { execFileSync } from 'node:child_process';
import { existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync, mkdirSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { COUNTRIES, GEOBOUNDARIES_ISO } from './world-countries.mjs';
import { fixName } from './fix-names.mjs';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const outDir = join(root, 'frontend/data/world');
mkdirSync(outDir, { recursive: true });

// 지역이 많은 나라는 파일이 커지니 더 줄인다
const simplifyFor = count => (count > 4000 ? '6%' : count > 2500 ? '8%' : '12%');

const MS = ['-y', 'mapshaper@0.6.102'];
const mapshaper = args => execFileSync('npx', [...MS, ...args], { stdio: ['ignore', 'ignore', 'inherit'] });
const CURL = ['-sSL', '--http1.1', '--retry', '4', '--retry-all-errors', '--max-time', '600'];
const getJson = url => JSON.parse(execFileSync('curl', [...CURL, url], { maxBuffer: 1 << 30 }).toString());
const download = (url, file) => execFileSync('curl', [...CURL, '-o', file, url]);
const force = process.argv.includes('--force'); // 없으면 이미 만든 나라는 건너뛴다

const tmp = mkdtempSync(join(tmpdir(), 'yogi-world-'));
const sourcesFile = join(outDir, 'sources.json');
const sources = existsSync(sourcesFile) ? JSON.parse(readFileSync(sourcesFile, 'utf8')) : {};
const saveSources = () => writeFileSync(sourcesFile, JSON.stringify(sources, null, 2) + '\n');
try {
  for (const [iso, level] of Object.entries(COUNTRIES)) {
    const out = join(outDir, `${iso}.topo.json`);
    if (!force && existsSync(out) && sources[iso]) { console.log(`${iso}: 이미 있음`); continue; }
    if (level === 'DONG') {
      // 행정동 데이터를 세계 모드 형식(code, name, parent)으로 바꾼다
      mapshaper([join(root, 'frontend/data/dong.topo.json'),
        '-each', `code="KOR:"+adm_cd2, name=adm_nm.split(" ").pop(), parent=sidonm+" "+sggnm`,
        '-filter-fields', 'code,name,parent', '-rename-layers', 'region',
        '-o', 'format=topojson', 'quantization=60000', out]);
      sources[iso] = { level: '행정동', count: null, source: '통계청 SGIS (vuski/admdongkor)', license: 'CC BY 4.0', url: 'https://github.com/vuski/admdongkor' };
      saveSources();
      console.log(`${iso}: 행정동 데이터 사용`);
      continue;
    }
    try {
      const gb = GEOBOUNDARIES_ISO[iso] || iso;
      const meta = getJson(`https://www.geoboundaries.org/api/current/gbOpen/${gb}/${level}/`);
      const unitFile = join(tmp, `${iso}-${level}.geojson`);
      download(meta.simplifiedGeometryGeoJSON, unitFile);
      // ADM1 단계를 쓰는 나라는 상위 이름이 따로 없다
      let joinParent = ['-each', 'p_shapeName=""'];
      if (level !== 'ADM1') {
        // ADM1 자료가 없는 나라(미국령 사모아 등)도 있다. 그때는 상위 이름 없이 만든다
        let parentMeta = null;
        try { parentMeta = getJson(`https://www.geoboundaries.org/api/current/gbOpen/${gb}/ADM1/`); } catch (e) { /* 없음 */ }
        if (parentMeta?.simplifiedGeometryGeoJSON) {
          const parentFile = join(tmp, `${iso}-ADM1.geojson`);
          download(parentMeta.simplifiedGeometryGeoJSON, parentFile);
          joinParent = ['-join', parentFile, 'point-method', 'fields=shapeName', 'prefix=p_'];
        }
      }

      // 섬 조각 단위로 쪼개 줄인 뒤 다시 합치고(작은 섬 보존), 중심점이 들어가는 ADM1 이름을 parent 로 붙인다
      mapshaper([unitFile,
        // 이름이 없거나 글자가 하나도 없는 지역(예: '?????')은 정답·선택 대상에서 뺀다.
        // 글자 일부만 사라진 이름(예: 'Uhr6nov')은 남겨 두고 repair-lost-names.mjs 로 되살린다.
        '-filter', 'Boolean(shapeName) && /[A-Za-z]/.test(shapeName)',
        '-explode', '-simplify', simplifyFor(Number(meta.admUnitCount)), 'keep-shapes',
        '-dissolve', 'shapeID', 'copy-fields=shapeName',
        ...joinParent,
        '-each', `code="${iso}:"+shapeID, name=shapeName, parent=p_shapeName || ""`,
        '-filter-fields', 'code,name,parent', '-rename-layers', 'region',
        '-o', 'format=topojson', 'quantization=60000', out]);
      // 인코딩이 꼬인 이름(예: "TorsÃ¥ker")을 되돌린다
      const topo = JSON.parse(readFileSync(out, 'utf8'));
      for (const g of topo.objects.region.geometries) {
        g.properties.name = fixName(g.properties.name);
        g.properties.parent = fixName(g.properties.parent);
      }
      writeFileSync(out, JSON.stringify(topo));
      sources[iso] = {
        level, count: Number(meta.admUnitCount), source: meta.boundarySource, license: meta.boundaryLicense,
        url: meta.boundarySourceURL || meta.licenseSource || 'https://www.geoboundaries.org', year: meta.boundaryYearRepresented,
      };
      saveSources();
      console.log(`${iso}: ${level} ${meta.admUnitCount}개 (${meta.boundaryLicense})`);
    } catch (e) {
      // 한 나라가 실패해도 나머지는 계속 만든다. 실패한 나라는 정답 후보에서 빠진다(export-regions.mjs)
      console.error(`${iso}: 실패 - ${e.message.split('\n')[0]}`);
    }
  }
} finally {
  rmSync(tmp, { recursive: true, force: true });
}
