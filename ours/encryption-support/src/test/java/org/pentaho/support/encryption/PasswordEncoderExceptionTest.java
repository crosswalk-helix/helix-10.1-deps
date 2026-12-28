/* SPDX-FileCopyrightText: 2026 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0 */

package org.pentaho.support.encryption;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class PasswordEncoderExceptionTest {

  @Test
  public void constructorsKeepMessageAndCause() {
    Throwable cause = new RuntimeException( "c" );
    assertNull( new PasswordEncoderException().getMessage() );
    assertEquals( "m", new PasswordEncoderException( "m" ).getMessage() );
    assertSame( cause, new PasswordEncoderException( cause ).getCause() );
    PasswordEncoderException both = new PasswordEncoderException( "m", cause );
    assertEquals( "m", both.getMessage() );
    assertSame( cause, both.getCause() );
  }
}
