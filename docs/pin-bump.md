# Pin-bump PR in the platform after a publish (CWBA-1326)

The platform pins every release artifact it takes from this registry: a version property in its poms, and a line in `.github/ci/registry-pins.txt` with the jar's sha256. When this registry publishes a new release version, both change together, in one PR on `rmansoor/pentaho-platform` `helix-10.1`. The reviewer merges it; nothing merges it automatically.

## Automatic path (needs the token)
After a publish, the `pin-bump` job (in `build.yml` for a run started by hand, in `chain.yml` once per chain run) runs `scripts/notify-platform.py`. It reads the release manifests the run committed and sends:

```
POST /repos/rmansoor/pentaho-platform/dispatches
{"event_type": "helix-10.1-deps-published",
 "client_payload": {"repository": "crosswalk-helix/helix-10.1-deps", "commit": "<manifests commit>",
                    "run": "<run url>", "branch": "helix-10.1",
                    "manifests": ["manifests/<name>-<version>.json", ...]}}
```

The platform-side workflow (a separate PR in the platform, by its owner) listens for `repository_dispatch` of that type. It reads the listed manifests from this public repository at `commit`, changes the version property and the `registry-pins.txt` lines, and opens the PR. It never enables auto-merge.

The token is the repository secret `HELIX_DISPATCH_TOKEN`: a fine-grained token with `contents: write` on `rmansoor/pentaho-platform` (what `repository_dispatch` needs). The user creates it (CWBA-1314). **Without it, the job succeeds and prints a notice; nothing is sent.** A run started by hand can also turn the job off with the `notify_platform` input.

## Manual path (always available)
Every pin-bump job writes, in the run summary, the `registry-pins.txt` lines of the published jars (sources jars, poms and SNAPSHOTs are left out). Each line is marked `# was <old version>`, `# new pin` or `# unchanged` against the platform's current file. To bump by hand, open a PR on `helix-10.1` that changes the version property in the poms and those lines together, as the header of `registry-pins.txt` says.
