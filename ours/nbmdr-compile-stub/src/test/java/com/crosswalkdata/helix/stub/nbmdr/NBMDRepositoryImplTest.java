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

package com.crosswalkdata.helix.stub.nbmdr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;

import org.junit.Test;
import org.netbeans.api.mdr.MDRepository;
import org.netbeans.mdr.NBMDRepositoryImpl;
import org.netbeans.mdr.persistence.btreeimpl.btreestorage.BtreeFactory;

public class NBMDRepositoryImplTest {

  private interface Call {
    void run( MDRepository repository ) throws Exception;
  }

  private static String message;

  private static void expectUnsupported( String name, Call call ) {
    try {
      call.run( new NBMDRepositoryImpl() );
      fail( name + " did not throw" );
    } catch ( UnsupportedOperationException e ) {
      assertNotNull( name, e.getMessage() );
      assertTrue( name, e.getMessage().contains( "compile-only stub" ) );
      if ( message == null ) {
        message = e.getMessage();
      }
      assertEquals( name, message, e.getMessage() );
    } catch ( Exception e ) {
      fail( name + " threw " + e );
    }
  }

  @Test
  public void constructsAndIsRepository() {
    Object repository = new NBMDRepositoryImpl();
    assertTrue( repository instanceof MDRepository );
  }

  @Test
  public void createExtentThrows() {
    expectUnsupported( "createExtent(1)", r -> r.createExtent( "x" ) );
    expectUnsupported( "createExtent(2)", r -> r.createExtent( "x", null ) );
    expectUnsupported( "createExtent(3)", r -> r.createExtent( "x", null, null ) );
  }

  @Test
  public void extentAndLookupThrow() {
    expectUnsupported( "getExtent", r -> r.getExtent( "x" ) );
    expectUnsupported( "getExtentNames", r -> r.getExtentNames() );
    expectUnsupported( "getByMofId", r -> r.getByMofId( "x" ) );
  }

  @Test
  public void transactionMethodsThrow() {
    expectUnsupported( "beginTrans", r -> r.beginTrans( true ) );
    expectUnsupported( "endTrans()", r -> r.endTrans() );
    expectUnsupported( "endTrans(boolean)", r -> r.endTrans( false ) );
    expectUnsupported( "shutdown", r -> r.shutdown() );
  }

  @Test
  public void listenerMethodsThrow() {
    expectUnsupported( "addListener(1)", r -> r.addListener( null ) );
    expectUnsupported( "addListener(2)", r -> r.addListener( null, 1 ) );
    expectUnsupported( "removeListener(1)", r -> r.removeListener( null ) );
    expectUnsupported( "removeListener(2)", r -> r.removeListener( null, 1 ) );
  }

  @Test
  public void btreeFactoryName() {
    assertEquals( "org.netbeans.mdr.persistence.btreeimpl.btreestorage.BtreeFactory",
        BtreeFactory.class.getName() );
  }

  @Test
  public void btreeFactoryHasOnlyPrivateConstructor() {
    Constructor<?>[] constructors = BtreeFactory.class.getDeclaredConstructors();
    assertEquals( 1, constructors.length );
    assertTrue( Modifier.isPrivate( constructors[ 0 ].getModifiers() ) );
  }
}
