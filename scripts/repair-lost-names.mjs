// 원본에서 글자가 사라지거나 바뀐 지역 이름을 위키데이터 이름으로 되살린다.
//   예: "Uhr6nov" → "Uhřínov", "Faj3Zinha" → "Fajãzinha", "S?gbeya" → "Sègbèya", "Budanrs" → "Budaörs", "Popuvky" → "Popůvky"
//
// 1) 숫자·'?'가 섞인 이름: 숫자·'?' 한 칸을 "아무 글자"로 보고 악센트를 뗀 모양으로 비교해 가까운 위키데이터 이름을 고른다.
// 2) 그래도 위키데이터 이름과 똑같지 않은 이름: 위키데이터 이름의 악센트 글자 자리만 아무 글자로 보고
//    (영문자는 그대로 있어야 한다) 좌표가 지역 경계 안(없으면 5km 안)에 있는 지명을 고른다.
// 3) 위키데이터에 좌표가 없는 곳은 BY_HAND 표에 직접 적는다. 끝까지 못 찾으면 원래 이름을 두고 목록으로 알려 준다.
//
// 위키데이터(CC0)는 요청이 많으면 잠시 막으므로, 받은 결과는 캐시 폴더에 저장해 다시 쓴다.
// 사용: node repair-lost-names.mjs [CZE PRT …]   (WIKIDATA_CACHE 환경 변수로 캐시 폴더를 바꿀 수 있다)
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { geoCentroid, geoContains, geoDistance } from 'd3-geo';
import { feature } from 'topojson-client';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const cacheDir = process.env.WIKIDATA_CACHE || join(tmpdir(), 'yogi-wikidata');
mkdirSync(cacheDir, { recursive: true });

// 나라별로 이름을 가져올 위키데이터 분류와 언어
const SOURCES = {
  CZE: [{ where: '?item wdt:P31/wdt:P279* wd:Q5153359', lang: 'cs' }],                  // 체코 지자체
  PRT: [{ where: '?item wdt:P31 wd:Q1131296', lang: 'pt' }],                              // 포르투갈 프레게지아
  BEN: [
    { where: '?item wdt:P31 wd:Q3623867', lang: 'fr' },                                   // 베냉 아롱디스망
    { where: '?item wdt:P31 wd:Q1780506', lang: 'fr' },                                   // 베냉 코뮌 (아롱디스망 이름에 코뮌 이름이 많이 쓰임)
  ],
  HUN: [
    { where: '?item wdt:P31 wd:Q13218690', lang: 'hu' },                                  // 헝가리 도시
    { where: '?item wdt:P939 ?ksh', lang: 'hu' },                                         // 헝가리 정착지 (KSH 코드가 있는 곳)
    { where: 'VALUES ?c { wd:Q123705 wd:Q2983893 wd:Q486972 wd:Q851124 wd:Q12104567 } ?item wdt:P31 ?c; wdt:P131+ wd:Q1781', lang: 'hu' }, // 부다페스트 동네
  ],
};
const MAX_KM = 40;
// 숫자·'?' 없이 조용히 깨진 이름도 많다 (헝가리 "Budanrs" = Budaörs, "T" = Tárnok, 체코 "BZtouchov" = Bítouchov,
// 포르투갈 "Sdo Pedro" = São Pedro, 악센트만 빠진 "Popuvky" = Popůvky). 이런 이름은 위치로 찾는다 (repairByPlace).
// 헝가리는 숫자·'?' 맞추기 없이 위치로만 찾는다 (깨진 꼴이 제각각이라).
const PLACE_ONLY = new Set(['HUN']);

const sleep = ms => new Promise(r => setTimeout(r, ms));
async function fetchCandidates(iso) {
  const all = [];
  for (const [i, src] of SOURCES[iso].entries()) {
    const file = join(cacheDir, `wd_${iso}_${i}.json`);
    if (!existsSync(file)) {
      const query = `SELECT ?item ?label ?coord WHERE { ${src.where}; wdt:P625 ?coord; rdfs:label ?label. FILTER(lang(?label)="${src.lang}") }`;
      for (let attempt = 1; ; attempt++) {
        let status;
        try {
          const res = await fetch('https://query.wikidata.org/sparql', {
            method: 'POST',
            headers: { 'Accept': 'application/sparql-results+json', 'Content-Type': 'application/x-www-form-urlencoded', 'User-Agent': 'yogijjeum-data-script/1.0 (region name repair)' },
            body: new URLSearchParams({ query }),
          });
          status = res.status;
          if (res.ok) { writeFileSync(file, await res.text()); break; }
        } catch (e) {
          status = e.message; // 연결이 끊겨도 다시 시도한다
        }
        if (attempt >= 4) throw new Error(`위키데이터 요청 실패 ${iso} #${i}: ${status}`);
        await sleep(60_000 * attempt);
      }
      await sleep(15_000);
    }
    for (const b of JSON.parse(readFileSync(file, 'utf8')).results.bindings) {
      const m = /Point\(([-\d.]+) ([-\d.]+)\)/.exec(b.coord.value);
      if (m) all.push({ name: b.label.value, coord: [Number(m[1]), Number(m[2])] });
    }
  }
  return all;
}

// 악센트·특수 글자를 떼고 소문자로 (ř → r, ł → l, ß → ss …)
const SPECIAL = { 'ł': 'l', 'Ł': 'l', 'ø': 'o', 'Ø': 'o', 'đ': 'd', 'Đ': 'd', 'ß': 'ss', 'æ': 'ae', 'Æ': 'ae', 'œ': 'oe', 'ı': 'i' };
const fold = s => s.normalize('NFD').replace(/\p{M}/gu, '').replace(/[łŁøØđĐßæÆœı]/g, c => SPECIAL[c]).toLowerCase();
const escapeRe = s => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
const isBroken = name => /[0-9?]/.test(name) && /[A-Za-z]/.test(name);

// 대문자 특수 글자까지 다른 글자로 바뀐 경우(예: "Cd0r nad S0zavou" = Žďár nad Sázavou)는 모양 맞추기가 안 되므로,
// 지역 중심 12km 안의 후보 가운데 철자가 가장 비슷한 이름을 고른다. 숫자·'?'는 어떤 글자와도 같은 것으로 본다.
const NEAR_KM = 12;
const MIN_SIMILARITY = 0.6;
function editDistance(broken, target) {
  const a = [...broken], b = [...target];
  let prev = Array.from({ length: b.length + 1 }, (_, j) => j);
  for (let i = 1; i <= a.length; i++) {
    const cur = [i];
    for (let j = 1; j <= b.length; j++) {
      const same = /[0-9?]/.test(a[i - 1]) || fold(a[i - 1]) === b[j - 1];
      cur[j] = Math.min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (same ? 0 : 1));
    }
    prev = cur;
  }
  return prev[b.length];
}
function closestBySpelling(name, center, folded) {
  const scored = folded
    .filter(c => geoDistance(center, c.coord) * 6371 <= NEAR_KM)
    .map(c => ({ ...c, sim: 1 - editDistance(name, c.key) / Math.max(name.length, c.key.length) }))
    .sort((x, y) => y.sim - x.sim);
  const [first, second] = scored;
  if (!first || first.sim < MIN_SIMILARITY) return null;
  // 두 후보가 거의 같은 점수인데 이름이 다르면 어느 쪽인지 확신할 수 없으니 고르지 않는다
  if (second && second.key !== first.key && first.sim - second.sim < 0.05) return null;
  return first;
}

// 이름 하나(또는 그 일부)를 후보 이름과 맞춰 본다. 1) 모양 맞추기 2) 철자 비슷한 것
function matchText(text, center, folded, truncated, allowSpelling = true) {
  for (const width of [1, 2]) {             // 먼저 한 칸 = 한 글자, 안 맞으면 두 글자까지
    const body = [...text].map(ch => (/[0-9?]/.test(ch) ? `.{1,${width}}` : escapeRe(fold(ch)))).join('');
    const re = new RegExp(`^${body}${truncated ? '' : '$'}`);
    let best = null;
    for (const c of folded) {
      if (!re.test(c.key)) continue;
      const km = geoDistance(center, c.coord) * 6371;
      if (km <= MAX_KM && (!best || km < best.km)) best = { ...c, km };
    }
    if (best) return best.name;
  }
  // 철자 비슷한 것 고르기는 이름 전체에만 쓴다. 괄호 안처럼 짧은 부분에 쓰면 엉뚱한 이름이 잘 걸린다
  return truncated || !allowSpelling ? null : closestBySpelling(text, center, folded)?.name ?? null;
}

// 단어 단위: 깨진 단어마다 근처(40km) 지명에 쓰인 단어 가운데 모양이 맞는 것을 고른다
const LOWER_WORDS = new Set(['de', 'da', 'do', 'das', 'dos', 'e', 'nad', 'pod', 'u']);
function matchWords(text, center, nearbyWords, countryWords) {
  const words = text.split(' ');
  const out = [];
  for (const [i, token] of words.entries()) {
    // 괄호·쉼표는 떼고 단어만 맞춘 뒤 다시 붙인다 (예: "(Santa", "B7Rbara)")
    const [, pre, w, post] = /^([(\[]*)(.*?)([)\],.]*)$/.exec(token);
    if (!/[0-9?]/.test(w)) {
      out.push(pre + (i > 0 && LOWER_WORDS.has(w.toLowerCase()) ? w.toLowerCase() : w) + post);
      continue;
    }
    const re = new RegExp(`^${[...w].map(ch => (/[0-9?]/.test(ch) ? '.' : escapeRe(fold(ch)))).join('')}$`);
    // 근처 지명의 단어에서 먼저 찾고, 없으면 나라 전체 지명의 단어에서 찾는다 (가장 많이 쓰인 철자)
    let counts = new Map();
    for (const cand of nearbyWords) if (re.test(fold(cand))) counts.set(cand, (counts.get(cand) || 0) + 1);
    if (!counts.size) {
      counts = new Map([...countryWords].filter(([cand]) => re.test(fold(cand))));
      // 나라 전체에서 고를 때는 모양이 맞는 철자가 하나뿐일 때만 (악센트만 다른 것은 같은 것으로 본다)
      if (new Set([...counts.keys()].map(fold)).size !== 1) return null;
    }
    if (!counts.size) return null;
    out.push(pre + [...counts.entries()].sort((a, b) => b[1] - a[1])[0][0] + post);
  }
  return out.join(' ');
}

const UNION = /^Uni[0-9?]{1,2}o das freguesias de /i;   // 포르투갈 "União das Freguesias de …"

function repairName(rawName, center, folded) {
  // 프랑스어 서수 "2?me" → "2ème" 는 위치와 상관없이 확실하다
  const name = rawName.replace(/(\d)\?me\b/g, '$1ème');
  if (!/[0-9?]/.test(name.replace(/\d+ème/g, ''))) return name;
  const truncated = name.length >= 49;       // 원본이 50자에서 잘린 경우
  const whole = matchText(name, center, folded, truncated);
  if (whole) return whole;

  // 포르투갈 교구 연합: 위키데이터에는 앞부분 없이 "Cascais e Estoril" 처럼 올라 있다
  const union = UNION.exec(name);
  if (union) {
    const rest = matchText(name.slice(union[0].length), center, folded, truncated, false);
    if (rest) return `União das Freguesias de ${rest}`;
  }

  // "Horta (Ang5Stias)" 처럼 괄호가 있으면 안팎을 따로
  const paren = /^(.*?) \((.*?)\)?$/.exec(name);
  if (paren) {
    const fix = part => (/[0-9?]/.test(part) ? matchText(part, center, folded, false, false) : part);
    const outer = fix(paren[1]), inner = fix(paren[2]);
    if (outer && inner) return `${outer} (${inner})`;
  }

  // 마지막: 단어 단위
  const nearbyWords = new Set(folded
    .filter(c => geoDistance(center, c.coord) * 6371 <= MAX_KM)
    .flatMap(c => c.name.replace(/[(),]/g, ' ').split(/\s+/).filter(Boolean)));
  const words = matchWords(name.replace(UNION, m => `União das Freguesias de `), center, nearbyWords, folded.countryWords);
  return words;
}

// 헝가리 원본은 악센트 글자(á, ő, Ú …)만 망가지고 나머지 영문자는 그대로다.
// 그래서 후보 이름의 악센트 글자 자리는 아무 글자 0~3개, 영문자는 그대로 있어야 맞는 것으로 본다.
// 원본 이름이 중간에 잘린 경우("Berekb" = Berekböszörmény)도 받아 준다.
function fitsShape(broken, target) {
  const b = [...broken], t = [...target];
  const seen = new Set();
  const go = (i, j) => {
    // 다 맞췄거나, 악센트 글자 바로 앞에서 잘린 경우
    if (i === b.length) return j === t.length || (i >= 1 && !/[A-Za-z0-9 \-.]/.test(t[j]));
    if (j === t.length) return false;
    const key = i * 1000 + j;
    if (seen.has(key)) return false;
    seen.add(key);
    const ch = t[j];
    if (/[A-Za-z0-9]/.test(ch)) return b[i].toLowerCase() === ch.toLowerCase() && go(i + 1, j + 1);
    const most = /[ \-.]/.test(ch) ? 1 : 3;                         // 띄어쓰기·붙임표는 한 글자까지, 악센트 글자는 세 글자까지
    for (let k = 0; k <= most && i + k <= b.length; k++) if (go(i + k, j + 1)) return true;
    return false;
  };
  return go(0, 0);
}

// insideOnly: 경계 안에 좌표가 있는 마을만. 아니면 5km 안까지 (경계를 단순화하며 어긋난 경우)
function repairByPlace(name, f, candidates, isTaken, insideOnly) {
  const center = geoCentroid(f);
  const fits = candidates
    .filter(c => !isTaken(c) && fitsShape(name, c.name))
    .map(c => ({ ...c, inside: geoContains(f, c.coord), km: geoDistance(center, c.coord) * 6371 }))
    .filter(c => (insideOnly ? c.inside : c.km <= 5))
    .sort((x, y) => x.km - y.km);
  // 한두 글자만 남은 이름을 근처에서 찾을 때는 맞는 마을이 하나뿐일 때만 (부다페스트처럼 동네가 빽빽한 곳은 건너뛴다)
  const short = /^[A-Za-z]{1,2}$/.test(name);
  if (!insideOnly && short && new Set(fits.map(c => c.name)).size !== 1) return null;
  return fits[0] ?? null;
}

// 위키데이터에 좌표가 없거나 다른 이름으로 올라 있는 곳은 직접 확인해 적는다. [깨진 이름, 경도, 위도(지역 중심), 바른 이름]
const BY_HAND = {
  PRT: [
    ['Associa3-O De Freguesias Do Vale Do Neiva', null, null, 'Associação de Freguesias do Vale do Neiva'],
    ['Funchal (S5)', null, null, 'Funchal (Sé)'],
  ],
  // 베냉: 위키데이터 프랑스어 이름으로 확인 (원본 철자는 살리고 사라진 글자만 채움). Siwé-Lego 의 두 번째 글자는 확인이 안 돼 악센트 없이 둔다
  BEN: [
    ['Glo-Djib?', null, null, 'Glo-Djigbé'],
    ['B?t?rou', null, null, 'Bétérou'],
    ['Atocoligb?', null, null, 'Atocoligbé'],
    ['Gb?con-hounli', null, null, 'Gbêcon-Hounli'],
    ['Siw?-L?go', null, null, 'Siwé-Lego'],
    ['Siw?-Kpota', null, null, 'Siwé-Kpota'],
    ['Zoungbom?', null, null, 'Zoungbomè'],
    ['Ouakp? Daho', null, null, 'Ouakpé-Daho'],
  ],
  HUN: [
    ['Bedo', 21.753, 47.167, 'Bedő'],
    ['jdombrrd', null, null, 'Újdombrád'],
    ['Dobogt', 19.004, 47.459, 'Dobogó'],
    ['Szemlohegy', null, null, 'Szemlőhegy'],
    ['Erzsibetvaros', null, null, 'Erzsébetváros'],
    ['TerEzvsros', null, null, 'Terézváros'],
    ['jhegy', null, null, 'Újhegy'],
    ['Szent Lorinc-laketelep', null, null, 'Szent Lőrinc-lakótelep'],
    ['Erzsnbetfalva', null, null, 'Erzsébetfalva'],
    ['Erzsebetliget', null, null, 'Erzsébetliget'],
    ['Sorokssr', null, null, 'Soroksár'],
    // 부다페스트 1·2구: 원본에 맞게 남은 동네(Szemlőhegy, Zöldmál, Törökvész …)를 빼고 남은 자리
    ['V', 19.037, 47.498, 'Vár'],
    ['V', 19.039, 47.503, 'Víziváros'],
    ['V', 19.015, 47.524, 'Vérhalom'],
    ['R', 19.027, 47.517, 'Rózsadomb'],
    ['R', 19.019, 47.517, 'Rézmál'],
    ['J', 19.117, 47.464, 'József Attila-lakótelep'],
    ['R', 19.171, 47.529, 'Rákosszentmihály'],
    ['R', 19.249, 47.458, 'Rákoshegy'],
    ['K', 19.105, 47.596, 'Káposztásmegyer'],
  ],
};
function byHand(iso, name, center) {
  const hit = (BY_HAND[iso] || []).find(([from, lon, lat]) =>
    from === name && (lon === null || geoDistance(center, [lon, lat]) * 6371 < 0.3));
  return hit?.[3] ?? null;
}

function repairCountry(iso, candidates) {
  const path = join(root, 'frontend/data/world', `${iso}.topo.json`);
  const topo = JSON.parse(readFileSync(path, 'utf8'));
  const feats = feature(topo, topo.objects.region).features;
  // 위키데이터 이름에 괄호가 있으면 안팎 이름도 따로 후보로 넣는다
  const folded = candidates.flatMap(c => {
    const parts = /^(.*?) \((.*)\)$/.exec(c.name);
    return [c, ...(parts ? [{ ...c, name: parts[1] }, { ...c, name: parts[2] }] : [])];
  }).map(c => ({ ...c, key: fold(c.name) }));
  folded.countryWords = new Map();
  for (const c of candidates) {
    for (const w of c.name.replace(/[(),]/g, ' ').split(/\s+/).filter(Boolean)) {
      folded.countryWords.set(w, (folded.countryWords.get(w) || 0) + 1);
    }
  }
  let fixed = 0;
  // 1) 숫자·'?'로 글자가 사라진 이름: 모양 맞추기
  if (!PLACE_ONLY.has(iso)) {
    feats.forEach((f, i) => {
      if (!isBroken(f.properties.name)) return;
      const repaired = repairName(f.properties.name, geoCentroid(f), folded);
      if (repaired) {
        topo.objects.region.geometries[i].properties.name = f.properties.name = repaired;
        fixed++;
      }
    });
  }

  // 2) 위키데이터 이름과 똑같지 않은 나머지: 경계 안(또는 근처)의 지명 가운데 모양이 맞는 것
  //    같은 이름 마을이 여럿일 수 있어서(체코 Lhota 등) 이미 쓴 이름이 아니라 이미 쓴 위키데이터 항목을 다시 쓰지 않는다
  const idOf = c => `${c.name}@${c.coord}`;
  const labels = new Set(candidates.map(c => c.name));
  const taken = new Set();
  feats.forEach(f => {
    if (!labels.has(f.properties.name)) return;
    const center = geoCentroid(f);
    const same = candidates.filter(c => c.name === f.properties.name)
      .sort((x, y) => geoDistance(center, x.coord) - geoDistance(center, y.coord))[0];
    taken.add(idOf(same));
  });
  const left = new Set(feats.map((f, i) => i).filter(i => !labels.has(feats[i].properties.name)));
  const set = (i, c) => {
    topo.objects.region.geometries[i].properties.name = c.name;
    if (c.coord) taken.add(idOf(c));
    left.delete(i);
    fixed++;
  };
  for (const i of left) {                                            // 직접 확인한 이름
    const hand = byHand(iso, feats[i].properties.name, geoCentroid(feats[i]));
    if (hand) set(i, { name: hand });
  }
  for (const insideOnly of [true, false]) {                          // 경계 안 지명으로 먼저 다 채우고, 그다음 근처 지명
    for (const i of [...left]) {
      const c = repairByPlace(feats[i].properties.name, feats[i], candidates, c => taken.has(idOf(c)), insideOnly);
      if (c) set(i, c);
    }
  }
  const unresolved = [...left].map(i => feats[i].properties.name).filter(n => isBroken(n.replace(/\d+(er|ème)\b/g, '')) || PLACE_ONLY.has(iso));
  writeFileSync(path, JSON.stringify(topo));
  return { fixed, unresolved };
}

// 나라를 지정하면 그 나라만 (예: node repair-lost-names.mjs CZE)
const only = process.argv.slice(2).filter(a => SOURCES[a]);
for (const iso of only.length ? only : Object.keys(SOURCES)) {
  const candidates = await fetchCandidates(iso);
  const { fixed, unresolved } = repairCountry(iso, candidates);
  console.log(`${iso}: 후보 ${candidates.length}개, ${fixed}개 되살림, 못 찾음 ${unresolved.length}개${unresolved.length ? ' — ' + unresolved.slice(0, 12).join(', ') : ''}`);
}
