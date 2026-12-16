#!/usr/bin/env bash
set -euo pipefail
mkdir -p test-results
export MINICASE_DB="$PWD/test-results/minicase.db"
export BASE_URL=http://127.0.0.1:8765
rm -f "$MINICASE_DB"
python3 -m uvicorn minicase.main:app --app-dir app --host 127.0.0.1 --port 8765 >test-results/server.out 2>test-results/server.err &
server=$!
trap 'kill "$server" 2>/dev/null || true' EXIT
ready=0
for i in {1..30}; do
  if curl -fsS "$BASE_URL/health" >/dev/null; then ready=1; break; fi
  sleep 0.3
done
if [ "$ready" -ne 1 ]; then cat test-results/server.err; exit 1; fi
mvn clean test
