#!/usr/bin/env bash
# release-check.sh vX.Y.Z: fails unless the tag equals info.version of build-bruh-api.yaml; prints the version when it does.
# release.yml runs it before it publishes, so any other tag publishes nothing.
set -euo pipefail
cd "$(dirname "$0")"

tag=${1:?usage: release-check.sh vX.Y.Z}
version=$(./info-version.sh)
if [ "$tag" != "v$version" ]; then
  echo "The tag $tag doesn't equal info.version v$version; nothing is published" >&2
  exit 1
fi
echo "$version"
