/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

/** A licence request or activation the checker refused; the message is safe to show an administrator. */
public class LicenseCheckException extends Exception {
  public LicenseCheckException( String message ) { super( message ); }
  public LicenseCheckException( String message, Throwable cause ) { super( message, cause ); }
}
