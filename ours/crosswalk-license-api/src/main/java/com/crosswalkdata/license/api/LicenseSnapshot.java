/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.util.Optional;
/** The licence as last read. {@code details} is empty when nothing readable is installed. */
public record LicenseSnapshot( LicenseState state, CheckResult result, String reason, boolean fromFile,
                               boolean clockSetBack, boolean inGracePeriod, Optional<LicenseDetails> details ) {
  public static LicenseSnapshot none( CheckResult result, String reason ) {
    return new LicenseSnapshot( LicenseState.NOT_LICENSED, result, reason, false, false, false, Optional.empty() );
  }
}
