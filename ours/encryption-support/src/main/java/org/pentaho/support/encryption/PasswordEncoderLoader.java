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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.pentaho.di.core.encryption.TwoWayPasswordEncoderInterface;
import org.pentaho.support.utils.XmlParseException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

/**
 * Creates the two-way password encoder named by a plugin ID, using the plugin file
 * {@link Encr#XML_FILE_KETTLE_PASSWORD_ENCODER_PLUGINS} when there is one.
 */
public final class PasswordEncoderLoader {

  public static final String DEFAULT_PLUGIN_ID = "Kettle";

  private static final String ROOT_ELEMENT = "password-encoder-plugins";
  private static final String PLUGIN_ELEMENT = "password-encoder-plugin";
  private static final String CLASSNAME_ELEMENT = "classname";
  private static final String ID_ATTRIBUTE = "id";

  private PasswordEncoderLoader() {
  }

  public static TwoWayPasswordEncoderInterface load() throws PasswordEncoderException, XmlParseException {
    String id = System.getProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGIN );
    if ( id == null || id.isEmpty() ) {
      id = DEFAULT_PLUGIN_ID;
    }
    return load( id );
  }

  public static TwoWayPasswordEncoderInterface load( String pluginId )
    throws PasswordEncoderException, XmlParseException {
    if ( pluginId == null || pluginId.trim().isEmpty() ) {
      throw new PasswordEncoderException( "No encoder plugin ID was given" );
    }

    ClassLoader ownLoader = PasswordEncoderLoader.class.getClassLoader();
    ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();

    ClassLoader finder = null;
    File file = null;
    URL resource = null;

    String path = System.getProperty( Encr.KETTLE_PASSWORD_ENCODER_PLUGINS_FILE );
    if ( path != null && !path.isEmpty() ) {
      file = new File( path );
      if ( !file.isFile() || !file.canRead() ) {
        throw new PasswordEncoderException( "Password encoder plugins file not found or not readable: " + path );
      }
      finder = contextLoader != null ? contextLoader : ownLoader;
    } else {
      String name = Encr.XML_FILE_KETTLE_PASSWORD_ENCODER_PLUGINS;
      if ( contextLoader != null ) {
        resource = contextLoader.getResource( name );
        if ( resource != null ) {
          finder = contextLoader;
        }
      }
      if ( resource == null && ownLoader != null ) {
        resource = ownLoader.getResource( name );
        if ( resource != null ) {
          finder = ownLoader;
        }
      }
    }

    String className = null;
    if ( file != null || resource != null ) {
      Document doc = parse( file, resource );
      className = findClassName( doc, pluginId );
    }

    TwoWayPasswordEncoderInterface encoder;
    if ( className == null ) {
      if ( !DEFAULT_PLUGIN_ID.equals( pluginId ) ) {
        throw new PasswordEncoderException( "No encoder plugin found with ID " + pluginId );
      }
      encoder = new KettleTwoWayPasswordEncoder();
    } else {
      encoder = create( className, finder );
    }
    encoder.init();
    return encoder;
  }

  private static Document parse( File file, URL resource ) throws XmlParseException {
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature( XMLConstants.FEATURE_SECURE_PROCESSING, true );
      factory.setFeature( "http://apache.org/xml/features/disallow-doctype-decl", true );
      factory.setFeature( "http://xml.org/sax/features/external-general-entities", false );
      factory.setFeature( "http://xml.org/sax/features/external-parameter-entities", false );
      factory.setFeature( "http://apache.org/xml/features/nonvalidating/load-external-dtd", false );
      factory.setXIncludeAware( false );
      factory.setExpandEntityReferences( false );
      DocumentBuilder builder = factory.newDocumentBuilder();
      // Report errors only through the exception, never on standard error.
      builder.setErrorHandler( new org.xml.sax.ErrorHandler() {
        @Override public void warning( SAXParseException e ) {
          // ignored
        }

        @Override public void error( SAXParseException e ) throws SAXException {
          throw e;
        }

        @Override public void fatalError( SAXParseException e ) throws SAXException {
          throw e;
        }
      } );

      Document doc;
      if ( file != null ) {
        doc = builder.parse( file );
      } else {
        try ( InputStream in = resource.openStream() ) {
          doc = builder.parse( in, resource.toExternalForm() );
        }
      }
      Element root = doc.getDocumentElement();
      if ( root == null || !ROOT_ELEMENT.equals( root.getNodeName() ) ) {
        throw new XmlParseException( "The root element of the password encoder plugins file must be "
          + ROOT_ELEMENT );
      }
      return doc;
    } catch ( ParserConfigurationException | SAXException | IOException | RuntimeException e ) {
      throw new XmlParseException( "Unable to parse the password encoder plugins file", e );
    }
  }

  private static String findClassName( Document doc, String pluginId ) {
    for ( Node n = doc.getDocumentElement().getFirstChild(); n != null; n = n.getNextSibling() ) {
      if ( n.getNodeType() != Node.ELEMENT_NODE || !PLUGIN_ELEMENT.equals( n.getNodeName() ) ) {
        continue;
      }
      Element entry = (Element) n;
      List<String> ids = new ArrayList<>();
      for ( String part : entry.getAttribute( ID_ATTRIBUTE ).split( "," ) ) {
        String trimmed = part.trim();
        if ( !trimmed.isEmpty() ) {
          ids.add( trimmed );
        }
      }
      String className = null;
      for ( Node c = entry.getFirstChild(); c != null; c = c.getNextSibling() ) {
        if ( c.getNodeType() == Node.ELEMENT_NODE && CLASSNAME_ELEMENT.equals( c.getNodeName() ) ) {
          className = c.getTextContent().trim();
          break;
        }
      }
      if ( ids.isEmpty() || className == null || className.isEmpty() ) {
        continue;
      }
      if ( ids.contains( pluginId ) ) {
        return className;
      }
    }
    return null;
  }

  private static TwoWayPasswordEncoderInterface create( String className, ClassLoader loader )
    throws PasswordEncoderException {
    try {
      Class<?> clazz = Class.forName( className, true, loader );
      if ( !TwoWayPasswordEncoderInterface.class.isAssignableFrom( clazz ) ) {
        throw new PasswordEncoderException( "Class " + className + " does not implement "
          + TwoWayPasswordEncoderInterface.class.getName() );
      }
      return (TwoWayPasswordEncoderInterface) clazz.getConstructor().newInstance();
    } catch ( ReflectiveOperationException | LinkageError | RuntimeException e ) {
      throw new PasswordEncoderException( "Unable to create the password encoder class " + className, e );
    }
  }
}
