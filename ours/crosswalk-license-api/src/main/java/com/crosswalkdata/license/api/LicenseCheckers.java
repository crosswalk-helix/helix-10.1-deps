/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

/**
 * Finds the installed checker. Exactly one checker is used; none, more than one, or any error while loading gives
 * {@link NoLicenseChecker}. Nothing here throws.
 */
public final class LicenseCheckers {
  /** The only package a checker shares with the platform; everything else it sees is the JDK and its own jars. */
  public static final String SHARED_PACKAGE = "com.crosswalkdata.license.api.";

  /** The checker found, and one sentence for the log saying what was found. */
  public record Lookup( LicenseChecker checker, String note ) {
    public boolean found() {
      return !( checker instanceof NoLicenseChecker );
    }
  }

  private LicenseCheckers() { }

  /** Looks for a checker with {@code loader}. */
  public static LicenseChecker find( ClassLoader loader ) {
    return lookup( loader ).checker();
  }

  /** Looks for a checker with {@code loader} and says what was found. */
  public static Lookup lookup( ClassLoader loader ) {
    List<LicenseChecker> found = new ArrayList<>();
    try {
      for ( LicenseChecker c : ServiceLoader.load( LicenseChecker.class, loader ) ) {
        found.add( c );
      }
    } catch ( ServiceConfigurationError | RuntimeException | LinkageError e ) {
      return new Lookup( new NoLicenseChecker(), "The licence checker could not be loaded (" + e.getClass().getSimpleName()
        + "); licensed add-ons are off." );
    }
    if ( found.isEmpty() ) {
      return new Lookup( new NoLicenseChecker(), "No licence checker is installed; licensed add-ons are off." );
    }
    if ( found.size() > 1 ) {
      return new Lookup( new NoLicenseChecker(), found.size()
        + " licence checkers are installed; none is used and licensed add-ons are off. Keep one." );
    }
    LicenseChecker c = found.get( 0 );
    return new Lookup( c, "Licence checker: " + safeName( c ) + "." );
  }

  /**
   * Looks for a checker in the {@code *.jar} files of {@code folder}, loaded by a class loader that sees only those
   * jars, {@link #SHARED_PACKAGE} (from this API's own class loader) and the JDK. A missing or empty folder gives
   * {@link NoLicenseChecker}.
   */
  public static Lookup fromFolder( Path folder ) {
    List<URL> jars = new ArrayList<>();
    try {
      if ( folder == null || !Files.isDirectory( folder ) ) {
        return lookup( fencedLoader( new URL[ 0 ] ) );
      }
      try ( DirectoryStream<Path> s = Files.newDirectoryStream( folder, "*.jar" ) ) {
        for ( Path p : s ) {
          jars.add( p.toUri().toURL() );
        }
      }
    } catch ( IOException | RuntimeException e ) {
      return new Lookup( new NoLicenseChecker(), "The licence checker folder could not be read ("
        + e.getClass().getSimpleName() + "); licensed add-ons are off." );
    }
    jars.sort( ( a, b ) -> a.toString().compareTo( b.toString() ) );
    return lookup( fencedLoader( jars.toArray( new URL[ 0 ] ) ) );
  }

  /** A class loader over {@code jars} whose parent gives only {@link #SHARED_PACKAGE} and the JDK. */
  public static ClassLoader fencedLoader( URL[] jars ) {
    return new URLClassLoader( "helix-license-checker", jars, new Fence( LicenseChecker.class.getClassLoader() ) );
  }

  private static String safeName( LicenseChecker c ) {
    try {
      return String.valueOf( c.name() );
    } catch ( RuntimeException | LinkageError e ) {
      return c.getClass().getName();
    }
  }

  /** Parent of the checker's loader: the JDK, plus this API's package from the API's own loader. */
  private static final class Fence extends ClassLoader {
    private final ClassLoader api;

    Fence( ClassLoader api ) {
      super( "helix-license-fence", ClassLoader.getPlatformClassLoader() );
      this.api = api;
    }

    @Override protected Class<?> loadClass( String name, boolean resolve ) throws ClassNotFoundException {
      if ( name.startsWith( SHARED_PACKAGE ) && name.indexOf( '.', SHARED_PACKAGE.length() ) < 0 ) {
        return api.loadClass( name );
      }
      return super.loadClass( name, resolve );
    }
  }
}
