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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.pentaho.di.core.encryption.TwoWayPasswordEncoderInterface;
import org.pentaho.support.utils.XmlParseException;

public class PasswordEncoderLoaderTest {

  /** A test encoder that records that init() ran. */
  public static class GoodEncoder implements TwoWayPasswordEncoderInterface {
    public boolean initialized;

    @Override public void init() throws PasswordEncoderException {
      initialized = true;
    }

    @Override public String encode( String password ) {
      return password;
    }

    @Override public String encode( String password, boolean includePrefix ) {
      return password;
    }

    @Override public String decode( String encodedPassword, boolean optionallyEncrypted ) {
      return encodedPassword;
    }

    @Override public String decode( String encodedPassword ) {
      return encodedPassword;
    }

    @Override public String[] getPrefixes() {
      return new String[0];
    }
  }

  /** A test encoder whose init() fails. */
  public static class FailingEncoder extends GoodEncoder {
    static final PasswordEncoderException FAILURE = new PasswordEncoderException( "init failed" );

    @Override public void init() throws PasswordEncoderException {
      throw FAILURE;
    }
  }

  /** Does not implement the interface. */
  public static class NotAnEncoder {
  }

  /** Has no public no-arg constructor. */
  public static class NoDefaultConstructor extends GoodEncoder {
    public NoDefaultConstructor( String unused ) {
    }
  }

  @Rule public TemporaryFolder tmp = new TemporaryFolder();

  private String oldPlugin;
  private String oldFile;
  private ClassLoader oldLoader;

  @Before
  public void setUp() {
    oldPlugin = System.getProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGIN );
    oldFile = System.getProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGINS_FILE );
    oldLoader = Thread.currentThread().getContextClassLoader();
    System.clearProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGIN );
    System.clearProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGINS_FILE );
  }

  @After
  public void tearDown() {
    restore( Encr.KETTLE_PASSWORD_ENCODER_PLUGIN, oldPlugin );
    restore( Encr.KETTLE_PASSWORD_ENCODER_PLUGINS_FILE, oldFile );
    Thread.currentThread().setContextClassLoader( oldLoader );
  }

  private static void restore( String key, String value ) {
    if ( value == null ) {
      System.clearProperty( key );
    } else {
      System.setProperty( key, value );
    }
  }

  private static String entry( String ids, String className ) {
    return "<password-encoder-plugin id=\"" + ids + "\"><description>d</description><classname>" + className
      + "</classname></password-encoder-plugin>";
  }

  private static String doc( String... entries ) {
    return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><password-encoder-plugins>" + String.join( "", entries )
      + "</password-encoder-plugins>";
  }

  private File useFile( String content ) throws IOException {
    File f = tmp.newFile();
    Files.write( f.toPath(), content.getBytes( StandardCharsets.UTF_8 ) );
    System.setProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGINS_FILE, f.getAbsolutePath() );
    return f;
  }

  private static String name( Class<?> c ) {
    return c.getName();
  }

  @Test
  public void noFileGivesBuiltInEncoder() throws Exception {
    TwoWayPasswordEncoderInterface e = PasswordEncoderLoader.load( "Kettle" );
    assertEquals( KettleTwoWayPasswordEncoder.class, e.getClass() );
  }

  @Test
  public void noCachingBetweenCalls() throws Exception {
    assertNotSame( PasswordEncoderLoader.load( "Kettle" ), PasswordEncoderLoader.load( "Kettle" ) );
  }

  @Test
  public void loadWithPropertyUnsetGivesDefault() throws Exception {
    assertEquals( KettleTwoWayPasswordEncoder.class, PasswordEncoderLoader.load().getClass() );
  }

  @Test
  public void loadWithPropertyEmptyGivesDefault() throws Exception {
    System.setProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGIN, "" );
    assertEquals( KettleTwoWayPasswordEncoder.class, PasswordEncoderLoader.load().getClass() );
  }

  @Test
  public void loadUsesPluginProperty() throws Exception {
    useFile( doc( entry( "Other", name( GoodEncoder.class ) ) ) );
    System.setProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGIN, "Other" );
    assertEquals( GoodEncoder.class, PasswordEncoderLoader.load().getClass() );
  }

  @Test
  public void fileWithKettleEntry() throws Exception {
    useFile( doc( entry( "Kettle", name( KettleTwoWayPasswordEncoder.class ) ) ) );
    assertEquals( KettleTwoWayPasswordEncoder.class, PasswordEncoderLoader.load( "Kettle" ).getClass() );
  }

  @Test
  public void fileEntryOverridesBuiltIn() throws Exception {
    useFile( doc( entry( "Kettle", name( GoodEncoder.class ) ) ) );
    assertEquals( GoodEncoder.class, PasswordEncoderLoader.load( "Kettle" ).getClass() );
  }

  @Test
  public void fileWithoutKettleEntryStillGivesBuiltIn() throws Exception {
    useFile( doc( entry( "Other", name( GoodEncoder.class ) ) ) );
    assertEquals( KettleTwoWayPasswordEncoder.class, PasswordEncoderLoader.load( "Kettle" ).getClass() );
  }

  @Test
  public void idListMatches() throws Exception {
    useFile( doc( entry( "A, Kettle", name( GoodEncoder.class ) ) ) );
    assertEquals( GoodEncoder.class, PasswordEncoderLoader.load( "Kettle" ).getClass() );
    assertEquals( GoodEncoder.class, PasswordEncoderLoader.load( "A" ).getClass() );
  }

  @Test
  public void idMatchIsCaseSensitive() throws Exception {
    useFile( doc( entry( "Abc", name( GoodEncoder.class ) ) ) );
    expectPasswordEncoderException( "abc", "abc" );
  }

  @Test
  public void firstMatchingEntryWins() throws Exception {
    useFile( doc( entry( "X", name( GoodEncoder.class ) ), entry( "X", name( FailingEncoder.class ) ) ) );
    assertEquals( GoodEncoder.class, PasswordEncoderLoader.load( "X" ).getClass() );
  }

  @Test
  public void entriesWithoutIdOrClassAreSkipped() throws Exception {
    useFile( doc( "<password-encoder-plugin><classname>" + name( FailingEncoder.class )
        + "</classname></password-encoder-plugin>",
      "<password-encoder-plugin id=\"X\"><description>d</description></password-encoder-plugin>",
      "<password-encoder-plugin id=\" , \"><classname>" + name( FailingEncoder.class )
        + "</classname></password-encoder-plugin>",
      "<default-encoder id=\"X\"/>",
      entry( "X", "  " + name( GoodEncoder.class ) + "\n " ) ) );
    assertEquals( GoodEncoder.class, PasswordEncoderLoader.load( "X" ).getClass() );
  }

  @Test
  public void initIsCalledOnCreatedEncoder() throws Exception {
    useFile( doc( entry( "X", name( GoodEncoder.class ) ) ) );
    assertTrue( ( (GoodEncoder) PasswordEncoderLoader.load( "X" ) ).initialized );
  }

  @Test
  public void unknownIdThrowsWithId() throws Exception {
    useFile( doc( entry( "A", name( GoodEncoder.class ) ) ) );
    expectPasswordEncoderException( "Nope", "Nope" );
  }

  @Test
  public void unknownIdWithoutFileThrowsWithId() throws Exception {
    expectPasswordEncoderException( "Nope", "Nope" );
  }

  @Test
  public void nullIdThrows() throws Exception {
    expectPasswordEncoderException( null, "No encoder plugin" );
  }

  @Test
  public void blankIdThrows() throws Exception {
    expectPasswordEncoderException( "  ", "No encoder plugin" );
  }

  @Test
  public void missingPropertyFileThrowsWithPath() throws Exception {
    String path = new File( tmp.getRoot(), "missing.xml" ).getAbsolutePath();
    System.setProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGINS_FILE, path );
    expectPasswordEncoderException( "Kettle", path );
  }

  @Test
  public void malformedXmlThrows() throws Exception {
    useFile( "<password-encoder-plugins><oops></password-encoder-plugins>" );
    expectXmlParseException();
  }

  @Test
  public void doctypeThrows() throws Exception {
    useFile( "<?xml version=\"1.0\"?><!DOCTYPE password-encoder-plugins [<!ENTITY e \"x\">]>"
      + "<password-encoder-plugins/>" );
    expectXmlParseException();
  }

  @Test
  public void wrongRootThrows() throws Exception {
    useFile( "<something/>" );
    expectXmlParseException();
  }

  @Test
  public void classNotImplementingInterfaceThrows() throws Exception {
    useFile( doc( entry( "X", name( NotAnEncoder.class ) ) ) );
    expectPasswordEncoderException( "X", name( NotAnEncoder.class ) );
  }

  @Test
  public void classNotFoundThrowsWithCause() throws Exception {
    useFile( doc( entry( "X", "no.such.Encoder" ) ) );
    try {
      PasswordEncoderLoader.load( "X" );
      fail( "expected exception" );
    } catch ( PasswordEncoderException e ) {
      assertTrue( e.getMessage().contains( "no.such.Encoder" ) );
      assertTrue( e.getCause() instanceof ClassNotFoundException );
    }
  }

  @Test
  public void missingDefaultConstructorThrows() throws Exception {
    useFile( doc( entry( "X", name( NoDefaultConstructor.class ) ) ) );
    expectPasswordEncoderException( "X", name( NoDefaultConstructor.class ) );
  }

  @Test
  public void initFailurePropagatesUnchanged() throws Exception {
    useFile( doc( entry( "X", name( FailingEncoder.class ) ) ) );
    try {
      PasswordEncoderLoader.load( "X" );
      fail( "expected exception" );
    } catch ( PasswordEncoderException e ) {
      assertSame( FailingEncoder.FAILURE, e );
    }
  }

  @Test
  public void resourceFoundThroughContextClassLoaderIsUsed() throws Exception {
    File dir = tmp.newFolder( "cl" );
    Files.write( new File( dir, Encr.XML_FILE_KETTLE_PASSWORD_ENCODER_PLUGINS ).toPath(),
      doc( entry( "FromContext", name( GoodEncoder.class ) ) ).getBytes( StandardCharsets.UTF_8 ) );
    try ( URLClassLoader loader = new URLClassLoader( new URL[] { dir.toURI().toURL() }, oldLoader ) ) {
      Thread.currentThread().setContextClassLoader( loader );
      assertNotNull( loader.getResource( Encr.XML_FILE_KETTLE_PASSWORD_ENCODER_PLUGINS ) );
      assertEquals( GoodEncoder.class, PasswordEncoderLoader.load( "FromContext" ).getClass() );
    }
  }

  @Test
  public void propertyFileWinsOverResource() throws Exception {
    File dir = tmp.newFolder( "cl2" );
    Files.write( new File( dir, Encr.XML_FILE_KETTLE_PASSWORD_ENCODER_PLUGINS ).toPath(),
      doc( entry( "FromContext", name( GoodEncoder.class ) ) ).getBytes( StandardCharsets.UTF_8 ) );
    useFile( doc( entry( "FromFile", name( GoodEncoder.class ) ) ) );
    try ( URLClassLoader loader = new URLClassLoader( new URL[] { dir.toURI().toURL() }, oldLoader ) ) {
      Thread.currentThread().setContextClassLoader( loader );
      expectPasswordEncoderException( "FromContext", "FromContext" );
      assertEquals( GoodEncoder.class, PasswordEncoderLoader.load( "FromFile" ).getClass() );
    }
  }

  private static void expectPasswordEncoderException( String id, String messagePart ) throws XmlParseException {
    try {
      PasswordEncoderLoader.load( id );
      fail( "expected PasswordEncoderException" );
    } catch ( PasswordEncoderException e ) {
      assertTrue( e.getMessage(), e.getMessage().contains( messagePart ) );
    }
  }

  private static void expectXmlParseException() throws PasswordEncoderException {
    try {
      PasswordEncoderLoader.load( "Kettle" );
      fail( "expected XmlParseException" );
    } catch ( XmlParseException e ) {
      // expected
    }
  }
}
