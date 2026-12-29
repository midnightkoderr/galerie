#!/usr/bin/env bash
# Fails if an APK asks for network access. Libraries can add permissions of their own,
# so this looks at the finished APK and not at the manifest in the source.
# Usage: check_permissions.sh <apk>
set -euo pipefail

apk="$1"
aapt2="$(find "${ANDROID_HOME}/build-tools" -name aapt2 | sort -V | tail -n 1)"
permissions="$("${aapt2}" dump permissions "${apk}")"
echo "${permissions}"

if grep -E "android\.permission\.(INTERNET|[A-Z_]*(NETWORK|WIFI)[A-Z_]*)'" <<< "${permissions}"; then
  echo "::error::${apk} asks for the network permissions above. Remove them with tools:node=\"remove\"." >&2
  exit 1
fi
