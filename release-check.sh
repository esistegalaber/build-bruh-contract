#!/usr/bin/env bash
# release-check.sh vX.Y.Z | vX.Y.Z-rc.N: fails unless the tag is the release or a release candidate (N >= 1) of the
# info.version of build-bruh-api.yaml; prints the version to publish (the tag without the v) when it is.
# release.yml runs it before it publishes, so any other tag publishes nothing.
set -euo pipefail
cd "$(dirname "$0")"

tag=${1:?usage: release-check.sh vX.Y.Z[-rc.N]}
version=$(./info-version.sh)
if [ "$tag" = "v$version" ]; then
  echo "$version"
  exit 0
fi
if [[ "$tag" =~ ^v([0-9]+\.[0-9]+\.[0-9]+)-rc\.([1-9][0-9]*)$ ]] && [ "${BASH_REMATCH[1]}" = "$version" ]; then
  echo "${tag#v}"
  exit 0
fi
echo "The tag $tag is neither v$version nor v$version-rc.N (N >= 1); nothing is published" >&2
exit 1
