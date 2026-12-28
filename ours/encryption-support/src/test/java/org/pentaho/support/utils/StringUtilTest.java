/* SPDX-FileCopyrightText: 2026 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0 */

package org.pentaho.support.utils;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class StringUtilTest {

  private static List<String> scan( String s ) {
    List<String> list = new ArrayList<>();
    StringUtil.getUsedVariables( s, list, true );
    return list;
  }

  @Test
  public void nullInput() {
    assertEquals( Collections.emptyList(), scan( null ) );
  }

  @Test
  public void unixVariable() {
    assertEquals( Arrays.asList( "VAR" ), scan( " ${VAR} String" ) );
  }

  @Test
  public void windowsVariable() {
    assertEquals( Arrays.asList( "VAR" ), scan( " %%VAR%% String" ) );
  }

  @Test
  public void unclosedWindowsMarker() {
    assertEquals( Collections.emptyList(), scan( " %% VAR String" ) );
  }

  @Test
  public void markersWithoutClose() {
    assertEquals( Collections.emptyList(), scan( "${%%$$$$" ) );
  }

  @Test
  public void emptyName() {
    assertEquals( Collections.emptyList(), scan( "${}" ) );
  }

  @Test
  public void closeSearchStartsOnePastOpen() {
    assertEquals( Arrays.asList( "}" ), scan( "${}}" ) );
  }

  @Test
  public void twoVariables() {
    assertEquals( Arrays.asList( "A", "B" ), scan( "${A} ${B}" ) );
  }

  @Test
  public void adjacentVariableIsNotSeen() {
    assertEquals( Arrays.asList( "A" ), scan( "${A}${B}" ) );
  }

  @Test
  public void duplicatesAreNotRepeated() {
    assertEquals( Arrays.asList( "A" ), scan( "${A} ${A}" ) );
  }

  @Test
  public void mixedMarkers() {
    assertEquals( Arrays.asList( "A", "B" ), scan( "${A} %%B%%" ) );
  }

  @Test
  public void plainText() {
    assertEquals( Collections.emptyList(), scan( "password" ) );
  }

  @Test
  public void systemVariablesExcludedOnRequest() {
    assertEquals( "must be set for the test", true, System.getProperty( "user.home" ) != null );
    List<String> list = new ArrayList<>();
    StringUtil.getUsedVariables( "${user.home} ${X}", list, false );
    assertEquals( Arrays.asList( "X" ), list );
  }

  @Test
  public void systemVariablesIncludedOnRequest() {
    List<String> list = new ArrayList<>();
    StringUtil.getUsedVariables( "${user.home} ${X}", list, true );
    assertEquals( Arrays.asList( "user.home", "X" ), list );
  }

  @Test
  public void existingEntriesAreKeptAndNotDuplicated() {
    List<String> list = new ArrayList<>( Arrays.asList( "Z", "A" ) );
    StringUtil.getUsedVariables( "${A} ${B}", list, true );
    assertEquals( Arrays.asList( "Z", "A", "B" ), list );
  }
}
