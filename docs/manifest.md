# Manifest format

Each build of one upstream repository writes `manifest-<name>.json`. It is uploaded as a workflow artifact of the run (retained for 90 days) and attached to the run summary. For a run on `main`, the `manifests` job also commits it as `manifests/<name>-<version>.json` (the row's `release_version`, or the version of its artifacts), so the record outlives the artifact. Only builds whose deploy succeeded are committed. The registry's packages carry the same source commit in their `<scm>`, as upstream wrote it, plus the run id in the summary.

```json
{
  "format": 1,
  "name": "pentaho-commons-xul",
  "source": {
    "repository": "https://github.com/pentaho/pentaho-commons-xul",
    "ref": "10.1",
    "commit": "a1590614678791dbd7fbafe5f4adcbf2fdc466f3",
    "tag": null,
    "licence_file": "LICENSE.txt",
    "licence": "LGPL-2.1",
    "licence_sha256": "…"
  },
  "checks": {
    "licence_allowed": true,
    "bsl_text_in_history": false,
    "bsl_text_in_tree": false
  },
  "build": {
    "workflow_run": "https://github.com/crosswalk-helix/helix-10.1-deps/actions/runs/…",
    "jdk": "11",
    "maven_args": "-pl core,xul-swing -am",
    "release_version": null,
    "started": "2026-12-26T09:00:00Z"
  },
  "artifacts": [
    {
      "gav": "org.pentaho:commons-xul-core:jar:10.1.0.0-SNAPSHOT",
      "file": "commons-xul-core-10.1.0.0-SNAPSHOT.jar",
      "sha256": "…"
    }
  ]
}
```

Rules:
- `build.release_version` is the fixed version a source is published under (CWBA-1117), or null for a SNAPSHOT build. A published release version never changes: a new build gets a new version.
- `artifacts` lists every file the build deployed: jars, poms and test-jars, each with its sha256.
- The manifest is the record the build's registry check (`scripts/check-published.py before`) compares the registry with: a row whose files are all in the registry with these sha256 values is up to date and is not built again.
- `checks` must all be in the allowed state, or nothing is deployed and the run fails.
- Third-party jars published from pdi-build's committed folder use the same format. In that case `source.repository` is pdi-build, `source.commit` is pdi-build's commit, and each artifact also has a `licence` with the file that shows it.
