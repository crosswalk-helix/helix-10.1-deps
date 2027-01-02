/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.util.List;
/** The readable facts of an accepted licence file: what the console and log show. Plain values, no crypto. */
public record LicenseDetails( String licenseId, String customer, String edition, boolean trial, long issuedAt,
                              long endsAt, long graceEndsAt, String keyId, Long revision, List<Grant> grants,
                              String instances, String activationId ) {
  public LicenseDetails { grants = grants == null ? List.of() : List.copyOf( grants ); }
  public boolean isPerpetual() { return endsAt == 0; }
}
