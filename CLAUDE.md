# CLAUDE.md

The Build Bruh API contracts (`build-bruh-api.yaml`, `build-bruh-user.yaml`) and the clients generated from them (Java, TypeScript, Go), linted, checked for breaking changes and released together. Build, lint, release, pre-releases, consuming and the local install: see `README.md`.

## Gotchas

- **The contracts are the source of truth** for build-bruh-api, the UI, the CLI and the MCP server: change them here first. A PR that breaks compatibility with the last release tag fails `check.yml` unless `info.version`'s major is raised.
- **A release tag must be `vX.Y.Z` or `vX.Y.Z-rc.N` (N >= 1) for `info.version` `X.Y.Z`** of `build-bruh-api.yaml`, else `release.yml` fails and publishes nothing (`release-check.sh`). The artifacts get the tag without the v as their version; `info.version` stays `X.Y.Z` for an rc. `pom.xml` takes the version from `${revision}` (default `1.0.0`); `ContractVersionSpec` fails when the default isn't `info.version` or its rc, so bump both in one change. Published versions are immutable (Maven, npm, and the Go proxy for a tag): each rc try gets a new N.
- **The Go client is committed.** `api/client.gen.go` is what the contract generates (`go generate ./api`); regenerate and commit it with every contract change, `check.yml`'s `go` job fails otherwise. The package is `api`, as the CLI's `internal/api`. A major from 2 on needs the module path `.../build-bruh-contract/v2` in `go.mod` and in every import, or `go get` refuses the tag.
- **The Java and TypeScript clients are generated, never committed.** `java-client/` generates at `generate-sources` with build-bruh-mcp's options (only the packages differ); `typescript/`'s `api.d.ts` and `user.d.ts` are made by `npm run generate` (CI and the release job). The npm package exports only `./api` and `./user`, types only: no JavaScript, no `.ts` (Angular reports those as "missing from the TypeScript compilation").
- **The contracts' content rules live in `ContractContentSpec`** (`spec/`): security, `401`/`409` responses, no `label` names, the `data` and merge-data descriptions. A contract change that breaks one fails `./mvnw verify`.
- **Each toolchain runs on its own:** no Maven plugin calls npm or Go. `./install-local.sh` runs all three for a local use of the unreleased clients.
- **The spec jar keeps the paths the API reads:** `openapi/build-bruh-api.yaml` and `auth-openapi/build-bruh-user.yaml` (from `spec/src/main/resources`). `ContractJarContentsSpec` checks them.
- **The flatten plugin is needed:** without it the installed and deployed POMs keep the literal `${revision}`. `.flattened-pom.xml` is generated and ignored.
- **`lint.sh` needs Node and `breaking.sh` needs Go and the git tags** (CI checks out with `fetch-depth: 0`). Both pin their tool's version (Redocly 2.82.0 as build-bruh-api's `redoc-docs.sh`, oasdiff); bump it in the script. A lint rule is turned off only in `redocly.yaml`, with the reason.
- **`breaking.sh` compares both contracts with the latest `vX.Y.Z` tag** (rc tags ignored) and lets a higher major of `build-bruh-api.yaml`'s `info.version` through; with no release tag it passes.
- **CI is the shared stages of build-bruh-workflows,** pinned by commit SHA in `check.yml` and `release.yml` (the `release` job is the only one with `packages: write`). The workflows are linted by the Workflow lint stage (settings in `.github/zizmor.yml`).
- **Suppress a false positive only in the tool's ignore file** (`.semgrepignore`, `.gitleaksignore`, `.trivyignore`), each entry with a comment that says why.
