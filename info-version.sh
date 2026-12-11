#!/usr/bin/env bash
# Prints info.version of build-bruh-api.yaml, the version of a release (the tag vX.Y.Z and the artifact X.Y.Z equal it).
set -euo pipefail
cd "$(dirname "$0")"

# The first version: under info:, at the top level of the file
awk '/^info:/ { in_info = 1; next } /^[^ #]/ { in_info = 0 } in_info && /^  version:/ { gsub(/["'"'"']/, "", $2); print $2; exit }' \
  spec/src/main/resources/openapi/build-bruh-api.yaml
