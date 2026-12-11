# build-bruh-contract

The Build Bruh API contracts, the source of truth for every client:

| File | Contract |
|---|---|
| `src/main/resources/openapi/build-bruh-api.yaml` | the REST API (`/api/v1/...`) |
| `src/main/resources/auth-openapi/build-bruh-user.yaml` | the user contract (`/api/auth/...`): the signed-in user, sign-out and tokens |

Both are released together as the spec jar `com.egalaber.buildbruh:build-bruh-contract:X.Y.Z`, which keeps the two files at the paths `openapi/build-bruh-api.yaml` and `auth-openapi/build-bruh-user.yaml`. The version is `info.version` of `build-bruh-api.yaml`.

The files were moved here unchanged from build-bruh-api (commit `c645181c65d3c049cbf45ad9d7d6a86006cd9b45`, branch `main`).

## Build and test

Java 25 (`.sdkmanrc`), Maven wrapper. No Docker needed.

```bash
./mvnw verify    # build the jar and run the specs
./mvnw install   # also puts com.egalaber.buildbruh:build-bruh-contract:1.0.0 into ~/.m2
```

The specs check that `info.version` equals the project version and that both contracts are in the jar and parse as OpenAPI 3 documents. The project version is `${revision}` in `pom.xml` (default `1.0.0`, the current `info.version`); a release sets it with `-Drevision=X.Y.Z`. The flatten plugin writes the concrete version into the installed and deployed POM.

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

## Release

1. Set `info.version` in `build-bruh-api.yaml` to `X.Y.Z` in a PR and merge it. `pom.xml`'s `${revision}` default stays: the spec of the same name fails if the two differ.
2. Tag the merge commit `vX.Y.Z` and push the tag.
3. `release.yml` runs `check.yml` first. Its `release` job then runs `./release-check.sh`, which fails unless the tag equals `info.version`, and `./mvnw -B deploy -Drevision=X.Y.Z` to GitHub Packages (`https://maven.pkg.github.com/esistegalaber/build-bruh-contract`). Any other tag (an rc tag too) fails and publishes nothing. GitHub Packages rejects a version that exists, so a forgotten bump fails instead of overwriting. Only `release.yml` has `packages: write`.

Check the tag locally: `./release-check.sh v1.2.3` prints the version or fails. Nothing else publishes: no snapshots from `main` or PRs.

## Use it

Reading the package needs authentication, also in the same organisation: a personal access token (classic) with `read:packages` in `~/.m2/settings.xml` under the server id `github`, with the repository `https://maven.pkg.github.com/esistegalaber/build-bruh-contract` in the consumer's `pom.xml`. Or run `./mvnw install` here: the version in `~/.m2` resolves too.

## CI

`check.yml` runs on pushes to `main` and PRs (and is called by `release.yml`):

| Job | What |
|---|---|
| `build` | the Maven build (`./mvnw -B verify`), Dependency scan (Trivy) |
| `contract` | `./lint.sh`, `./breaking.sh` (checks out the whole history with tags) |
| `security` | Semgrep and gitleaks (shared stage) |
| `workflow-lint` | actionlint and zizmor (shared stage; settings in `.github/zizmor.yml`) |

The `build`, `security` and `workflow-lint` jobs are the shared stages of [build-bruh-workflows](https://github.com/esistegalaber/build-bruh-workflows), pinned to a release by its commit SHA; Dependabot bumps the pins. That repo is private, so `.github/dependabot.yml` reads it through a `git` registry with the Dependabot secret `BUILD_BRUH_WORKFLOWS_TOKEN` (a fine-grained token with Contents read-only on build-bruh-workflows; replace it when it expires, see that repo's README). There is no coverage gate: the repo has no main code.

## Licence

AGPL-3.0-only, see `LICENSE`.
