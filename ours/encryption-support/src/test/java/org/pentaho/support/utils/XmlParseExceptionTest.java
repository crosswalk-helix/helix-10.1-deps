/*
 * Copyright 2026 CrossWalk Data
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed
 * on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for
 * the specific language governing permissions and limitations under the License.
 */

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
