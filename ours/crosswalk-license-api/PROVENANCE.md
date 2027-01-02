# crosswalk-license-api: provenance

Our own Apache-2.0 module, published as `com.crosswalkdata:crosswalk-license-api` under the version in `VERSION`.

Every file was written new for this module by CrossWalk Data in 2027 and carries its SPDX header. No code was copied,
ported or decompiled from another library. The states and reason codes name ordinary licensing facts (trial, licensed,
ended, not activated, and so on).

Tests: `src/test` (JUnit 4). They build small checker jars at test time to check the class-loader fence, the
fallback and the one-checker rule.
