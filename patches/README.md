# Our patches to upstream sources

Each `<name>.patch` is applied to the pinned upstream commit before that source is built (`git apply`). The manifest records it with its sha256 and the reason below. A patch changes the build only, never the code that is shipped.

## maven-parent-poms
Removes the two executions of `org.pentaho.maven.plugins:license-helper-maven-plugin` (`bundle-license`, `check-license`) from the root parent pom's `<plugins>`. The plugin has no public source, so it can't be built here. Effect: jars built from these parents don't get that plugin's bundled licence files. For CI only. Licence notices in shipped jars and the war get their own answer before release.

## maven-parent-poms-9.5
The same patch as for `maven-parent-poms`, for the 9.5.0.0-240 tag: it removes the two license-helper-maven-plugin executions. These parents are published only because simple-jndi 1.0.13's pom names them; nothing here is built with them.

## jsendnsca
Changes the test-scope dependency `org.hamcrest:hamcrest-all` from 1.2, which is not on Maven Central, to 1.3. It affects only test compilation (the registry builds with `-DskipTests`, but Maven still resolves test-scope dependencies). The jar is built from unchanged sources.
