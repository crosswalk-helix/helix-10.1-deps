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
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;

import org.junit.Test;

/**
 * Values written by servers in use today must read back unchanged, through the entry points the 10.1 callers use:
 * Kettle's DecryptingDataSource, simple-jndi's SJDataSource ({@code Encr.getInstance().decryptPasswordOptionallyEncrypted})
 * and the platform's migration tool (the same method, by reflection).
 */
public class EncrCompatibilityTest {

  /** From pentaho-platform 10.1, CommandLineProcessorPasswordTest: the stored form of "password". */
  private static final String STORED_PASSWORD = "Encrypted 2be98afc86aa7f2e4bb18bd63c99dbdde";

  @Test
  public void readsStoredValue() throws Exception {
    assertEquals( "password", Encr.getInstance().decryptPasswordOptionallyEncrypted( STORED_PASSWORD ) );
  }

  @Test
  public void writesTheSameStoredValue() throws Exception {
    assertEquals( STORED_PASSWORD, Encr.getInstance().encryptPasswordIfNotUsingVariables( "password" ) );
  }

  @Test
  public void knownVectorsFromThe90Tests() throws Exception {
    Encr e = Encr.getInstance();
    assertEquals( "Encrypted 2be98afc86aa7f2e4cb799d64cc9ba1dd", e.encryptPasswordIfNotUsingVariables( "String" ) );
    assertEquals( "2be98afc86aa7c3d6f84dfb2689caf68a", e.encryptPassword( "1234567890" ) );
    assertEquals( "1234567890", e.decryptPassword( "2be98afc86aa7c3d6f84dfb2689caf68a" ) );
    assertEquals( "1234567890", e.decryptPassword( "Encrypted 2be98afc86aa7c3d6f84dfb2689caf68a" ) );
  }

  @Test
  public void plainAndVariableValuesPassThrough() throws Exception {
    Encr e = Encr.getInstance();
    assertEquals( "plain", e.decryptPasswordOptionallyEncrypted( "plain" ) );
    assertNull( e.decryptPasswordOptionallyEncrypted( null ) );
    assertEquals( " ${VAR} String", e.encryptPasswordIfNotUsingVariables( " ${VAR} String" ) );
    assertEquals( " %%VAR%% String", e.encryptPasswordIfNotUsingVariables( " %%VAR%% String" ) );
  }

  @Test
  public void reflectiveCallAsTheMigrationToolMakesIt() throws Exception {
    Class<?> encr = Class.forName( "org.pentaho.support.encryption.Encr" );
    Object instance = encr.getMethod( "getInstance" ).invoke( null );
    Method m = encr.getMethod( "decryptPasswordOptionallyEncrypted", String.class );
    assertEquals( "password", m.invoke( instance, STORED_PASSWORD ) );
  }

  @Test
  public void constantsKeepTheirValues() {
    assertEquals( "kettle-password-encoder-plugins.xml", Encr.XML_FILE_KETTLE_PASSWORD_ENCODER_PLUGINS );
    assertEquals( "KETTLE_PASSWORD_ENCODER_PLUGIN", Encr.KETTLE_PASSWORD_ENCODER_PLUGIN );
    assertEquals( "KETTLE_PASSWORD_ENCODER_PLUGINS_FILE", Encr.KETTLE_PASSWORD_ENCODER_PLUGINS_FILE );
    assertEquals( "KETTLE_TWO_WAY_PASSWORD_ENCODER_SEED", Encr.KETTLE_TWO_WAY_PASSWORD_ENCODER_SEED );
    assertEquals( "Encrypted ", Encr.PASSWORD_ENCRYPTED_PREFIX );
    assertTrue( new KettleTwoWayPasswordEncoder().getPrefixes()[0].equals( Encr.PASSWORD_ENCRYPTED_PREFIX ) );
  }
}
