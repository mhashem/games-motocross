#!/bin/bash
# Runs a build and runs it again, up to four times more, but only if a download failed: Maven Central now and then answers "429 Too Many Requests".
# Any other failure, such as code that does not compile or a check that finds something, counts at once.
#   bash tools/again.sh ./gradlew :tests:classes
log=$(mktemp); trap 'rm -f "$log"' EXIT; wait=${WAIT:-20}
for n in 1 2 3 4 5; do
  "$@" 2>&1 | tee "$log"; code=${PIPESTATUS[0]}
  [ "$code" = 0 ] && exit 0
  grep -qE "Received status code (408|429|5[0-9][0-9]) from server|Server returned HTTP response code: (429|5[0-9][0-9])|Could not (GET|HEAD) .*(timed out|reset)|(Connect|Read|Connection) timed out|Connection reset" "$log" || exit "$code"
  [ "$n" = 5 ] && exit "$code"
  echo "a download failed; once more in $wait s"; sleep "$wait"; wait=$((wait * 2))
done
