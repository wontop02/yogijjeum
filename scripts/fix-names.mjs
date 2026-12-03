// 원본 경계 데이터의 지역 이름에 섞인 인코딩 꼬임을 되돌린다.
// UTF-8 글자를 Latin-1(또는 Windows-1252)로 잘못 읽어 생긴 깨짐이다. 예: "TorsÃ¥ker" → "Torsåker"
// 글자가 아예 사라진 경우("Kri63nky", "S?gbeya")는 되돌릴 수 없어서, 그런 나라는 한 단계 위 행정구역을 쓴다.
//
// 사용: node fix-names.mjs            → frontend/data/world/*.topo.json 의 name, parent 를 고쳐 다시 쓴다
//       import { fixName } from './fix-names.mjs'
import { readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

// Windows-1252 에서 0x80~0x9F 자리에 들어가는 글자 → 원래 바이트
const CP1252 = {
  '€': 0x80, '‚': 0x82, 'ƒ': 0x83, '„': 0x84, '…': 0x85, '†': 0x86, '‡': 0x87, 'ˆ': 0x88, '‰': 0x89,
  'Š': 0x8a, '‹': 0x8b, 'Œ': 0x8c, 'Ž': 0x8e, '‘': 0x91, '’': 0x92, '“': 0x93, '”': 0x94, '•': 0x95,
  '–': 0x96, '—': 0x97, '˜': 0x98, '™': 0x99, 'š': 0x9a, '›': 0x9b, 'œ': 0x9c, 'ž': 0x9e, 'Ÿ': 0x9f,
};
// UTF-8 첫 바이트(Ã, Â, Å …) 뒤에 이어지는 바이트 자리 글자가 오는 꼴이면 꼬인 것
const LOOKS_BROKEN = /[Â-ô][\u0080-¿€‚-™ŒœŠšŸŽžˆ˜]/;

export function fixName(text) {
  if (typeof text !== 'string' || !LOOKS_BROKEN.test(text)) return text;
  const bytes = [];
  for (const ch of text) {
    const code = ch.codePointAt(0);
    if (code <= 0xff) bytes.push(code);
    else if (CP1252[ch] !== undefined) bytes.push(CP1252[ch]);
    else return text; // 한글·한자 등 진짜 글자가 섞여 있으면 손대지 않는다
  }
  const decoded = Buffer.from(bytes).toString('utf8');
  // 올바른 UTF-8 이 아니면(대체 문자 발생) 원래 글자로 둔다 (예: 노르웨이 "Åseral" 은 원래 맞는 이름)
  return decoded.includes('�') ? text : decoded;
}

// 직접 실행하면 세계 2단계 지도 파일들의 이름을 고친다
if (import.meta.url === `file://${process.argv[1]}`) {
  const dir = join(dirname(fileURLToPath(import.meta.url)), '..', 'frontend/data/world');
  let total = 0;
  for (const file of readdirSync(dir).filter(f => /^[A-Z]{3}\.topo\.json$/.test(f))) {
    const path = join(dir, file);
    const topo = JSON.parse(readFileSync(path, 'utf8'));
    let changed = 0;
    for (const g of topo.objects.region.geometries) {
      for (const key of ['name', 'parent']) {
        const fixed = fixName(g.properties?.[key]);
        if (fixed !== g.properties?.[key]) { g.properties[key] = fixed; changed++; }
      }
    }
    if (changed) {
      writeFileSync(path, JSON.stringify(topo));
      console.log(`${file}: ${changed}개 고침`);
      total += changed;
    }
  }
  console.log(`모두 ${total}개 고침`);
}
