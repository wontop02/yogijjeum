#!/usr/bin/env bash
# Cloudflare Pages 미리보기 배포(<브랜치>.yogijjeum.pages.dev)를 지운다. 운영(production) 배포는 건드리지 않는다.
# 브랜치를 머지하거나 지워도 미리보기는 자동으로 안 지워져서, PR 머지 뒤에 이걸로 정리한다.
#
#   scripts/pages-cleanup.sh                        # 열린 PR 이 없는 브랜치의 미리보기 목록만 보여 준다
#   scripts/pages-cleanup.sh --delete               # 그것들을 지운다
#   scripts/pages-cleanup.sh --branch fix/x         # 그 브랜치 것만 보여 준다
#   scripts/pages-cleanup.sh --branch fix/x --delete
#
# 먼저 사용자가 자기 터미널에서 직접 `npx wrangler login` 해 둔다. 열린 PR 확인에 gh 가 필요하다.
set -euo pipefail
cd "$(dirname "$0")/.."

project=yogijjeum
wrangler=(npx --yes wrangler@4.170.0)
branch=""
delete=0
while [ $# -gt 0 ]; do
  case "$1" in
    --branch) branch="$2"; shift 2 ;;
    --delete) delete=1; shift ;;
    -h|--help) sed -n '2,10p' "$0"; exit 0 ;;
    *) echo "모르는 옵션: $1" >&2; exit 1 ;;
  esac
done

# 열린 PR 의 브랜치는 남긴다 (아직 보는 중일 수 있다)
keep="$(gh pr list --state open --json headRefName -q '.[].headRefName' 2>/dev/null || true)"

# 목록은 한 번에 일부만 오므로, 지울 때는 더 나오지 않을 때까지 되풀이한다
round=0
while :; do
  round=$((round + 1))
  json="$("${wrangler[@]}" pages deployment list --project-name "$project" --environment preview --json 2>/dev/null)"
  targets="$(BRANCH="$branch" KEEP="$keep" python3 -c '
import json, os, sys
keep = set(filter(None, os.environ["KEEP"].split("\n")))
want = os.environ["BRANCH"]
for d in json.load(sys.stdin):
    b = d.get("Branch", "")
    if (want and b != want) or (not want and b in keep):
        continue
    print(d["Id"], b, d.get("Status", ""), sep="\t")
' <<<"$json")"

  if [ -z "$targets" ]; then
    [ "$round" -eq 1 ] && echo "지울 미리보기가 없어요."
    break
  fi
  if [ "$delete" -eq 0 ]; then
    echo "지울 미리보기 (아이디 / 브랜치 / 만든 때):"
    echo "$targets"
    [ -n "$keep" ] && echo "열린 PR 이라 남기는 브랜치: $(echo "$keep" | tr '\n' ' ')"
    echo "지우려면 --delete 를 붙여 다시 실행하세요. (한 번에 일부만 보여서 지울 때 더 나올 수 있어요)"
    break
  fi
  while IFS=$'\t' read -r id b _; do
    echo "지우는 중: $b ($id)"
    "${wrangler[@]}" pages deployment delete "$id" --project-name "$project" --force >/dev/null 2>&1 \
      || echo "  못 지움: $id" >&2
  done <<<"$targets"
  [ "$round" -ge 20 ] && { echo "20번 돌아도 남아 있어 멈춰요." >&2; break; }
done
