/* SPDX-FileCopyrightText: 2026 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0 */

package org.pentaho.support.utils;

/**
 * Signals a failure; carries an optional message and cause.
 */
public class XmlParseException extends Exception {

  private static final long serialVersionUID = 1L;

  public XmlParseException() {
    super();
  }

  public XmlParseException( String message ) {
    super( message );
  }

  public XmlParseException( Throwable cause ) {
    super( cause );
  }

  public XmlParseException( String message, Throwable cause ) {
    super( message, cause );
  }
}
