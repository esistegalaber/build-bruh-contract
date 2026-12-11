#!/usr/bin/env bash
# Builds every artifact from this checkout so the consumers can use it before a release:
#   - Maven: the spec jar and the Java client go into ~/.m2 (./mvnw install)
#   - TypeScript: the types are generated and packed into a tarball in typescript/ (npm pack)
#   - Go: the client in api/ is regenerated (go generate); the consumer points a replace at this checkout
# Needs Java, Node and Go. Prints what to put into the consumers. The version is the pom's ${revision} (the current
# info.version); pass -Drevision=X.Y.Z-rc.N as an argument to build another one, e.g. ./install-local.sh -Drevision=1.1.0-rc.1
set -euo pipefail
cd "$(dirname "$0")"
root=$(pwd)

./mvnw -B install "$@"

# npm's own output goes to stderr: the last line of stdout is the tarball's file name
tarball=$(
  cd typescript
  { npm ci --ignore-scripts && npm run generate; } >&2
  npm pack --silent
)
tarball=$root/typescript/$tarball

go generate ./api

version=$(sed -n 's#.*<revision>\(.*\)</revision>.*#\1#p' pom.xml | head -n 1)
for arg in "$@"; do
  case "$arg" in -Drevision=*) version=${arg#-Drevision=} ;; esac
done

cat <<EOF

Installed build-bruh-contract and build-bruh-client $version into ~/.m2:
  com.egalaber.buildbruh:build-bruh-contract:$version
  com.egalaber.buildbruh:build-bruh-client:$version

TypeScript tarball (npm install it into the consumer):
  $tarball

Go (add to the consumer's go.mod):
  replace github.com/esistegalaber/build-bruh-contract => $root
EOF
