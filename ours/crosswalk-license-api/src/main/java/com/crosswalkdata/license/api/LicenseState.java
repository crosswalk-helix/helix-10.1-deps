/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

/** What the installed licence allows now. Only ever gates CrossWalk's own closed features, never the platform. */
public enum LicenseState { NOT_LICENSED, TRIAL, LICENSED, ENDING, ENDED;
  public boolean isUsable() { return this == TRIAL || this == LICENSED || this == ENDING; } }
