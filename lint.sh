#!/usr/bin/env bash
# Lints both contracts with Redocly (redocly.yaml). Errors fail the run, warnings don't.
# Needs Node (npx); the Maven build does not. CI runs this in check.yml's contract job.
set -euo pipefail
cd "$(dirname "$0")"

# No usage telemetry, no update nag
export REDOCLY_TELEMETRY=off
export REDOCLY_SUPPRESS_UPDATE_NOTICE=true

# Same Redocly version as build-bruh-api's redoc-docs.sh
npx --yes @redocly/cli@2.82.0 lint \
  --config redocly.yaml \
  spec/src/main/resources/openapi/build-bruh-api.yaml \
  spec/src/main/resources/auth-openapi/build-bruh-user.yaml
