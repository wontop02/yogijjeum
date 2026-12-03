// 세계 모드에서 정답이 될 수 있는 나라와, 2단계에서 쓰는 세부 단계.
// 키는 Natural Earth 나라 코드(ADM0_A3)다. 동네처럼 수백~수천 개가 되는 단계를 골랐다.
// DONG 은 한국 행정동 데이터를 쓴다는 뜻.
// 순서가 정답 순서에 쓰이므로, 나라를 더할 때는 맨 뒤에만 덧붙인다.
// 체코·포르투갈·베냉·헝가리는 원본 이름 일부 글자가 사라지거나 바뀌어 있어서 repair-lost-names.mjs 로 위키데이터 이름을 찾아 되살린다.
export const COUNTRIES = {
  // 처음 넣은 20개 나라 (직접 고름)
  KOR: 'DONG', JPN: 'ADM2', CHN: 'ADM2', TWN: 'ADM2', VNM: 'ADM2', THA: 'ADM2', IDN: 'ADM2',
  IND: 'ADM2', AUS: 'ADM2', USA: 'ADM2', CAN: 'ADM3', MEX: 'ADM2', BRA: 'ADM2', GBR: 'ADM3',
  FRA: 'ADM3', DEU: 'ADM3', ITA: 'ADM3', ESP: 'ADM3', RUS: 'ADM2', TUR: 'ADM2',
  // 나머지: geoBoundaries 에서 세부 지역이 15~9,000개인 가장 세밀한 단계를 자동으로 고름
  AFG: 'ADM2', AGO: 'ADM3', ALB: 'ADM3', ARG: 'ADM2', ARM: 'ADM2', ASM: 'ADM3', AUT: 'ADM3', AZE: 'ADM2',
  BDI: 'ADM3', BEL: 'ADM3', BEN: 'ADM3', BFA: 'ADM3', BGD: 'ADM3', BGR: 'ADM2', BHS: 'ADM2', BIH: 'ADM3',
  BLR: 'ADM2', BLZ: 'ADM2', BOL: 'ADM3', BRN: 'ADM2', BTN: 'ADM2', BWA: 'ADM2', CAF: 'ADM3', CHE: 'ADM3',
  CHL: 'ADM3', CIV: 'ADM3', CMR: 'ADM3', COD: 'ADM2', COG: 'ADM2', COL: 'ADM2', COM: 'ADM3', CPV: 'ADM2',
  CRI: 'ADM3', CUB: 'ADM2', CYP: 'ADM2', CZE: 'ADM3', DNK: 'ADM2', DOM: 'ADM2', DZA: 'ADM3', ECU: 'ADM2',
  EGY: 'ADM2', ERI: 'ADM2', EST: 'ADM3', ETH: 'ADM3', FIN: 'ADM3', FJI: 'ADM3', FSM: 'ADM2', GAB: 'ADM2',
  GEO: 'ADM2', GHA: 'ADM2', GIN: 'ADM3', GMB: 'ADM3', GNB: 'ADM2', GNQ: 'ADM2', GRC: 'ADM3', GTM: 'ADM2',
  GUM: 'ADM2', GUY: 'ADM2', HND: 'ADM2', HRV: 'ADM2', HTI: 'ADM3', HUN: 'ADM3', IRL: 'ADM3', IRN: 'ADM3',
  IRQ: 'ADM2', ISL: 'ADM2', ISR: 'ADM2', JAM: 'ADM3', JOR: 'ADM2', KAZ: 'ADM2', KEN: 'ADM3', KGZ: 'ADM2',
  KHM: 'ADM3', KIR: 'ADM2', KOS: 'ADM2', KWT: 'ADM2', LAO: 'ADM2', LBN: 'ADM2', LBR: 'ADM2', LBY: 'ADM1',
  LCA: 'ADM2', LKA: 'ADM3', LSO: 'ADM2', LTU: 'ADM3', LUX: 'ADM3', LVA: 'ADM2', MAR: 'ADM2', MDA: 'ADM1',
  MDG: 'ADM3', MDV: 'ADM2', MHL: 'ADM1', MKD: 'ADM2', MLI: 'ADM3', MLT: 'ADM1', MMR: 'ADM3', MNE: 'ADM1',
  MNG: 'ADM2', MOZ: 'ADM3', MRT: 'ADM2', MWI: 'ADM3', MYS: 'ADM3', NAM: 'ADM2', NER: 'ADM3', NGA: 'ADM2',
  NIC: 'ADM2', NLD: 'ADM2', NOR: 'ADM2', NPL: 'ADM3', NZL: 'ADM3', OMN: 'ADM2', PAK: 'ADM3', PAN: 'ADM3',
  PER: 'ADM2', PHL: 'ADM3', PLW: 'ADM2', PNG: 'ADM3', POL: 'ADM3', PRI: 'ADM3', PRK: 'ADM2', PRT: 'ADM3',
  PRY: 'ADM2', PSX: 'ADM2', QAT: 'ADM2', ROU: 'ADM2', RWA: 'ADM3', SAU: 'ADM2', SDN: 'ADM2', SDS: 'ADM2',
  SEN: 'ADM3', SGP: 'ADM2', SLB: 'ADM3', SLE: 'ADM3', SLV: 'ADM2', SOM: 'ADM2', SRB: 'ADM2', SUR: 'ADM2',
  SVK: 'ADM3', SVN: 'ADM2', SWE: 'ADM3', SWZ: 'ADM2', SYC: 'ADM3', SYR: 'ADM3', TCD: 'ADM2', TGO: 'ADM2',
  TJK: 'ADM2', TKM: 'ADM2', TLS: 'ADM2', TON: 'ADM2', TUN: 'ADM3', TUV: 'ADM3', TZA: 'ADM3', UGA: 'ADM3',
  UKR: 'ADM2', URY: 'ADM2', UZB: 'ADM2', VEN: 'ADM2', VIR: 'ADM3', VUT: 'ADM3', WSM: 'ADM2', YEM: 'ADM2',
  ZAF: 'ADM3', ZMB: 'ADM2', ZWE: 'ADM3',
};

// geoBoundaries 나라 코드가 Natural Earth 와 다른 나라
export const GEOBOUNDARIES_ISO = { KOS: 'XKX', SDS: 'SSD', PSX: 'PSE' };
