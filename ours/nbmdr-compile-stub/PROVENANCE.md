# nbmdr-compile-stub: provenance

Our own Apache-2.0 module, published as `com.crosswalkdata.helix.stub:nbmdr-compile-stub:1.0.0` and never under
`org.netbeans` coordinates. It lets this registry compile pentaho-metadata 10.1, whose class
`org.pentaho.pms.core.CWM` names two classes of the NetBeans MDR implementation (nbmdr). The build of nbmdr that
pentaho-metadata names is a modified one with no published source, so it is not published here.

- `org.netbeans.mdr.NBMDRepositoryImpl`: a public no-arg constructor; implements the public
  `org.netbeans.api.mdr.MDRepository` interface (from mdrapi, SPL-1.0, published here); every method throws
  `UnsupportedOperationException`.
- `org.netbeans.mdr.persistence.btreeimpl.btreestorage.BtreeFactory`: an empty class; CWM uses only its class name.

Written in clean-room lane EXT-12 from a spec based only on CWM.java's public calls and the public mdrapi interface
signatures. No nbmdr class was read or decompiled.

Not for run time: platform CI excludes `org.netbeans:*`. The war question for the MDR libraries is tracked separately.
