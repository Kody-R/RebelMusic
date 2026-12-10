#!/usr/bin/env bash
set -euo pipefail
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for attempt in 1 2 3; do
  set +e
  gradle --no-daemon --stacktrace "$@" 2>&1 | tee "$log"
  code=${PIPESTATUS[0]}
  set -e
  if [[ "$code" -eq 0 ]]; then exit 0; fi
  if [[ "$attempt" -eq 3 ]] || ! grep -Eiq 'status code 429|HTTP 429|Too Many Requests' "$log"; then exit "$code"; fi
  delay=$((30 * attempt))
  echo "Repository rate limit detected; retry $((attempt+1))/3 after ${delay}s."
  sleep "$delay"
done
