# Run tags (policy draft, off)

**Status: off.** A tag is a release step. Nothing creates a run tag until the user gives a one-time yes to this policy. That yes gets linked on CWBA-1325.

## The policy
- One tag per build run that committed at least one manifest: `registry-YYYYMMDD-N` (UTC date; N counts from 1 each day).
- The tag points at the last `Manifests of run <id>` commit of that run. Its message names the run and lists the manifests the run committed (`manifests/<name>-<version>.json`).
- A run that published nothing (all rows up to date, or all failed) gets no tag. A chain with a failed stage gets no tag.
- Tags are never moved or deleted. A tag is a record of what the registry received in one run, not a version of anything.

## How it is switched on
- `build.yml` and `chain.yml`, started by hand: the `tag` input (boolean, default false).
- `chain.yml` on pushes to `main`: the repository variable `REGISTRY_TAG_RUNS` set to `on`. It is unset today.

The job runs `scripts/tag-run.sh`, which uses `scripts/next-tag.py` for the name. Its self-test (`scripts/test-tags.sh`) works only against a local scratch repository.

## Manifests (already durable)
Workflow artifacts expire after 90 days. The `manifests` job of `build.yml` therefore commits every successful build's manifest to `manifests/<name>-<version>.json` on `main` (docs/manifest.md). It runs for each stage of the chain too, because it is part of `build.yml`. The tags only add a name for "what one run published": the manifests themselves do not depend on them.
