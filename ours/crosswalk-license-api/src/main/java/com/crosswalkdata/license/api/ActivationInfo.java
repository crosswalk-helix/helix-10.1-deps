/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.util.UUID;

/**
 * What an activation code says about itself, read without installing it.
 *
 * @param activationId   the activation's id
 * @param licenseId      the id of the licence it carries
 * @param organizationId the organization the licence belongs to; null when the licence names none
 * @param revision       that licence's revision
 */
public record ActivationInfo( UUID activationId, String licenseId, String organizationId, long revision ) { }
