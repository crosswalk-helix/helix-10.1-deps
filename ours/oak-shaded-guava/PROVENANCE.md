# oak-shaded-guava 2.8.0 with Guava 33.7.2: provenance

Published as `org.pentaho.helix.patched:oak-shaded-guava:2.8.0`. helix-10.1's repository-oak and repository-oak-upgrade use it in place of `org.apache.jackrabbit:oak-shaded-guava` (every Oak dependency there excludes Apache's).

`pom.xml` is Apache Jackrabbit Oak's `oak-shaded-guava/pom.xml` from the tag `jackrabbit-oak-2.8.0` (https://github.com/apache/jackrabbit-oak/blob/jackrabbit-oak-2.8.0/oak-shaded-guava/pom.xml, Apache-2.0). It has these changes, and no others:
- `shaded.guava.version` is `33.7.2-jre` instead of `33.6.0-jre`. Guava 33.7.2 has the fix for a published Guava advisory.
- The parent's `relativePath` is emptied, so `org.apache.jackrabbit:oak-parent:2.8.0` comes from Maven Central. That changes nothing in the jar.
- The project's `groupId` is `org.pentaho.helix.patched`, so these coordinates are ours and don't collide with Apache's.
- A comment says so.

The jar is Oak's relocated Guava (`org.apache.jackrabbit.guava.*`), built by Oak's own shade configuration from Guava 33.7.2-jre and failureaccess, both from Maven Central.

Drop this module, and go back to `org.apache.jackrabbit:oak-shaded-guava`, once an Oak release ships Guava 33.7.2 or newer.
