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
