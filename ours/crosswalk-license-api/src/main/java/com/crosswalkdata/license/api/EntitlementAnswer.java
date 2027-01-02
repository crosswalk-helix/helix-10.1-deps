/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

/**
 * The answer for one entitlement id.
 *
 * @param state  what the licence allows for this id now
 * @param usable whether the licensed add-on may be used now
 * @param code   a stable reason code, empty when fully licensed: NO_CHECKER, NO_LICENSE, NOT_ACTIVATED, WRONG_MACHINE,
 *               INVALID_LICENSE, CLOCK_BACK, NOT_INCLUDED, NOT_YET_ACTIVE, ENDED, ENDING, GRACE, TRIAL,
 *               NOT_A_LICENSE_ID or CHECK_FAILED. Callers turn it into their own sentence.
 * @param date   the date the code refers to (epoch millis; 0 = none), e.g. when a grant starts or ends
 * @param endsAt when the entitlement ends (epoch millis; 0 = never or unknown)
 */
public record EntitlementAnswer( LicenseState state, boolean usable, String code, long date, long endsAt ) { }
