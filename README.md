# helix-10.1-deps

Maven registry (GitHub Packages) of the open-source 10.1 artifacts that CrossWalk's helix-10.1 branches need and that are not on Maven Central. Every artifact here is built by this repository's workflow from a public upstream commit. Nothing is copied from another registry.

Consumers: CrossWalk's helix-10.1 branches of pentaho-platform, data-access and pentaho-scheduler-plugin.

## What is here
- `sources.yml`: the upstream repositories, the pinned commit of each, the modules to build, and the build stage.
- `versions.lock`: the build inputs and the version of each `sources.yml` row (see Versions below).
- `.github/workflows/build.yml`: the builder of one stage. Started by hand (`stage`, optional `only`), or by the build chain.
- `.github/workflows/chain.yml`: the build chain. A push to `main` that changes `sources.yml`, `versions.lock`, `patches/` or `ours/` plans what changed and, after a person approves the run (`release` environment), builds it stage after stage (see Build chain below).
- `scripts/check-source.sh`: runs before each build.
  - **Licence:** the licence file at the pinned commit must be an open licence on the allow-list. Otherwise the build stops and the repository is reported.
  - **Ancestry:** no commit in the pinned history may add the text of the Business Source License, and the tree at the pinned commit must not contain it.
- `.github/ci/settings.xml`: Maven settings for the builder. Central and this registry only. Every other repository an upstream pom names is mirrored away.
- `ours/`: our own modules, Apache-2.0, for libraries the 10.1 poms need that have no published licence or source. Each one has a `PROVENANCE.md` that lists where every file comes from. They are built by the same workflow (`repository: ours` in `sources.yml`), with their tests, at the commit the run starts from.
- `docs/manifest.md`: the manifest format. Each build writes one manifest file, kept as a workflow artifact (90 days), attached to the run, and committed to `manifests/`.
- `docs/tags.md`: run tags `registry-YYYYMMDD-N`. **Off** until the user's policy yes (CWBA-1325).
- `docs/pin-bump.md`: after a publish, a pin-bump PR in pentaho-platform helix-10.1 (needs the secret `HELIX_DISPATCH_TOKEN`; without it the run summary gives the lines for the manual path).

## Rules
- Only public upstream commits, pinned in `sources.yml`. A pin moves only by a reviewed pull request.
- Only open licences. A repository whose pinned commit is not open-licensed is dropped and reported.
- No credentials in files or logs. The workflow deploys with its own `GITHUB_TOKEN` (`packages: write` on this repository).
- Versions stay what the helix-10.1 poms ask for, so consumers need no pom changes.
- Version check: `scripts/check-pdi-build-collisions.py`: a pull-request check that no version here has the shape of a version crosswalk-data/pdi-build publishes (bare `X.Y.Z`, `X.Y.Z-rc.N`, legacy `9.4.0.0-N` / `10.1.0.0-N`). Registry versions are `<upstream base>-helixN` or the upstream SNAPSHOT. Exceptions (artifacts pdi-build does not publish) are listed in `scripts/pdi-build-exceptions.txt`. With `--published <releases/V/files.tsv>` the script also compares exact coordinates; CI cannot read pdi-build, so it checks the shape only.
- Published versions: `scripts/check-published.py` runs in the build, before anything is uploaded, so a published release version is never replaced. Before the build it compares the row's manifest (`manifests/<name>-<version>.json`) with the registry: all files there with the recorded sha256 means up to date and the row stops, green; other content fails the row. After `mvn install` it asks the registry for each built artifact: an artifact that is not there is uploaded, one there with the same sha256 is left alone, and one there with other content fails the row if the row names it in `modules` (or builds the whole repository). An artifact built only as a dependency of a named module (`-am`) that another row published is left as published. So a row can add a module at a version that already holds its parent and siblings, with no patch that skips their upload. The build also runs the pdi-build version check above. SNAPSHOT rows deploy as before.

## Build chain
`scripts/detect-changes.py` compares the push with the commit before it. A row builds when it is new, when one of its build inputs in `sources.yml` changed (repository, ref, commit, modules, jdk, properties, release_version), when `patches/<name>.patch` changed, or, for an `ours/*` row, when a file under `ours/<name>/` changed. Comments, `stage`, `exception`, `needs` and files elsewhere (README, docs, workflows) build nothing.

A row's optional `needs` lists rows in earlier stages it builds against. When one of them builds, the row is rebuilt too if its version is a SNAPSHOT. A release row is not: its version is uploaded once and its own inputs did not change, so the plan reports it and leaves it out. To rebuild it, change its row (which gives it a new version).

The chain then calls `build.yml` once per stage that has rows, in the order `0 1 2 2b 3 3b 4 4b 4c 5 6 7 8 9`. A failed stage stops the later ones. The plan is in the run summary. **Merging does not publish by itself:** the plan runs without approval, and the stages wait until a person approves the run in the repository's `release` environment. Rejecting it publishes nothing. Started by hand, the chain builds the rows named in its `rows` input, with their dependents. `build.yml`'s own `stage` and `only` inputs stay the manual way to build one stage.

## Reading the registry
This repository is public: anyone can read its sources, workflows and manifests. The packages still need a token to read, because GitHub Packages asks for one even for a public Maven package: a token with `read:packages` (outside Actions, a classic personal access token; inside Actions, the workflow's own `GITHUB_TOKEN` when the repository has access). Consumers add the repository `https://maven.pkg.github.com/crosswalk-helix/helix-10.1-deps` with that token from their own secrets. See pentaho-platform helix-10.1's `.github/ci/settings.xml`.

## Versions
Versions are not typed by hand. `versions.lock` records, for every row of `sources.yml`, the build inputs (repository, commit, modules, JDK, Maven properties, the sha256 of `patches/<name>.patch`, and for `ours/*` the sha256 of the module's files) and where the version comes from:
- upstream-derived release rows: `<upstream base>-helixN`, with N in the lock. `release_version` in `sources.yml` must equal it.
- `ours/*` rows: `ours/<name>/VERSION`.
- rows without `release_version`: the upstream pom's version at the pinned commit (a SNAPSHOT, or an upstream release such as `0.4.0`), recorded for the version list.

`scripts/versions.py check` (a pull-request check, and the first step of the build's `plan` job) fails when the lock and `sources.yml` disagree. After changing a row, a patch or an `ours/*` module, run `python3 scripts/versions.py update`: it rewrites the lock and, for a helix row whose inputs changed, sets `release_version` to the next free N (one more than the highest N of any row from the same upstream repository with the same base). A changed `ours/*` module needs a new `VERSION` first. `scripts/versions.py list` prints the version of every row.

The published sha256 of each file is not in the lock: it is in `manifests/<name>-<version>.json`, which the build's registry check (`scripts/check-published.py`) reads.

## Versions of our own modules
Each module in `ours/` has a `VERSION` file with the version it is published under. `scripts/check-ours-versions.py` (a pull-request check) compares it with `sources.yml` and the pom, and rejects a bare upstream-style number on a group that upstream could publish under.
