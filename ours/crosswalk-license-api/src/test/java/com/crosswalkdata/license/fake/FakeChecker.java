/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.fake;

import com.crosswalkdata.license.api.ActivationInfo;
import com.crosswalkdata.license.api.CheckResult;
import com.crosswalkdata.license.api.EntitlementAnswer;
import com.crosswalkdata.license.api.LicenseChecker;
import com.crosswalkdata.license.api.LicenseSnapshot;
import com.crosswalkdata.license.api.LicenseState;

import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

/** A checker for tests, packed into a jar by the test: licensed for "helix.demo" only. */
public class FakeChecker implements LicenseChecker {
  @Override public void configure( Path licenseFolder, String productName ) { }
  @Override public LicenseSnapshot status() {
    return new LicenseSnapshot( LicenseState.LICENSED, CheckResult.VALID, "", true, false, false, Optional.empty() );
  }
  @Override public LicenseSnapshot reload() { return status(); }
  @Override public EntitlementAnswer entitlement( String id ) {
    boolean ok = "helix.demo".equals( id );
    return new EntitlementAnswer( ok ? LicenseState.LICENSED : LicenseState.NOT_LICENSED, ok, ok ? "" : "NOT_INCLUDED",
      0, 0 );
  }
  @Override public Optional<String> pendingRequest() { return Optional.empty(); }
  @Override public String request( String key ) { return "REQ-" + key; }
  @Override public LicenseSnapshot activate( String code ) { return status(); }
  @Override public void cancel() { }
  @Override public Optional<ActivationInfo> describe( String code ) {
    return Optional.of( new ActivationInfo( new UUID( 0, 1 ), "L-1", "org-1", 3 ) );
  }
  /** Says whether this class's loader can see a host class and the test framework. */
  @Override public String name() {
    return "fake host=" + visible( "com.crosswalkdata.license.host.HostOnly" ) + " junit=" + visible( "org.junit.Assert" );
  }

  private static boolean visible( String cls ) {
    try {
      Class.forName( cls, false, FakeChecker.class.getClassLoader() );
      return true;
    } catch ( ClassNotFoundException | LinkageError e ) {
      return false;
    }
  }
}
