#!/bin/bash
# Puts the browser game of a release on the release/netlify branch, which Netlify serves: tools/to-netlify.sh release/1.1
# Needs URL, the address of the repository to push to.
set -euo pipefail
from="$1"; web="$(cd "$(dirname "$0")/../web" && pwd)"; sha="$(git -C "$web" rev-parse --short HEAD)"
number='^release/[0-9]+(\.[0-9]+)*$'
newest="$(git ls-remote --heads "$URL" 'refs/heads/release/*' | sed 's|.*refs/heads/||' | grep -E "$number" | sort -V | tail -1 || true)"
if [[ "$from" =~ $number && -n "$newest" && "$from" != "$newest" ]]; then echo "$from is older than $newest, so it is not sent"; exit 0; fi
dir="$(mktemp -d)"; cd "$dir"; git init -q -b release/netlify; git remote add origin "$URL"
if git ls-remote --exit-code --heads origin release/netlify >/dev/null; then git fetch -q --depth 1 origin release/netlify; git reset -q --hard FETCH_HEAD; git rm -rqf . ; fi
cp -r "$web"/. .; git add -A
if git rev-parse -q --verify HEAD >/dev/null && git diff --cached --quiet; then echo "the browser game did not change"; exit 0; fi
git -c user.name="${NAME:-github-actions}" -c user.email="${EMAIL:-github-actions@users.noreply.github.com}" commit -qm "Browser game from $from ($sha)"
git push -q origin release/netlify; echo "sent $from ($sha) to release/netlify"
