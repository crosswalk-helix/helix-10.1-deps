/* SPDX-FileCopyrightText: 2026 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0 */

package org.pentaho.support.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;
import org.pentaho.support.encryption.PasswordEncoderException;

public class XmlParseExceptionTest {

  @Test
  public void constructorsKeepMessageAndCause() {
    Throwable cause = new RuntimeException( "c" );
    assertNull( new XmlParseException().getMessage() );
    assertEquals( "m", new XmlParseException( "m" ).getMessage() );
    assertSame( cause, new XmlParseException( cause ).getCause() );
    XmlParseException both = new XmlParseException( "m", cause );
    assertEquals( "m", both.getMessage() );
    assertSame( cause, both.getCause() );
  }

  @Test
  public void unrelatedToPasswordEncoderException() {
    assertFalse( XmlParseException.class.isAssignableFrom( PasswordEncoderException.class ) );
    assertFalse( PasswordEncoderException.class.isAssignableFrom( XmlParseException.class ) );
  }
}
