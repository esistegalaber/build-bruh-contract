# CLAUDE.md

The Build Bruh API contracts (`build-bruh-api.yaml`, `build-bruh-user.yaml`), linted, checked for breaking changes and released as a Maven spec jar. Build, lint, release and consuming: see `README.md`.

## Gotchas

- **The contracts are the source of truth** for build-bruh-api, the UI, the CLI and the MCP server: change them here first. A PR that breaks compatibility with the last release tag fails `check.yml` unless `info.version`'s major is raised.
- **A release tag must equal `info.version` of `build-bruh-api.yaml`** (`vX.Y.Z` and `X.Y.Z`), else `release.yml` fails and publishes nothing (an rc tag too). `pom.xml` takes the version from `${revision}` (default `1.0.0`); `ContractVersionSpec` fails when the default and `info.version` differ, so bump both in one change. Published versions are immutable.
- **The jar keeps the paths the API reads:** `openapi/build-bruh-api.yaml` and `auth-openapi/build-bruh-user.yaml`. `ContractJarContentsSpec` checks them.
- **The flatten plugin is needed:** without it the installed and deployed POM keeps the literal `${revision}`. `.flattened-pom.xml` is generated and ignored.
- **`lint.sh` needs Node and `breaking.sh` needs Go and the git tags** (CI checks out with `fetch-depth: 0`). Both pin their tool's version (Redocly 2.82.0 as build-bruh-api's `redoc-docs.sh`, oasdiff); bump it in the script. A lint rule is turned off only in `redocly.yaml`, with the reason.
- **`breaking.sh` compares both contracts with the latest `vX.Y.Z` tag** (rc tags ignored) and lets a higher major of `build-bruh-api.yaml`'s `info.version` through; with no release tag it passes.
- **CI is the shared stages of build-bruh-workflows,** pinned by commit SHA in `check.yml` and `release.yml` (the `release` job is the only one with `packages: write`). The workflows are linted by the Workflow lint stage (settings in `.github/zizmor.yml`).
- **Suppress a false positive only in the tool's ignore file** (`.semgrepignore`, `.gitleaksignore`, `.trivyignore`), each entry with a comment that says why.
