#!/bin/bash
# Puts this run's apps on the "builds" branch. A kind that did not build this time keeps its last good file.
# Run by GitHub Actions with the folder of downloaded builds; needs TOKEN and PHONE (result of the phone tests).
set -euo pipefail
new="$(realpath "$1")"; url="https://x-access-token:$TOKEN@github.com/$GITHUB_REPOSITORY"; dir="$(mktemp -d)"
git clone -q --depth 1 -b builds "$url" "$dir" 2>/dev/null || true
cd "$dir"; mkdir -p from; touch from/.keep
put() { if [ -f "$new/$1" ]; then cp "$new/$1" "$2"; echo "$(date -u +%F) ${GITHUB_SHA:0:7}" > "from/$2"; else echo "no new $2"; fi; }
put web/mud-beast-web.zip mud-beast-web.zip
if [ "$PHONE" = success ]; then put android/mud-beast.apk mud-beast.apk; put android/mud-beast-unsigned.aab mud-beast-unsigned.aab; fi
put mac-apple/mud-beast-mac.zip mud-beast-mac-apple.zip; put mac-intel/mud-beast-mac.zip mud-beast-mac-intel.zip
for f in phone-24 phone-35 desktop; do if [ -d "$new/$f" ]; then rm -rf "$f" "pictures/$f"; mkdir -p pictures; cp -r "$new/$f" "pictures/$f"; rm -f "pictures/$f/log.txt"; fi; done
rm -rf android mac-apple mac-intel .git
{ echo "# Mud Beast builds"; echo; echo "The newest good build of every kind, made by GitHub Actions. Pictures are from the test phones and the desktop test."; echo; echo "| File | Built | Commit |"; echo "| --- | --- | --- |"; for f in mud-beast*; do read -r d c < "from/$f"; echo "| [$f]($f) | $d | $c |"; done; } > README.md
git init -q -b builds; git config user.name github-actions; git config user.email github-actions@users.noreply.github.com; git add -A; git commit -qm "Builds from $GITHUB_SHA"; git push -qf "$url" builds; cat README.md
