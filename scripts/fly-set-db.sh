#!/usr/bin/env bash
# Neon 접속 문자열을 받아 Fly.io 비밀값(DB_URL, DB_USERNAME, DB_PASSWORD)으로 등록한다.
# 비밀번호는 화면에 보이지 않고, 파일이나 기록에도 남지 않는다.
# 사용: scripts/fly-set-db.sh   (Neon 대시보드 > Connect 에서 복사한 postgresql://... 문자열을 붙여 넣기)
set -euo pipefail
APP="${FLY_APP:-yogijjeum-api}"

printf 'Neon 접속 문자열을 붙여 넣고 Enter (화면에 안 보여요): '
read -rs NEON_URL
echo

# postgresql://user:password@host/dbname?sslmode=require&... → JDBC 형식으로
eval "$(NEON_URL="$NEON_URL" python3 - <<'PY'
import os, shlex
from urllib.parse import urlsplit, unquote
u = urlsplit(os.environ["NEON_URL"].strip().strip("'\""))
if u.scheme not in ("postgres", "postgresql") or not u.hostname or not u.username or not u.password:
    raise SystemExit("echo '접속 문자열 형식이 아니에요. postgresql://사용자:비밀번호@호스트/DB이름 꼴이어야 해요.' >&2; exit 1")
db = u.path.lstrip("/") or "neondb"
jdbc = f"jdbc:postgresql://{u.hostname}{':' + str(u.port) if u.port else ''}/{db}?sslmode=require"
print(f"DB_URL={shlex.quote(jdbc)}")
print(f"DB_USERNAME={shlex.quote(unquote(u.username))}")
print(f"DB_PASSWORD={shlex.quote(unquote(u.password))}")
PY
)"

echo "호스트: ${DB_URL#jdbc:postgresql://}"
echo "사용자: $DB_USERNAME"
fly secrets set --app "$APP" --stage DB_URL="$DB_URL" DB_USERNAME="$DB_USERNAME" DB_PASSWORD="$DB_PASSWORD" > /dev/null
unset NEON_URL DB_PASSWORD
echo "Fly.io 앱 '$APP'에 DB_URL, DB_USERNAME, DB_PASSWORD 를 등록했어요. (다음 배포 때 적용)"
