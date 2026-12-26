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

## pentaho-osgi-bundles
Keeps only `pentaho-service-coordinator` and `pentaho-capability-manager` in the root pom's module lists: profile `lowdeps` keeps those two, and profile `highdeps` keeps none. Both profiles are active by default. Maven reads every module of the reactor even with `-pl`. Several of the other modules use packaging `feature`, which needs a vendor build extension (`karaf-maven-plugin` 4.2.15 from a non-public group) that is not available here. The two modules built are unchanged. They are plain OSGi bundles, and the helix-10.1 platform no longer runs OSGi.

## pdi-dataservice-plugin
Leaves `assemblies` out of the root pom's module list. The assemblies use packaging `feature`, which needs a vendor build extension that is not public. They package the plugin for Karaf, which the helix-10.1 platform no longer runs. The two modules built here (`pdi-dataservice-client-api`, `pdi-dataservice-client`) are unchanged.
