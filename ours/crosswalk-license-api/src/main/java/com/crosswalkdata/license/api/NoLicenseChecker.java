/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.nio.file.Path;
import java.util.Optional;

/** Used when no checker is installed: the platform keeps working fully; licensed add-ons are off. */
public final class NoLicenseChecker implements LicenseChecker {
  /** The reason shown when no checker is installed. */
  public static final String REASON =
    "No licence checker is installed. The platform works fully; licensed add-ons are off.";
  /** The entitlement code answered for every id. */
  public static final String CODE = "NO_CHECKER";
  private static final LicenseSnapshot NONE = LicenseSnapshot.none( CheckResult.NO_CHECKER, REASON );
  private static final EntitlementAnswer OFF = new EntitlementAnswer( LicenseState.NOT_LICENSED, false, CODE, 0, 0 );

  @Override public void configure( Path licenseFolder, String productName ) { }
  @Override public LicenseSnapshot status() { return NONE; }
  @Override public LicenseSnapshot reload() { return NONE; }
  @Override public EntitlementAnswer entitlement( String entitlementId ) { return OFF; }
  @Override public Optional<String> pendingRequest() { return Optional.empty(); }
  @Override public String request( String licenseKey ) throws LicenseCheckException {
    throw new LicenseCheckException( REASON );
  }
  @Override public LicenseSnapshot activate( String activationCode ) throws LicenseCheckException {
    throw new LicenseCheckException( REASON );
  }
  @Override public void cancel() { }
  @Override public Optional<ActivationInfo> describe( String activationCode ) { return Optional.empty(); }
  @Override public String name() { return "none"; }
}
