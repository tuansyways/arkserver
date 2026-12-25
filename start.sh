#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

PORT="${SERVER_PORT:-8100}"
HOST="${SERVER_HOST:-0.0.0.0}"
GM_PORT="${GM_PORT:-8300}"
GM_HOST="${GM_HOST:-127.0.0.1}"
PUBLIC_URL="${PUBLIC_URL:-http://127.0.0.1:${PORT}}"

exec java -Xmx512M -Dfile.encoding=UTF-8 -jar arkserver.jar \
  --host "$HOST" \
  --port "$PORT" \
  --gm-host "$GM_HOST" \
  --gm-port "$GM_PORT" \
  --public-url "$PUBLIC_URL" \
  "$@"
