/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.fake;

import com.crosswalkdata.license.host.HostOnly;

/** A checker that uses a host class when created: behind the fence it can't be loaded. */
public class LinksHostChecker extends FakeChecker {
  public LinksHostChecker() {
    HostOnly.touch();
  }
}
