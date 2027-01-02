/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.util.List;
import java.util.UUID;

/**
 * The readable facts of an installed licence: what a console and a log show. Plain values, no crypto. Times are epoch
 * millis; 0 = none.
 *
 * @param revision     null when the licence has no revisions
 * @param instances    the instance limit in words; null when unlimited
 * @param activationId the installed activation; null when the licence was not installed by activation
 */
public record LicenseDetails( String licenseId, String customer, String organizationId, String edition, boolean trial,
                              long issuedAt, long endsAt, long graceEndsAt, String keyId, Long revision,
                              List<Grant> grants, String instances, UUID activationId ) {
  public LicenseDetails { grants = grants == null ? List.of() : List.copyOf( grants ); }
  public boolean isPerpetual() { return endsAt == 0; }
}
