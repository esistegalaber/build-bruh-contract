# build-bruh-contract

The Build Bruh API contracts, the source of truth for every client, and the clients generated from them:

| File | Contract |
|---|---|
| `spec/src/main/resources/openapi/build-bruh-api.yaml` | the REST API (`/api/v1/...`) |
| `spec/src/main/resources/auth-openapi/build-bruh-user.yaml` | the user contract (`/api/auth/...`): the signed-in user, sign-out and tokens |

Every release `vX.Y.Z` publishes the contracts and three clients, all as version `X.Y.Z`, the `info.version` of `build-bruh-api.yaml`:

| Artifact | Where | What |
|---|---|---|
| `com.egalaber.buildbruh:build-bruh-contract:X.Y.Z` | GitHub Packages (Maven) | the spec jar: both contracts at `openapi/build-bruh-api.yaml` and `auth-openapi/build-bruh-user.yaml` |
| `com.egalaber.buildbruh:build-bruh-client:X.Y.Z` | GitHub Packages (Maven) | the Java client (openapi-generator `java`, `restclient`), packages `com.egalaber.buildbruh.client`, `.client.model`, `.client.invoker` |
| `@esistegalaber/build-bruh-contract@X.Y.Z` | GitHub Packages (npm) | the TypeScript types of both contracts (openapi-typescript), subpaths `/api` and `/user` |
| `github.com/esistegalaber/build-bruh-contract@vX.Y.Z` | the Go module proxy (the git tag) | the Go client (oapi-codegen): package `api`, models and client |
| `build-bruh-api.yaml`, `SHA256SUMS` | the GitHub release `vX.Y.Z` (from `v1.0.1`), no login needed | the REST contract file and its checksum |

The files were moved here unchanged from build-bruh-api (commit `c645181c65d3c049cbf45ad9d7d6a86006cd9b45`, branch `main`).

## Layout

| Path | What |
|---|---|
| `pom.xml` | the parent `build-bruh-contract-parent` (`${revision}`, plugin versions, `distributionManagement`) |
| `spec/` | Maven module `build-bruh-contract`: the contracts and the specs that check them |
| `java-client/` | Maven module `build-bruh-client`: the client, generated at `generate-sources` into `target/`, never committed |
| `typescript/` | the npm package: `npm run generate` writes `api.d.ts` and `user.d.ts` (ignored by git, generated at publish) |
| `api/`, `go.mod` | the Go client: `client.gen.go` is generated and **committed**, because the Go proxy serves the tag's files |

## Build and test

Java 25 (`.sdkmanrc`), the Maven wrapper; Node and Go for the other two clients. No Docker needed.

```bash
./mvnw verify                    # the spec jar and the Java client, and their specs
cd typescript && npm ci && npm run generate && npm test   # packs the types and type-checks them in a fixture project
go generate ./api && go vet ./... && go test ./...        # regenerates the Go client and tests it
```

The content rules of the contracts (security schemes, the shared `401` and `409` responses, names, the `data` and merge-data descriptions) live in `ContractContentSpec`. The specs check that the project version is `info.version` or its release candidate (`X.Y.Z-rc.N`), that both contracts are in the jar and parse as OpenAPI 3 documents, and that the Java client reads a `date-time` as `java.time.Instant`. The project version is `${revision}` in `pom.xml` (default `1.0.0`, the current `info.version`); a release sets it with `-Drevision=X.Y.Z`. The flatten plugin writes the concrete version into the installed and deployed POMs.

The generators and their versions: openapi-typescript 7.13.0 (`typescript/package.json`), oapi-codegen v2.9.0 (the `tool` line in `go.mod`, options in `api/oapi-codegen.yaml`), openapi-generator 7.28.0 (`java-client/pom.xml`, with the options of build-bruh-mcp's generator: `useSpringBoot4`, `useJackson3`, `DateTime=Instant`).

After a change to `build-bruh-api.yaml`, run `go generate ./api` and commit `api/client.gen.go`: the `go` job of `check.yml` fails when the committed client isn't what the contract generates.

## Local install

```bash
./install-local.sh               # or ./install-local.sh -Drevision=1.1.0-rc.1
```

Builds every artifact and makes it usable by the consumers: `./mvnw install` puts the spec jar and the Java client into `~/.m2`, `npm pack` writes the tarball `typescript/esistegalaber-build-bruh-contract-0.0.0.tgz`, and `go generate ./api` regenerates the Go client. The script prints the tarball's path and the line for the consumer's `go.mod`:

```
replace github.com/esistegalaber/build-bruh-contract => /path/to/this/checkout
```

In a consumer: depend on the Maven version it printed (the Maven repository `~/.m2` resolves it without authentication), `npm install <tarball>`, and add the `replace` line (and `go get github.com/esistegalaber/build-bruh-contract@v0.0.0` if the module isn't required yet).

## Lint

```bash
./lint.sh
```

Runs Redocly CLI (pinned in the script; needs Node, `npx`) on both contracts with `redocly.yaml` (the `recommended` ruleset). Errors fail the run, warnings don't. A rule the contracts break today is turned off in `redocly.yaml`, with the reason.

## Breaking-change check

```bash
./breaking.sh
```

Runs oasdiff (pinned in the script; needs Go) on each contract against its state at the latest release tag `vX.Y.Z` (rc tags are ignored) and fails on a breaking change (`--fail-on ERR`). It passes without comparing when there is no release tag yet, or when the major of `info.version` is higher than the tag's: raise the major to ship a breaking change. It needs the tags (`git fetch --tags`).

A new major also changes the Go module path: from `v2` on it must be `github.com/esistegalaber/build-bruh-contract/v2` (in `go.mod` and in every import of the package), or `go get` refuses the tag.

## Release

1. Set `info.version` in `build-bruh-api.yaml` to `X.Y.Z` and the default of `${revision}` in `pom.xml` to the same, in a PR, and merge it. The spec of the same name fails if the two differ.
2. Tag the merge commit `vX.Y.Z` and push the tag (a GitHub release `vX.Y.Z` does both).
3. `release.yml` runs `check.yml` first. Its `release` job then runs `./release-check.sh`, which fails unless the tag is `vX.Y.Z` or `vX.Y.Z-rc.N` for `info.version` `X.Y.Z`, then `./mvnw -B deploy -Drevision=<version>` (the spec jar and the Java client, to `https://maven.pkg.github.com/esistegalaber/build-bruh-contract`) and `npm publish` from `typescript/` (`https://npm.pkg.github.com`). The Go client needs only the tag. Any other tag fails and publishes nothing. GitHub Packages rejects a version that exists, so a forgotten bump fails instead of overwriting. Only `release.yml` has `packages: write`.
4. The `assets` job then attaches `build-bruh-api.yaml` (the file of the tagged commit) and `SHA256SUMS` to the tag's GitHub release, creating the release (a pre-release for `-rc.N`) when the tag was pushed without one. It is the only job with `contents: write`. It never replaces a file (no `--clobber`): published files are immutable.
5. The `register` job then registers the build in Build Bruh with the Register build stage: `artifact` is the spec jar's coordinates `com.egalaber.buildbruh:build-bruh-contract:<version>`, rc tags too (Actions secret `BRUH_TOKEN`, a Team token `build-bruh-contract`). It only warns when Build Bruh fails: the release stays green.

A push to `main` runs `release.yml` too, but publishes nothing (`release` and `assets` are skipped): after the checks passed, `register` registers the build with `version` `sha-<7>` and the Go module at the commit, `github.com/esistegalaber/build-bruh-contract@<full sha>`, as `artifact`. Tags and `main` share one workflow, so their build numbers can't collide. Check runs and PRs register nothing.

Check a tag locally: `./release-check.sh v1.2.3` prints the version to publish or fails. Nothing else publishes: no snapshots from `main` or PRs.

Download the contract file of a release without a login, and check it:

```sh
curl -fsSLO https://github.com/esistegalaber/build-bruh-contract/releases/download/vX.Y.Z/build-bruh-api.yaml
curl -fsSLO https://github.com/esistegalaber/build-bruh-contract/releases/download/vX.Y.Z/SHA256SUMS
sha256sum -c SHA256SUMS   # shasum -a 256 -c SHA256SUMS on macOS
```

`build-bruh-user.yaml` is not attached: it is no public API and stays in the packages. `v1.0.0` has no files; the first release with them is `v1.0.1`.

### Pre-releases

A tag `vX.Y.Z-rc.N` (N is 1 or more; mark the GitHub release as a pre-release) publishes every artifact as `X.Y.Z-rc.N`: `info.version` stays `X.Y.Z`, so a release candidate needs no commit. The npm package gets the dist-tag `rc`, so `latest` keeps pointing at the last release. Published versions are immutable, also on the Go proxy: each try gets a new N. Consumers test a candidate by pinning it (`go get github.com/esistegalaber/build-bruh-contract@vX.Y.Z-rc.N`, `npm install @esistegalaber/build-bruh-contract@X.Y.Z-rc.N`, the Maven version).

## Use it

Reading a GitHub Packages package needs authentication, also in the same organisation: a personal access token (classic) with `read:packages`.

- **Maven** (spec jar and Java client): the token in `~/.m2/settings.xml` under the server id `github`, and the repository `https://maven.pkg.github.com/esistegalaber/build-bruh-contract` in the consumer's `pom.xml`. The Java client needs spring-web, Jackson 3 and `jakarta.annotation-api`; it brings them with the versions of Spring Boot 4.2.0, which the consumer's own Boot overrides.
- **npm:** in the consumer's `.npmrc`: `@esistegalaber:registry=https://npm.pkg.github.com` and `//npm.pkg.github.com/:_authToken=<token>`. Then `import type { paths } from '@esistegalaber/build-bruh-contract/api'` (or `/user`). The package holds declarations only, no JavaScript.
- **Go:** `go get github.com/esistegalaber/build-bruh-contract@vX.Y.Z`, then `import "github.com/esistegalaber/build-bruh-contract/api"` (`api.NewClientWithResponses`).

## CI

`check.yml` runs on pushes to `main` and PRs (and is called by `release.yml`, which also runs on pushes to `main` and so runs the checks twice there; the runs queue in one group):

| Job | What |
|---|---|
| `build` | the Maven build (`./mvnw -B verify`: both modules and their specs), Dependency scan (Trivy) |
| `contract` | `./lint.sh`, `./breaking.sh` (checks out the whole history with tags) |
| `typescript` | `npm ci`, `npm run generate`, `npm pack`, and the type-check of the tarball in `typescript/fixture` |
| `go` | `go generate ./api && git diff --exit-code -- api`, `go vet ./...`, `go test ./...` |
| `security` | Semgrep and gitleaks (shared stage) |
| `workflow-lint` | actionlint and zizmor (shared stage; settings in `.github/zizmor.yml`) |

The `build`, `security` and `workflow-lint` jobs are the shared stages of [build-bruh-workflows](https://github.com/esistegalaber/build-bruh-workflows), pinned to a release by its commit SHA; Dependabot bumps the pins, and the npm, Go and Maven dependencies. There is no coverage gate: the repo has no main code.

## Licence

MIT, see `LICENSE`, from the release after `v1.0.0` on. Up to `v1.0.0` the releases are under Apache-2.0.
