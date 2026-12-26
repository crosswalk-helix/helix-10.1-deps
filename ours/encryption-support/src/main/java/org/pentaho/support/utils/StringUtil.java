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

package org.pentaho.support.utils;

import java.util.List;

/**
 * Finds variable references such as ${NAME} and %%NAME%% in strings.
 */
public final class StringUtil {

  public static final String UNIX_OPEN = "${";
  public static final String UNIX_CLOSE = "}";
  public static final String WINDOWS_OPEN = "%%";
  public static final String WINDOWS_CLOSE = "%%";

  private StringUtil() {
  }

  /**
   * Appends the variable names found in the string to the list, skipping names already in the list. A name is the text
   * between the open marker and the next close marker, which is searched one character after the end of the open
   * marker. After a match the scan continues one character past the close marker.
   */
  public static void getUsedVariables( String aString, String open, String close, List<String> list,
                                       boolean includeSystemVariables ) {
    if ( aString == null ) {
      return;
    }

    int p = 0;
    while ( p < aString.length() ) {
      if ( aString.startsWith( open, p ) ) {
        int from = p + open.length();
        int to = aString.indexOf( close, from + 1 );
        if ( to >= 0 ) {
          String name = aString.substring( from, to );
          if ( !list.contains( name ) && ( includeSystemVariables || System.getProperty( name ) == null ) ) {
            list.add( name );
          }
          p = to + close.length();
        }
      }
      p++;
    }
  }

  /**
   * Appends the variable names written as ${NAME} or %%NAME%% to the list.
   */
  public static void getUsedVariables( String aString, List<String> list, boolean includeSystemVariables ) {
    getUsedVariables( aString, UNIX_OPEN, UNIX_CLOSE, list, includeSystemVariables );
    getUsedVariables( aString, WINDOWS_OPEN, WINDOWS_CLOSE, list, includeSystemVariables );
  }
}
