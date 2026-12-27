#!/bin/bash
# On a release/1.2 branch the apps get version 1.2 and an Android number that grows with it (1.2.3 -> 10203); elsewhere the numbers in gradle.properties stay.
if [[ "${GITHUB_REF_NAME:-}" =~ ^release/([0-9]+)\.([0-9]+)(\.([0-9]+))?$ ]]; then
  v="${BASH_REMATCH[1]}.${BASH_REMATCH[2]}.${BASH_REMATCH[4]:-0}"; n=$((BASH_REMATCH[1] * 10000 + BASH_REMATCH[2] * 100 + ${BASH_REMATCH[4]:-0}))
  printf 'ORG_GRADLE_PROJECT_versionName=%s\nORG_GRADLE_PROJECT_versionCode=%s\nAPP_VERSION=%s\n' "$v" "$n" "$v" | tee -a "${GITHUB_ENV:-/dev/null}"
fi
