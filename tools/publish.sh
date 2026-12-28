#!/bin/bash
# Puts the finished apps on GitHub Packages, and on a release branch also makes the GitHub Release with the files attached.
# Run by GitHub Actions with the folder of downloaded builds, after every test is green. Needs GH_TOKEN, and `oras` signed in to ghcr.io.
set -euo pipefail
cd "$1"; repo="$GITHUB_REPOSITORY"; owner="${GITHUB_REPOSITORY_OWNER,,}"; url="https://github.com/$repo"; short="${GITHUB_SHA:0:7}"; run() { if [ -n "${DRY:-}" ]; then echo "+ $*"; else "$@"; fi; }
version=""; [[ "$GITHUB_REF_NAME" =~ ^release/([0-9]+(\.[0-9]+)+)$ ]] && version="${BASH_REMATCH[1]}"; tag="${version:-main-$short}"

mkdir -p out; cp android/mud-beast.apk out/; cp web/mud-beast-web.zip out/
# GitHub does not always have a free Mac. A Mac app that did not get built is left out, and comes when its job is run again.
chips=(); for c in apple intel; do if [ -f "mac-$c/mud-beast-mac.zip" ]; then cp "mac-$c/mud-beast-mac.zip" "out/mud-beast-mac-$c.zip"; chips+=("$c"); else echo "::warning::no Mac app for $c chips in this run: run the failed jobs again"; fi; done; cd out
pack() { local name="$1" about="$2"; shift 2; run oras push "ghcr.io/$owner/mud-beast-$name:$tag,latest" --artifact-type application/vnd.mudbeast.app --annotation "org.opencontainers.image.source=$url" --annotation "org.opencontainers.image.version=$tag" --annotation "org.opencontainers.image.revision=$GITHUB_SHA" --annotation "org.opencontainers.image.description=$about" "$@"; }
pack android "Mud Beast for Android" mud-beast.apk:application/vnd.android.package-archive
for c in "${chips[@]}"; do pack "mac-$c" "Mud Beast for Mac, $c chip" "mud-beast-mac-$c.zip:application/zip"; done
pack web "Mud Beast for the browser" mud-beast-web.zip:application/zip
if [ -z "$version" ]; then echo "not a release branch, so no GitHub Release"; exit 0; fi

# the browser's own tests run in the other workflow: no release before they are green too
for i in $(seq 90); do s="$(gh api "repos/$repo/actions/workflows/ci.yml/runs?head_sha=$GITHUB_SHA&event=push" --jq '.workflow_runs[0] | "\(.status) \(.conclusion)"')"; case "$s" in "completed success") break;; completed*) echo "::error::the browser tests are not green: $s"; exit 1;; esac; [ -n "${DRY:-}" ] && break; sleep 20; done
[ "$s" = "completed success" ] || [ -n "${DRY:-}" ] || { echo "::error::the browser tests did not finish"; exit 1; }

# A published release can never be changed, and its name can never be used again, not even after deleting it (immutable releases). So it is made once, when every app is there, and an old one is never deleted
if [ -n "${HAVE-$(gh release view "v$version" -R "$repo" --json tagName --jq .tagName 2>/dev/null || true)}" ]; then echo "::warning::v$version is published already and stays as it is. For a fix, make a new branch such as release/$version.1"; exit 0; fi
if [ ${#chips[@]} -lt 2 ]; then echo "::warning::v$version is not published yet: a Mac app is missing. Run the failed jobs again, and it is published with all apps"; exit 0; fi

mv mud-beast.apk "mud-beast-$version-android.apk"; mv mud-beast-web.zip "mud-beast-$version-web.zip"; for c in "${chips[@]}"; do mv "mud-beast-mac-$c.zip" "mud-beast-$version-mac-$c.zip"; done
cat > ../notes.md <<N
| Platform | File | Package |
| --- | --- | --- |
| Android 5 and later | \`mud-beast-$version-android.apk\` | [mud-beast-android]($url/pkgs/container/mud-beast-android) |
$(for c in "${chips[@]}"; do n="M chips"; [ "$c" = intel ] && n=Intel; echo "| Mac, $n | \`mud-beast-$version-mac-$c.zip\` | [mud-beast-mac-$c]($url/pkgs/container/mud-beast-mac-$c) |"; done)
| Browser, Netlify | \`mud-beast-$version-web.zip\` | [mud-beast-web]($url/pkgs/container/mud-beast-web) |

The files below stay with this release. Packages keep only the newest build. The APK is signed with a public test key, for trying the game on a phone; it is not the store version.
N
newest="$(git ls-remote --heads "$url" 'refs/heads/release/*' | sed 's|.*refs/heads/release/||' | grep -E '^[0-9]+(\.[0-9]+)+$' | sort -V | tail -1)"; latest=false; [ "$newest" = "$version" ] && latest=true
run gh release create "v$version" -R "$repo" --target "$GITHUB_SHA" --title "Mud Beast $version" --notes-file ../notes.md --generate-notes --latest="$latest" ./*
