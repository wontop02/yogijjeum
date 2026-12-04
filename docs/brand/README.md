# 요기쯤 로고

동네 조각을 게임 거리 범례 색으로 칠한 지도 모양. 왼쪽 아래 정답(요기쯤!)에서 오른쪽 위(저멀리)로 범례 순서대로 멀어진다.

## 파일

| 파일 | 크기 | 쓰는 곳 |
|---|---|---|
| `frontend/logo.svg` | 벡터 | 원본 (조각 8개). 크기를 키워도 안 깨진다 |
| `frontend/favicon.svg` | 벡터 | 32px 이하 작은 아이콘용 (조각 6개, 경계선 굵게) |
| `frontend/favicon.ico` | 32·48 | 브라우저 탭, 검색 결과 |
| `frontend/apple-touch-icon.png` | 180 | 아이폰 홈 화면 (모서리는 iOS 가 둥글게 깎는다) |
| `docs/brand/logo-1024.png` | 1024 | 앱 스토어, SNS 프로필 등 큰 그림 |
| `docs/brand/logo-512.png` | 512 | 일반 웹, 문서 |
| `frontend/og.png` | 1200×630 | 링크 공유 카드. `scripts/og-card.sh` 로 다시 만든다 |

PNG 는 투명 바탕, 모서리가 둥근 네모. 조각 사이 흰 경계선이 테두리에도 얇게 남아 있어 어두운 바탕에서는 가장자리가 살짝 희게 보인다.

## 색 (게임 거리 범례, 밝은 화면 값)

| 범례 | 색 |
|---|---|
| 요기쯤! (~5km) | `#d7301f` |
| 요근처 (~20km) | `#ee8a26` |
| 조기쯤 (~60km) | `#e3bd37` |
| 저기쯤 (~150km) | `#5f8fc4` |
| 저멀리 | `#aab7c0` |

글꼴은 Pretendard (사이트와 같음).

## PNG 다시 만들기

`frontend/logo.svg` 를 크롬으로 원하는 크기에 띄워 찍는다.

```bash
chrome="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
printf '<body style="margin:0"><img src="%s" width=1024 height=1024>' "$PWD/frontend/logo.svg" > /tmp/logo.html
"$chrome" --headless=new --hide-scrollbars --default-background-color=00000000 --window-size=1024,1024 --screenshot=docs/brand/logo-1024.png file:///tmp/logo.html
```
