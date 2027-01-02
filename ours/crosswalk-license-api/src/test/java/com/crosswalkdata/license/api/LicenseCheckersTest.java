/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class LicenseCheckersTest {
  private static final String SERVICE = "META-INF/services/" + LicenseChecker.class.getName();
  private static final String FAKE = "com.crosswalkdata.license.fake.FakeChecker";
  private static final String LINKS_HOST = "com.crosswalkdata.license.fake.LinksHostChecker";

  @Rule public TemporaryFolder tmp = new TemporaryFolder();

  @Test public void noCheckerGivesTheFallback() {
    LicenseCheckers.Lookup l = LicenseCheckers.lookup( new URLClassLoader( new URL[ 0 ], null ) );
    assertTrue( l.checker() instanceof NoLicenseChecker );
    assertFalse( l.found() );
    assertTrue( l.note(), l.note().startsWith( "No licence checker is installed" ) );
  }

  @Test public void theFallbackTurnsLicensedAddOnsOffAndNothingElse() throws Exception {
    LicenseChecker c = new NoLicenseChecker();
    c.configure( tmp.getRoot().toPath(), "Helix" );
    assertEquals( LicenseState.NOT_LICENSED, c.status().state() );
    assertEquals( CheckResult.NO_CHECKER, c.status().result() );
    assertEquals( NoLicenseChecker.REASON, c.status().reason() );
    assertFalse( c.status().details().isPresent() );
    assertEquals( c.status(), c.reload() );
    EntitlementAnswer a = c.entitlement( "helix.demo" );
    assertFalse( a.usable() );
    assertEquals( NoLicenseChecker.CODE, a.code() );
    assertFalse( c.pendingRequest().isPresent() );
    assertFalse( c.describe( "code" ).isPresent() );
    c.cancel();
    try {
      c.request( "key" );
      fail();
    } catch ( LicenseCheckException e ) {
      assertEquals( NoLicenseChecker.REASON, e.getMessage() );
    }
    try {
      c.activate( "code" );
      fail();
    } catch ( LicenseCheckException e ) {
      assertEquals( NoLicenseChecker.REASON, e.getMessage() );
    }
  }

  @Test public void missingOrEmptyFolderGivesTheFallback() throws Exception {
    assertFalse( LicenseCheckers.fromFolder( tmp.getRoot().toPath().resolve( "absent" ) ).found() );
    assertFalse( LicenseCheckers.fromFolder( null ).found() );
    assertFalse( LicenseCheckers.fromFolder( tmp.newFolder( "empty" ).toPath() ).found() );
  }

  @Test public void oneCheckerJarIsUsedBehindTheFence() throws Exception {
    Path dir = tmp.newFolder( "checker" ).toPath();
    jar( dir.resolve( "checker.jar" ), FAKE, "com/crosswalkdata/license/fake/FakeChecker.class" );
    Files.writeString( dir.resolve( "notes.txt" ), "not a jar" );
    LicenseCheckers.Lookup l = LicenseCheckers.fromFolder( dir );
    assertTrue( l.note(), l.found() );
    LicenseChecker c = l.checker();
    assertEquals( FAKE, c.getClass().getName() );
    assertNotSame( "loaded from the jar, not the test class path", getClass().getClassLoader(),
      c.getClass().getClassLoader() );
    assertEquals( "the checker sees only the API and the JDK", "fake host=false junit=false", c.name() );
    assertEquals( "Licence checker: fake host=false junit=false.", l.note() );
    assertTrue( c.entitlement( "helix.demo" ).usable() );
    assertFalse( c.entitlement( "helix.other" ).usable() );
    assertEquals( 3, c.describe( "x" ).get().revision() );
  }

  @Test public void twoCheckersAreAmbiguousAndGiveTheFallback() throws Exception {
    Path dir = tmp.newFolder( "two" ).toPath();
    jar( dir.resolve( "a.jar" ), FAKE, "com/crosswalkdata/license/fake/FakeChecker.class" );
    jar( dir.resolve( "b.jar" ), "com.crosswalkdata.license.fake.OtherChecker",
      "com/crosswalkdata/license/fake/FakeChecker.class", "com/crosswalkdata/license/fake/OtherChecker.class" );
    LicenseCheckers.Lookup l = LicenseCheckers.fromFolder( dir );
    assertFalse( l.found() );
    assertTrue( l.note(), l.note().startsWith( "2 licence checkers are installed" ) );
  }

  @Test public void aCheckerThatNeedsHostClassesGivesTheFallback() throws Exception {
    Path dir = tmp.newFolder( "links" ).toPath();
    jar( dir.resolve( "links.jar" ), LINKS_HOST, "com/crosswalkdata/license/fake/FakeChecker.class",
      "com/crosswalkdata/license/fake/LinksHostChecker.class" );
    LicenseCheckers.Lookup l = LicenseCheckers.fromFolder( dir );
    assertFalse( l.found() );
    assertTrue( l.note(), l.note().startsWith( "The licence checker could not be loaded" ) );
  }

  @Test public void aServiceEntryNamingAMissingClassGivesTheFallback() throws Exception {
    Path dir = tmp.newFolder( "broken" ).toPath();
    jar( dir.resolve( "broken.jar" ), "com.crosswalkdata.license.fake.Missing" );
    assertFalse( LicenseCheckers.fromFolder( dir ).found() );
  }

  @Test public void aCorruptJarGivesTheFallback() throws Exception {
    Path dir = tmp.newFolder( "corrupt" ).toPath();
    Files.writeString( dir.resolve( "bad.jar" ), "not a zip" );
    assertFalse( LicenseCheckers.fromFolder( dir ).found() );
  }

  @Test public void theFenceSharesOnlyTheApiPackage() throws Exception {
    ClassLoader fenced = LicenseCheckers.fencedLoader( new URL[ 0 ] );
    assertEquals( LicenseChecker.class, fenced.loadClass( LicenseChecker.class.getName() ) );
    assertEquals( String.class, fenced.loadClass( "java.lang.String" ) );
    for ( String hidden : new String[] { "org.junit.Assert", "com.crosswalkdata.license.host.HostOnly", FAKE } ) {
      try {
        fenced.loadClass( hidden );
        fail( hidden );
      } catch ( ClassNotFoundException expected ) {
        // not visible
      }
    }
  }

  @Test public void grantsAndDetails() {
    Grant g = new Grant( "helix.demo", 100, 200, null, null );
    assertFalse( g.isActive( 99 ) );
    assertTrue( g.isActive( 100 ) );
    assertFalse( g.isActive( 200 ) );
    assertTrue( new Grant( "x", 0, 0, 2, "cores" ).isActive( Long.MAX_VALUE ) );
    LicenseDetails d = new LicenseDetails( "L-1", "Acme", "org-1", "standard", false, 1, 0, 0, "k1", 3L, null, "1", null );
    assertTrue( d.grants().isEmpty() );
    assertTrue( d.isPerpetual() );
    assertTrue( LicenseState.ENDING.isUsable() );
    assertFalse( LicenseState.ENDED.isUsable() );
    assertFalse( LicenseState.NOT_LICENSED.isUsable() );
  }

  /** A jar with a service entry naming {@code provider} and the given compiled test classes. */
  private void jar( Path file, String provider, String... classes ) throws IOException {
    try ( OutputStream out = Files.newOutputStream( file ); JarOutputStream j = new JarOutputStream( out ) ) {
      j.putNextEntry( new JarEntry( SERVICE ) );
      j.write( ( provider + "\n" ).getBytes( StandardCharsets.UTF_8 ) );
      j.closeEntry();
      for ( String c : classes ) {
        j.putNextEntry( new JarEntry( c ) );
        try ( InputStream in = getClass().getClassLoader().getResourceAsStream( c ) ) {
          in.transferTo( j );
        }
        j.closeEntry();
      }
    }
  }
}
