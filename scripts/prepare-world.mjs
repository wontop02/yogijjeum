// 세계 모드 1단계(나라 찾기)용 나라 경계를 정리한다. Natural Earth admin-0 를 쓴다.
// - 남극은 뺀다.
// - 이름은 한국어(NAME_KO)를 쓰되, 흔히 부르는 이름이 따로 있으면 바꾼다 (중화인민공화국 → 중국 등).
// - 독도는 Natural Earth admin-0 에서 이미 대한민국에 들어 있다.
// 사용: node prepare-world.mjs <admin0.geojson> <out.geojson>
import { readFileSync, writeFileSync } from 'node:fs';

const [admin0Path, outPath] = process.argv.slice(2);
if (!outPath) {
  console.error('사용: node prepare-world.mjs <admin0.geojson> <out.geojson>');
  process.exit(1);
}

const COMMON_NAMES = { CHN: '중국', TWN: '대만', PRK: '북한' };

const admin0 = JSON.parse(readFileSync(admin0Path, 'utf8'));
const features = admin0.features
  .filter(f => f.properties.ADM0_A3 !== 'ATA')
  .map(f => {
    const p = f.properties;
    return {
      type: 'Feature',
      geometry: f.geometry,
      properties: {
        code: p.ADM0_A3,
        name: COMMON_NAMES[p.ADM0_A3] || p.NAME_KO || p.NAME,
        name_en: p.NAME,
      },
    };
  });

writeFileSync(outPath, JSON.stringify({ type: 'FeatureCollection', features }));
console.log(`${features.length}개 나라·영토`);
