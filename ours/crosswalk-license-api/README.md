<!-- SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
     SPDX-License-Identifier: Apache-2.0 -->
# crosswalk-license-api

`com.crosswalkdata:crosswalk-license-api`, package `com.crosswalkdata.license.api`, Apache-2.0.

The open interface between the Helix platform and an optional licence checker. It holds plain values and one
service interface; no cryptography, key handling or licence file format.

- `LicenseChecker`: the service a checker provides (`META-INF/services/com.crosswalkdata.license.api.LicenseChecker`).
- `LicenseSnapshot`, `LicenseDetails`, `Grant`, `EntitlementAnswer`, `ActivationInfo`, `LicenseState`, `CheckResult`,
  `LicenseCheckException`: what a checker answers.
- `LicenseCheckers`: finds the installed checker. `fromFolder(dir)` loads the `*.jar` files of a folder with a class
  loader that shares only this package and the JDK with the host, so a checker cannot use the host's classes.
  Exactly one checker is used; none, more than one, or any load error gives `NoLicenseChecker`. It never throws.
- `NoLicenseChecker`: used when no checker is installed.

## What a checker may decide

A checker only answers whether CrossWalk's own licensed add-ons may be used (`entitlement(id)`). The platform never
asks a checker whether it may start, run, be changed or be redistributed, and it works fully without one: with
`NoLicenseChecker` every licensed add-on is off and nothing else changes.

## Build

`mvn verify` (Java 17). Published by this repository's build workflow under `VERSION`.
