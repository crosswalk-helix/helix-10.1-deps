/* SPDX-FileCopyrightText: 2026 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0 */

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
