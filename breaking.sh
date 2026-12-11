#!/usr/bin/env bash
# Fails when a contract breaks compatibility with its state at the latest release tag vX.Y.Z (rc tags are ignored),
# unless the major of build-bruh-api.yaml's info.version is higher than the tag's. Passes without comparing when
# there is no release tag yet. Needs Go and the git tags (CI checks out with fetch-depth: 0); the Maven build needs neither.
set -euo pipefail
cd "$(dirname "$0")"

OASDIFF=github.com/oasdiff/oasdiff@v1.43.0
API=spec/src/main/resources/openapi/build-bruh-api.yaml
USER=spec/src/main/resources/auth-openapi/build-bruh-user.yaml

tag=$(git tag --list 'v[0-9]*.[0-9]*.[0-9]*' | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' | sort -V | tail -n 1 || true)
if [ -z "$tag" ]; then
  echo "No release tag yet: nothing to compare with, the breaking-change check passes"
  exit 0
fi

tag_major=${tag#v}
tag_major=${tag_major%%.*}
version=$(./info-version.sh)
major=${version%%.*}
if [ "$major" -gt "$tag_major" ]; then
  echo "info.version $version raises the major over $tag: breaking changes are allowed"
  exit 0
fi

base=$(mktemp -d)
trap 'rm -rf "$base"' EXIT

status=0
for contract in "$API" "$USER"; do
  # Before the spec/ module existed the contracts lay in src/main/resources: a tag from then keeps the old path
  old=${contract#spec/}
  if git cat-file -e "$tag:$contract" 2>/dev/null; then
    at=$contract
  elif git cat-file -e "$tag:$old" 2>/dev/null; then
    at=$old
  else
    echo "$contract is not in $tag: nothing to compare with"
    continue
  fi
  git show "$tag:$at" > "$base/$(basename "$contract")"
  echo "Comparing $contract with its state at $tag"
  go run "$OASDIFF" breaking --fail-on ERR "$base/$(basename "$contract")" "$contract" || status=1
done
if [ "$status" -ne 0 ]; then
  echo "A breaking change since $tag: raise the major of info.version in $API, or revert the change" >&2
fi
exit "$status"
