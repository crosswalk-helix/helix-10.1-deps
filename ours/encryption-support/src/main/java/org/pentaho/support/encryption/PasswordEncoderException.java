/* SPDX-FileCopyrightText: 2026 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0 */

package org.pentaho.support.encryption;

/**
 * Signals a failure; carries an optional message and cause.
 */
public class PasswordEncoderException extends Exception {

  private static final long serialVersionUID = 1L;

  public PasswordEncoderException() {
    super();
  }

  public PasswordEncoderException( String message ) {
    super( message );
  }

  public PasswordEncoderException( Throwable cause ) {
    super( cause );
  }

  public PasswordEncoderException( String message, Throwable cause ) {
    super( message, cause );
  }
}
