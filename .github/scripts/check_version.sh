#!/usr/bin/env bash
# Checks that versionCode matches versionName and that the version has a changelog.
# Prints VERSION=<versionName> for use in $GITHUB_ENV or $GITHUB_OUTPUT.
set -euo pipefail

gradle_file="app/build.gradle.kts"
version="$(sed -nE 's/^[[:space:]]*versionName = "([^"]+)".*/\1/p' "${gradle_file}")"
code="$(sed -nE 's/^[[:space:]]*versionCode = ([0-9]+).*/\1/p' "${gradle_file}")"

if [[ ! "${version}" =~ ^[0-9]+\.[0-9]{1,2}\.[0-9]{1,2}$ ]]; then
  echo "::error file=${gradle_file}::versionName '${version}' is not major.minor.patch" >&2
  exit 1
fi

IFS=. read -r major minor patch <<< "${version}"
expected=$(( 10#${major} * 10000 + 10#${minor} * 100 + 10#${patch} ))
if [[ "${code}" != "${expected}" ]]; then
  echo "::error file=${gradle_file}::versionCode is ${code}, but ${version} needs ${expected}" >&2
  exit 1
fi

changelog="fastlane/metadata/android/en-US/changelogs/${code}.txt"
if [[ ! -s "${changelog}" ]]; then
  echo "::error::No changelog for ${version}. Add ${changelog}" >&2
  exit 1
fi

echo "VERSION=${version}"
