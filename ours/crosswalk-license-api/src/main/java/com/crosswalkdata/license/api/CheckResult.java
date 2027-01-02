/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

/** Why a licence was or wasn't accepted (public reasons only; no key or signature details). */
public enum CheckResult { VALID, NOT_INSTALLED, NOT_ACTIVATED, WRONG_MACHINE, INVALID_SIGNATURE, MALFORMED, EXPIRED,
  CLOCK_ROLLBACK, NO_CHECKER }
