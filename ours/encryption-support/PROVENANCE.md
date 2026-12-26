# pentaho-encryption-support: provenance

Our own Apache-2.0 module, published as `org.pentaho:pentaho-encryption-support:10.1.0.0-SNAPSHOT`, the coordinates the
10.1 poms of pentaho-kettle (core), pentaho-simple-jndi 1.0.13 and pentaho-platform ask for. It replaces a library
without a published licence or source. That library's classes were not read or decompiled; only its class list was
used to know which class names callers can expect.

## Ported from public Apache-2.0 source
Source: https://github.com/pentaho/pentaho-kettle, tag `9.0.0.0-R`, directory
`core/src/main/java/org/pentaho/di/core/encryption/` (each file carries the Apache License 2.0 header, kept as is).

| Our file | From (9.0.0.0-R) | Changes |
|---|---|---|
| `org/pentaho/di/core/encryption/TwoWayPasswordEncoderInterface.java` | `TwoWayPasswordEncoderInterface.java` | `init()` throws `PasswordEncoderException` instead of Kettle's `KettleException` (the signature Kettle 10.1 implements). |
| `org/pentaho/support/encryption/KettleTwoWayPasswordEncoder.java` | `KettleTwoWayPasswordEncoder.java` | Package. Kettle helpers replaced by plain Java: the seed system property is read with `System.getProperty` (empty counts as unset, as before); `Utils.isEmpty` inlined; Guava `@VisibleForTesting` dropped; `StringUtil` is ours. |
| `org/pentaho/support/encryption/TwoWayPasswordEncoderPlugin.java` | `TwoWayPasswordEncoderPlugin.java` | Package only. |
| `org/pentaho/support/encryption/Encr.java` | `Encr.java` | Package. The encoder comes from `PasswordEncoderLoader` instead of Kettle's plugin registry; the operations are instance methods on `getInstance()` and declare `PasswordEncoderException` and `XmlParseException` (the API Kettle 10.1, simple-jndi 1.0.13 and the platform call). The four property and file-name constants keep the values of Kettle 9.0's `Const`. `main` and its usage text are unchanged, except that it no longer starts a Kettle environment. |
| `src/test/.../KettleTwoWayPasswordEncoderTest.java` | `core/src/test/java/org/pentaho/di/core/encryption/KettleTwoWayPasswordEncoderTest.java` | Package; Kettle exception types removed from `throws`. The known vectors are unchanged. |

`TwoWayPasswordEncoderPluginType.java` (9.0) was read for the plugin XML format only (file name, the alternative file
property, the `password-encoder-plugins` / `password-encoder-plugin` tags). It is a Kettle plugin type and is not part
of this module; Kettle 10.1 keeps its own.

## Written from a behaviour spec (clean-room lane EXT-11)
`PasswordEncoderException`, `org.pentaho.support.utils.XmlParseException`, `org.pentaho.support.utils.StringUtil`
(`getUsedVariables`) and `PasswordEncoderLoader`. The spec was written only from the public callers at the pinned
10.1 commits and from the public 9.0 behaviour listed above.

## Not provided
- An AES encoder: no caller at the 10.1 pins references one, and the 10.1 war's plugin file has it commented out.
  Choosing an unknown plugin ID fails with `PasswordEncoderException`.
- `org.pentaho.support.utils.XMLHandler`: no public caller uses it.
