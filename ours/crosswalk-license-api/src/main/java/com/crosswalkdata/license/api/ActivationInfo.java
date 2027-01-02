/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.util.UUID;

/** What an activation code says about itself: its id, the licence it carries and that licence's revision. */
public record ActivationInfo( UUID activationId, String licenseId, long revision ) { }
