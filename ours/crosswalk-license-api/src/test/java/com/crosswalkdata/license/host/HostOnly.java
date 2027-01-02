/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.host;

/** Stands for a platform class that a fenced checker must not see. */
public final class HostOnly {
  private HostOnly() { }

  public static void touch() { }
}
