#!/usr/bin/env bash
# TC4: installs the packed package into a fixture project and type-checks it with tsc.
#   fixture/test.sh [tarball]
# Without a tarball it runs `npm pack` in typescript/, which needs `npm run generate` first (the types are generated).
# Passes when ok.ts (imports of /api and /user) compiles and undeclared.ts (imports of undeclared subpaths) fails with
# TS2307 for each subpath.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
pkg=$(dirname "$here")
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

tarball=${1:-}
if [ -z "$tarball" ]; then
  name=$(cd "$pkg" && npm pack --silent --pack-destination "$work")
  tarball="$work/$name"
fi
tarball=$(cd "$(dirname "$tarball")" && pwd)/$(basename "$tarball")

mkdir "$work/project"
cp "$here"/package.json "$here"/tsconfig*.json "$here"/*.ts "$work/project/"
cd "$work/project"
npm install --no-audit --no-fund --silent
npm install --no-save --no-audit --no-fund --silent "$tarball"

status=0

if out=$(npx tsc -p tsconfig.json 2>&1); then
  echo "ok: ok.ts compiles"
else
  echo "FAIL: ok.ts does not compile (imports of @esistegalaber/build-bruh-contract/api and /user):" >&2
  echo "$out" >&2
  status=1
fi

out=$(npx tsc -p tsconfig.undeclared.json 2>&1) || true
for subpath in other api.d.ts; do
  if echo "$out" | grep -q "TS2307.*@esistegalaber/build-bruh-contract/$subpath'"; then
    echo "ok: the undeclared subpath /$subpath does not resolve"
  else
    echo "FAIL: the undeclared subpath /$subpath resolves, or fails with another error:" >&2
    echo "$out" >&2
    status=1
  fi
done

exit "$status"
