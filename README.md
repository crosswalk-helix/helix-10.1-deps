# helix-10.1-deps

Maven registry (GitHub Packages) of the open-source 10.1 artifacts that CrossWalk's helix-10.1 branches need and that are not on Maven Central. Every artifact here is built by this repository's workflow from a public upstream commit. Nothing is copied from another registry.

Consumers: CrossWalk's helix-10.1 branches of pentaho-platform, data-access and pentaho-scheduler-plugin.

## What is here
- `sources.yml`: the upstream repositories, the pinned commit of each, the modules to build, and the build stage.
- `.github/workflows/build.yml`: the builder. It is started by hand, for one stage or one repository.
- `scripts/check-source.sh`: runs before each build.
  - **Licence:** the licence file at the pinned commit must be an open licence on the allow-list. Otherwise the build stops and the repository is reported.
  - **Ancestry:** no commit in the pinned history may add the text of the Business Source License, and the tree at the pinned commit must not contain it.
- `.github/ci/settings.xml`: Maven settings for the builder. Central and this registry only. Every other repository an upstream pom names is mirrored away.
- `ours/`: our own modules, Apache-2.0, for libraries the 10.1 poms need that have no published licence or source. Each one has a `PROVENANCE.md` that lists where every file comes from. They are built by the same workflow (`repository: ours` in `sources.yml`), with their tests, at the commit the run starts from.
- `docs/manifest.md`: the manifest format. Each build writes one manifest file, kept as a workflow artifact (90 days), attached to the run, and committed to `manifests/`.

## Rules
- Only public upstream commits, pinned in `sources.yml`. A pin moves only by a reviewed pull request.
- Only open licences. A repository whose pinned commit is not open-licensed is dropped and reported.
- No credentials in files or logs. The workflow deploys with its own `GITHUB_TOKEN` (`packages: write` on this repository).
- Versions stay what the helix-10.1 poms ask for, so consumers need no pom changes.
- Version check: `scripts/check-pdi-build-collisions.py`: a pull-request check that no version here has the shape of a version crosswalk-data/pdi-build publishes (bare `X.Y.Z`, `X.Y.Z-rc.N`, legacy `9.4.0.0-N` / `10.1.0.0-N`). Registry versions are `<upstream base>-helixN` or the upstream SNAPSHOT. Exceptions (artifacts pdi-build does not publish) are listed in `scripts/pdi-build-exceptions.txt`. With `--published <releases/V/files.tsv>` the script also compares exact coordinates; CI cannot read pdi-build, so it checks the shape only.

## Reading the registry
Consumers add the repository `https://maven.pkg.github.com/crosswalk-helix/helix-10.1-deps` with a read-only token from their own secrets. See pentaho-platform helix-10.1's `.github/ci/settings.xml`.

## Versions of our own modules
Each module in `ours/` has a `VERSION` file with the version it is published under. `scripts/check-ours-versions.py` (a pull-request check) compares it with `sources.yml` and the pom, and rejects a bare upstream-style number on a group that upstream could publish under.
