/*! ******************************************************************************
 *
 * Pentaho Data Integration
 *
 * Copyright (C) 2002-2019 by Hitachi Vantara : http://www.pentaho.com
 *
 *******************************************************************************
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 ******************************************************************************/

package org.pentaho.support.encryption;

import org.eclipse.jetty.util.security.Password;
import org.pentaho.di.core.encryption.TwoWayPasswordEncoderInterface;
import org.pentaho.support.utils.XmlParseException;

/**
 * This class handles basic encryption of passwords in Kettle. Note that it's not really encryption, it's more
 * obfuscation. Passwords are <b>difficult</b> to read, not impossible.
 *
 * Ported from pentaho-kettle 9.0.0.0-R (core/.../encryption/Encr.java) to run without Kettle: the encoder comes
 * from {@link PasswordEncoderLoader} instead of the Kettle plugin registry, and the operations are instance
 * methods on {@link #getInstance()}.
 *
 * @author Matt
 * @since 17-12-2003
 *
 */
public class Encr {

  /** The XML file that lists the two-way password encoder plugins. */
  @SuppressWarnings( "squid:S2068" )
  public static final String XML_FILE_KETTLE_PASSWORD_ENCODER_PLUGINS = "kettle-password-encoder-plugins.xml";

  /** System property naming the password encoder plugin to use, by ID (Kettle is the default). */
  @SuppressWarnings( "squid:S2068" )
  public static final String KETTLE_PASSWORD_ENCODER_PLUGIN = "KETTLE_PASSWORD_ENCODER_PLUGIN";

  /** System property with an alternative location of the password encoder plugins XML file. */
  @SuppressWarnings( "squid:S2068" )
  public static final String KETTLE_PASSWORD_ENCODER_PLUGINS_FILE = "KETTLE_PASSWORD_ENCODER_PLUGINS_FILE";

  /** System property with the seed of the KettleTwoWayPasswordEncoder. */
  @SuppressWarnings( "squid:S2068" )
  public static final String KETTLE_TWO_WAY_PASSWORD_ENCODER_SEED = "KETTLE_TWO_WAY_PASSWORD_ENCODER_SEED";

  /**
   * The word that is put before a password to indicate an encrypted form. If this word is not present, the password is
   * considered to be NOT encrypted
   */
  @SuppressWarnings( "squid:S2068" ) public static final String PASSWORD_ENCRYPTED_PREFIX = "Encrypted ";

  private static final Encr instance = new Encr();

  private volatile TwoWayPasswordEncoderInterface encoder;

  public Encr() {
  }

  public static Encr getInstance() {
    return instance;
  }

  /**
   * Uses the encoder plugin with this ID from now on.
   */
  public synchronized void init( String encoderPluginId ) throws PasswordEncoderException, XmlParseException {
    encoder = PasswordEncoderLoader.load( encoderPluginId );
  }

  private TwoWayPasswordEncoderInterface encoder() throws PasswordEncoderException, XmlParseException {
    TwoWayPasswordEncoderInterface e = encoder;
    if ( e == null ) {
      synchronized ( this ) {
        if ( encoder == null ) {
          encoder = PasswordEncoderLoader.load();
        }
        e = encoder;
      }
    }
    return e;
  }

  /**
   * Old signature code, used in license keys, from the Kettle 1.x days.
   * @param signature
   * @param verify
   * @return
   * @deprecated
   */
  @Deprecated
  public static final boolean checkSignatureShort( String signature, String verify ) {
    return getSignatureShort( signature ).equalsIgnoreCase( verify );
  }

  /**
   * Old Kettle 1.x code used to get a short signature from a long version signature for license checking.
   * @param signature
   * @return
   * @deprecated
   */
  @Deprecated
  public static final String getSignatureShort( String signature ) {
    String retval = "";
    if ( signature == null ) {
      return retval;
    }
    int len = signature.length();
    if ( len < 6 ) {
      return retval;
    }
    retval = signature.substring( len - 5, len );

    return retval;
  }
  public String encryptPassword( String password ) throws PasswordEncoderException, XmlParseException {
    return encoder().encode( password, false );
  }

  public String decryptPassword( String encrypted ) throws PasswordEncoderException, XmlParseException {
    return encoder().decode( encrypted );
  }

  /**
   * Encrypt the password, but only if the password doesn't contain any variables.
   *
   * @param password
   *          The password to encrypt
   * @return The encrypted password or the
   */
  public String encryptPasswordIfNotUsingVariables( String password )
    throws PasswordEncoderException, XmlParseException {
    return encoder().encode( password, true );
  }

  /**
   * Decrypts a password if it contains the prefix "Encrypted "
   *
   * @param password
   *          The encrypted password
   * @return The decrypted password or the original value if the password doesn't start with "Encrypted "
   */
  public String decryptPasswordOptionallyEncrypted( String password )
    throws PasswordEncoderException, XmlParseException {
    return encoder().decode( password, true );
  }

  /**
   * Create an encrypted password
   *
   * @param args
   *          the password to encrypt
   */
  public static void main( String[] args ) {
    if ( args.length != 2 ) {
      printOptions();
      System.exit( 9 );
    }

    String option = args[0];
    String password = args[1];

    if ( option.trim().substring( 1 ).equalsIgnoreCase( "kettle" ) ) {
      // Kettle password obfuscation
      //
      try {
        String obfuscated = getInstance().encryptPasswordIfNotUsingVariables( password );
        System.out.println( obfuscated );
        System.exit( 0 );
      } catch ( Exception ex ) {
        System.err.println( "Error encrypting password" );
        ex.printStackTrace();
        System.exit( 2 );
      }

    } else if ( option.trim().substring( 1 ).equalsIgnoreCase( "carte" ) ) {
      // Jetty password obfuscation
      //
      String obfuscated = Password.obfuscate( password );
      System.out.println( obfuscated );
      System.exit( 0 );

    } else {
      // Unknown option, print usage
      //
      System.err.println( "Unknown option '" + option + "'\n" );
      printOptions();
      System.exit( 1 );
    }

  }

  private static void printOptions() {
    System.err.println( "encr usage:\n" );
    System.err.println( "  encr <-kettle|-carte> <password>" );
    System.err.println( "  Options:" );
    System.err.println( "    -kettle: generate an obfuscated password to include in Kettle XML files" );
    System.err.println( "    -carte : generate an obfuscated password to include in the carte password file 'pwd/kettle.pwd'" );
    System.err.println( "\nThis command line tool obfuscates a plain text password for use in XML and password files." );
    System.err.println( "Make sure to also copy the '" + PASSWORD_ENCRYPTED_PREFIX + "' prefix to indicate the obfuscated nature of the password." );
    System.err.println( "Kettle will then be able to make the distinction between regular plain text passwords and obfuscated ones." );
    System.err.println();
  }
}
