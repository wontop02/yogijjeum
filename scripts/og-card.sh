#!/usr/bin/env bash
# 공유 카드 frontend/og.png 를 다시 만든다. 맥의 구글 크롬이 필요하다.
#   scripts/og-card.sh            # 지금 쓰는 모양(blocks+type+nolegend)으로 frontend/og.png 덮어쓰기
#   scripts/og-card.sh zoom-dark out.png
set -euo pipefail
cd "$(dirname "$0")/.."
look="${1:-blocks+type+nolegend}"
out="${2:-frontend/og.png}"
chrome="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
"$chrome" --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=1 \
  --allow-file-access-from-files --virtual-time-budget=15000 --window-size=1200,630 \
  --screenshot="$out" "file://$PWD/scripts/og-card.html#$look" >/dev/null 2>&1
echo "$out"
