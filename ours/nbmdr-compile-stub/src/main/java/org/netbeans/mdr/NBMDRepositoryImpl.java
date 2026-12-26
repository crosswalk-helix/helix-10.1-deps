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

package org.netbeans.mdr;

import javax.jmi.reflect.RefBaseObject;
import javax.jmi.reflect.RefObject;
import javax.jmi.reflect.RefPackage;

import org.netbeans.api.mdr.CreationFailedException;
import org.netbeans.api.mdr.MDRepository;
import org.netbeans.api.mdr.events.MDRChangeListener;

/**
 * Compile-only stub, used to build pentaho-metadata. It is not usable at run time: every method throws
 * {@link UnsupportedOperationException}.
 */
public class NBMDRepositoryImpl implements MDRepository {

  static final String MESSAGE = "NBMDRepositoryImpl is a compile-only stub for building pentaho-metadata "
      + "and is not usable at run time";

  public NBMDRepositoryImpl() {
  }

  private static UnsupportedOperationException unsupported() {
    return new UnsupportedOperationException( MESSAGE );
  }

  @Override
  public RefPackage createExtent( String name ) throws CreationFailedException {
    throw unsupported();
  }

  @Override
  public RefPackage createExtent( String name, RefObject metaPackage ) throws CreationFailedException {
    throw unsupported();
  }

  @Override
  public RefPackage createExtent( String name, RefObject metaPackage, RefPackage[] existingInstances )
    throws CreationFailedException {
    throw unsupported();
  }

  @Override
  public RefPackage getExtent( String name ) {
    throw unsupported();
  }

  @Override
  public String[] getExtentNames() {
    throw unsupported();
  }

  @Override
  public RefBaseObject getByMofId( String mofId ) {
    throw unsupported();
  }

  @Override
  public void beginTrans( boolean writable ) {
    throw unsupported();
  }

  @Override
  public void endTrans() {
    throw unsupported();
  }

  @Override
  public void endTrans( boolean rollback ) {
    throw unsupported();
  }

  @Override
  public void shutdown() {
    throw unsupported();
  }

  @Override
  public void addListener( MDRChangeListener listener ) {
    throw unsupported();
  }

  @Override
  public void addListener( MDRChangeListener listener, int mask ) {
    throw unsupported();
  }

  @Override
  public void removeListener( MDRChangeListener listener ) {
    throw unsupported();
  }

  @Override
  public void removeListener( MDRChangeListener listener, int mask ) {
    throw unsupported();
  }
}
