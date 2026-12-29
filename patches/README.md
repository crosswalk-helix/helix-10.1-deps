# Our patches to upstream sources

Each `<name>.patch` is applied to the pinned upstream commit before that source is built (`git apply`). The manifest records it with its sha256 and the reason below. A patch changes the build only, never the code that is shipped.

## maven-parent-poms
Removes the two executions of `org.pentaho.maven.plugins:license-helper-maven-plugin` (`bundle-license`, `check-license`) from the root parent pom's `<plugins>`. The plugin has no public source, so it can't be built here. Effect: jars built from these parents don't get that plugin's bundled licence files. For CI only. Licence notices in shipped jars and the war get their own answer before release.

## maven-parent-poms-9.5
The same patch as for `maven-parent-poms`, for the 9.5.0.0-240 tag: it removes the two license-helper-maven-plugin executions. These parents are published only because simple-jndi 1.0.13's pom names them; nothing here is built with them.

## jsendnsca
Changes the test-scope dependency `org.hamcrest:hamcrest-all` from 1.2, which is not on Maven Central, to 1.3. It affects only test compilation (the registry builds with `-DskipTests`, but Maven still resolves test-scope dependencies). The jar is built from unchanged sources. It also pins `maven-bundle-plugin`, which the pom leaves unversioned, to 2.3.7: the current version needs Java 17, and this 2012 source builds on JDK 8. The bundle plugin only writes the OSGi manifest. It also sets `maven.javadoc.skip`, because the pinned javadoc plugin 2.6.1 fails to package on JDK 8; the registry publishes the jar and sources, not javadoc.

## pentaho-kettle-engine
Removes the `monetdb:monetdb-jdbc` 2.8 dependency from `engine/pom.xml`. That driver's licence (MonetDB Public License 1.1) is not on our allow-list, so it is never published here. In 10.1 the MonetDB bulk loader is its own plugin (`plugins/monet-db-bulk-loader`), and kettle-engine keeps only that step's resources. CI only: the war question for the driver is tracked separately.

It also names two dependencies outside the Kettle build at their own release versions. In `engine/pom.xml`, `pentaho:pentaho-platform-api` becomes `10.1.0.0-helix1`; in `plugins/metastore-locator/api/pom.xml`, `pentaho:metastore` becomes `10.1.0.0-helix1`. Upstream names both with `${project.version}`, and Kettle's release version (helix2) is not theirs.

## pentaho-platform-api-10.1
Removes the `pentaho:pentaho-service-coordinator` dependency from `api/pom.xml`. No api source uses it, and it is an OSGi piece that this registry no longer builds, because helix-10.1 needs nothing related to OSGi. The api sources are unchanged.

## pentaho-metadata
- Replaces the dependency on `org.netbeans:nbmdr:200507110943-custom`, a modified NetBeans MDR build without published source, with our compile-only stub `com.crosswalkdata.helix.stub:nbmdr-compile-stub` (`ours/nbmdr-compile-stub`, Apache-2.0). It is in `provided` scope, so the published pom doesn't pass it on.
- Excludes `org.netbeans:*` from `pentaho-cwm`, whose pom names the same modified build.

The pentaho-metadata sources are unchanged. The stub only satisfies the compiler for `org.pentaho.pms.core.CWM`; at run time the real MDR libraries are needed, and platform CI doesn't exercise that path. The war question is tracked separately.

## pentaho-chartbeans
A code patch (approved): it removes the Open Flash Chart engine, because helix-10.1 doesn't ship Open Flash Chart (it needs a Flash player, and no browser has run one since 2021) and pentaho-ofc4j is not published here in any form.
- Deletes `plugin/openflashchart/` (OpenFlashChartPlugin, OpenFlashChartFactoryEngine, outputs/OpenFlashChartOutput).
- In `ChartBeanFactory` and `ChartFactory`, drops the `else if` branch that created that plugin. A request for that engine id now gets no plugin, the same path an unknown engine id takes.
- Drops the four `testOpenFlash*` methods from `src/it/.../PluginIT.java`, and the pentaho-ofc4j dependency and its version property from the pom.

Everything else is unchanged. The platform removes its Open Flash Chart action in its own pull request.

## pentaho-reporting
In `engine/extensions-kettle/pom.xml` and `engine/extensions-pentaho-metadata/pom.xml`, the test-scope `pentaho-kettle:kettle-core:tests` dependency takes `${pdi.version}` instead of `${project.version}`. Kettle is not part of this build, so under a release version `${project.version}` would name a Kettle version that this source doesn't choose. `${pdi.version}` is how the rest of the pom names Kettle. The sources are unchanged.

## pentaho-versionchecker
Replaces the dependency `org.safehaus.jug:jug-lgpl:2.0.0`, which is not on Maven Central, with `org.safehaus.jug:jug:2.0.0` and the classifier `lgpl`, which is (same classes, `org.safehaus.uuid`; the project is dual-licensed Apache-2.0 / LGPL-2.1 and the classifier carries the LGPL build). The sources are unchanged. Published as a `10.1.0.0-SNAPSHOT` build, because the scheduler plugin names it with its own `${project.version}`.
