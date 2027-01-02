/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

/** One entitlement in a licence. Times are epoch millis; 0 = none. count/unit are null when not counted. */
public record Grant( String id, long effectiveAt, long endsAt, Integer count, String unit ) {
  public boolean isActive( long now ) { return now >= effectiveAt && ( endsAt == 0 || now < endsAt ); }
}
