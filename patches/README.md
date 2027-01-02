# Our patches to upstream sources

Each `<name>.patch` is applied to the pinned upstream commit before that source is built (`git apply`). The manifest records it with its sha256 and the reason below. A patch changes the build only, never the code that is shipped.

## maven-parent-poms
Removes the two executions of `org.pentaho.maven.plugins:license-helper-maven-plugin` (`bundle-license`, `check-license`) from the root parent pom's `<plugins>`. The plugin has no public source, so it can't be built here. Effect: jars built from these parents don't get that plugin's bundled licence files. For CI only. Licence notices in shipped jars and the war get their own answer before release.

Released as `10.1.0.0-helix1`. The release carries the same patch, so the released parent poms do not bundle or check licence files with that plugin. The four poms are `org.pentaho:pentaho-parent-pom`, `pentaho-ce-parent-pom`, `pentaho-ce-jar-parent-pom` and `pentaho-ce-bundle-parent-pom`. Two properties in the root pom still name `10.1.0.0-SNAPSHOT` artifacts (`coding-standards.version`, `pentaho-eula-wrap-config.version`). They are used only by the checkstyle plugin dependencies and by the EULA-wrap plugin entries, and are not published here, as in the SNAPSHOT parent.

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

## pentaho-modeler
Applies to upstream `pentaho/modeler` 10.1 (`cee0fd3`). Build only; the module's Java sources are unchanged.
- Pins `org.eclipse.swt` to 3.132.0 in the root pom's `dependencyManagement`. This is the change in our commit `b7b5b93` on `rmansoor/modeler` `helix-10.1`: jface 3.22.0 declares `org.eclipse.swt [3.111.0,4.0.0)`, which now resolves to SWT releases built for Java 21, and the build and its tests then fail on JDK 17.
- Removes the dependencies that only the GWT module `modeler-gwt` uses: `commons-xul-gwt-impl`, `commons-gwt-widgets` (and its `sources` classifier), `GWT-FX`, `gwtx`, `gwt-incubator`, `gwt-dnd`, `gwt-user`, `gwt-dev`, `gwt-servlet`, `antlr`, and `ascsapjco3wrp`. `pentaho-modeler` (core) imports nothing from them: its sources and tests use no `com.google.gwt`, `org.pentaho.gwt`, `org.antlr` or SAP class. Several of these jars are not on Maven Central and have no source we can build here. Removes the `gwt` module from the reactor and the `gwt-maven-plugin` execution from `core/pom.xml`, which compiled no GWT module.
- Names the versions this registry holds, in place of `10.1.0.0-SNAPSHOT`: Kettle `10.1.0.0-helix2`, metastore, metadata, Mondrian and the reporting libraries `10.1.0.0-helix1`, the SWT/XUL layer `10.1.0.0-helix2` (`pentaho-commons-xul-swt`), our platform modules `10.1.0.0-helix2`. A new property `reporting.version` separates the reporting libraries from `platform.version`; both used `platform.version` before.

## pentaho-commons-xul-swing
Applies to upstream `pentaho/pentaho-commons-xul` 10.1 (`a1590614`). Build only; the Java sources are unchanged.
The workflow builds `-pl :commons-xul-swing -am`, which also builds the parent `commons-xul` and `commons-xul-core`. Both are already published at `10.1.0.0-helix1` by the `pentaho-commons-xul` entry, and a release version can be uploaded only once. The patch sets `maven.deploy.skip` to `true` in the root pom and in `core/pom.xml`, and to `false` in `swing/pom.xml`. Only `org.pentaho:commons-xul-swing:10.1.0.0-helix1` (jar, sources jar, pom) is uploaded. The patch file is named after the entry (`pentaho-commons-xul-swing.patch`); the workflow applies `patches/<entry name>.patch`. The first publish (run 53164605737) used the earlier file name `commons-xul-swing.patch`, so the patch was not applied. That run uploaded swing (jar, sources, pom) and then failed on the parent and core, which were already published at helix1 and were refused, so they stay unchanged. `scripts/check-patch-names.py` now fails a pull request whose patch name matches no entry. Its pom still names the parent `pentaho-ce-jar-parent-pom` at `10.1.0.0-SNAPSHOT`, as the other xul poms do.

## pentaho-commons-xul-swt
Applies to upstream `pentaho/pentaho-commons-xul` 10.1 (`a1590614`). Build only; the Java sources are unchanged.
- Pins `org.eclipse.swt` to 3.132.0 in `swt/pom.xml`'s `dependencyManagement`, the same pin as pentaho-modeler's. jface 3.22.0 declares `org.eclipse.swt [3.111.0,4.0.0)`, which now resolves to 3.136.0, whose classes are Java 21 class files (version 65); the first build (run 52567198721, JDK 11) stopped at compiling the SWT module with "class file has wrong version 65.0, should be 55.0". 3.132.0 is Java 17 (version 61), so this source builds on JDK 17. Nothing was uploaded by that run.

## pentaho-osgi-bundles
Applies to upstream `pentaho/pentaho-osgi-bundles` 10.1 (`2459e67d`). Build only; no source file changes.
- In the root pom, the `lowdeps` profile keeps only the modules `pentaho-i18n-bundle` and `pentaho-capability-manager`, and the `highdeps` profile lists no modules. The modular Kettle build needs only those two bundles. Several other modules use `feature` packaging from `org.hitachivantara.karaf.tooling:karaf-maven-plugin`, which is neither on Maven Central nor built here, so Maven can't even read the full reactor.
- The published artifacts are the parent `pentaho:pentaho-osgi-bundles` and the two bundles, all at `10.1.0.0-helix1`.

## pentaho-metaverse
Applies to upstream `pentaho/pentaho-metaverse` 10.1 (`77c22b424d`). A code patch for the `api` module: the api no longer depends on the platform core library (`pentaho-platform-core`), so nothing we publish compiles against it.
- Replaces the five uses of `org.pentaho.platform` classes with JDK code and a small service registry.
  - `Messages`: the locale comes from `Locale.getDefault()` on each lookup, parameters are formatted with `java.text.MessageFormat`, and error strings keep the `.ERROR_nnnn` prefix rule. A missing key or a bad pattern gives `!key!`, as before. The one observable difference: the platform read the default locale once at class load, while `Locale.getDefault()` follows later `Locale.setDefault` calls.
  - `BaseMetaverseBuilder`, `KettleAnalyzerUtil` and `ExternalResourceCache` get their `IMetaverseObjectFactory` and `IMetaverseConfig` from the new `com.crosswalkdata.metaverse.api.MetaverseServices` (a static, thread-safe registry; SPDX header Apache-2.0). Nothing registered gives `null`, and each caller already handles that: the builder is its own factory, sub-graphs are consolidated, the resource cache expires after 6 hours. The registry returns the same instance each call, where the platform could return a new object per call. Until `core` registers its objects, `api` runs on those defaults.
- Poms: removes both `pentaho-platform-core` dependencies from `api/pom.xml` (the `provided` one and the `tests` one), sets `dependency.pentaho-kettle.kettle-core.version` to `10.1.0.0-helix2` in the root pom (the Kettle version this registry holds), and points the kettle-core `tests` dependency at that property. No dependencies are added: `jetty-util` (for `ConcurrentHashSet`) still comes from kettle-engine and is left as is.
- Build only: removes the `core`, `web`, `sample` and `assemblies` modules from the root `<modules>`. `core` and `web` use `karaf-maven-plugin`, which is not published, so Maven cannot read the full reactor.
- Adds tests: `MetaverseServicesTest`, `BaseMetaverseBuilderTest`, and new cases in `MessagesTest`, `KettleAnalyzerUtilTest` and `ExternalResourceCacheTest`.

MV-03 (commons-lang 2 and commons-configuration removed from the api)
- The six api classes that used commons-lang 2 (`DictionaryHelper`, `MetaverseLogicalIdGenerator`, `JobEntryDatabaseConnectionAnalyzer`, `StepAnalyzer`, `StepDatabaseConnectionAnalyzer`, `BaseResourceInfo`) import commons-lang3. The logical-id escape is `StringEscapeUtils.escapeEcmaScript`, whose output is byte-identical to lang 2's `escapeJavaScript` (all 1 114 112 code points and 27 mixed strings compared); a 30-row vector test pins it. `BaseResourceInfo.equals` and `hashCode` keep the same five fields, order and seed; the hash values are pinned by a test.
- `BaseSynchronizedGraphFactory.getDefaultGraph()` wraps `new TinkerGraph()`, which does not load commons-configuration. The overload `open( Configuration )` is removed: reflecting on the class (which Blueprint does to find a `factory-method`) needed commons-configuration only because of that signature. `open( Map )`, `open( String )` and `open( ResourceBundle )` stay; their Javadoc says they need commons-configuration on the class path, which is not part of the metaverse plugin. `open( Configuration )` was called only by one test; it is a binary-incompatible removal for any outside caller (none known).
- Root pom: `commons-lang3.version` 3.20.0 (the distribution's version; `provided` in `api`), `fasterxml-jackson.version` and `fasterxml-jackson-databind.version` 2.18.11, `commons-beanutils.version` 1.11.0 (the names the parent's `dependencyManagement` uses). The `commons-configuration` dependency and its version property are gone.
- `api/pom.xml`: `blueprints-core` excludes `stax:stax-api` and `commons-beanutils:commons-beanutils-core`. stax-api came only through jettison 1.3.3; JDK 11 has `javax.xml.stream` in module `java.xml`, and GraphML and GraphSON output was run without it. `beanutils-core` 1.8.0 would otherwise arrive through commons-configuration 1.6 (blueprints-core's own dependency, now that the direct 1.9 is gone) next to the pinned beanutils 1.11.0.
- Tests: `MetaverseLogicalIdGeneratorTest` (escape vectors, null value, pre-stringified JSON, no keys), `BaseResourceInfoTest` (equals and hashCode), `BaseSynchronizedGraphFactoryTest` (default graph, new instance per call, no commons-configuration type in the public methods), `CommonsLang3ContractTest`.
- The build workflow runs with `-DskipTests`, so these tests run only when someone builds locally. They still compile in the workflow.

The workflow publishes `pentaho:pentaho-metaverse` (the parent) and `pentaho:pentaho-metaverse-api` at `10.1.0.0-helix2`. helix1 is already published and this change alters the api jar, so the version moves. `metaverse-core` has its own later entry (it skips the parent and the api, which this entry uploads).

## pentaho-metaverse-core
Applies to upstream `pentaho/pentaho-metaverse` 10.1 (`77c22b424d`). The file is the full diff against upstream: it equals the `pentaho-metaverse` patch (the api changes, unchanged) plus the `core` changes below plus the skip-upload lines. A code patch for the platform-core removal; the poms and the `feature.xml` deletion are build only. Only `pentaho:pentaho-metaverse-core:10.1.0.0-helix2` is uploaded, so nothing we publish has a compile dependency on `pentaho-platform-core` or `pentaho-platform-repository`.

MV-03 (commons-lang 2 and commons-configuration removed from the core)
- The 13 core classes that used commons-lang 2 import commons-lang3; `BaseRuntimeExtensionPoint` uses `java.util.Objects.equals` instead of lang 2's `ObjectUtils.equals`. The four integration-test sources under `core/src/it` (`BaseMetaverseValidationIT`, `MetaverseValidationIT`, `ExternalResourceConsumerIT`, `MdiValidationIT`) and `SplitFieldsStepAnalyzerTest` get the same import change. The integration tests still do not compile (see Tests below), so those four were changed by text only.
- Blueprint: the beans `MetaverseGraphImpl` and `MetaverseGraphImplPrototype` use `factory-method="getDefaultGraph"` with no `<argument>`, so no commons-configuration class is loaded. `open( Configuration )` is gone (see the `pentaho-metaverse` section). `SynchronizedGraphFactoryTest.testOpen_Configuration` is deleted; `testGetDefaultGraph` is new. The Spring file of the integration tests keeps calling `open( Map )`.
- `core/pom.xml`: `commons-lang3` (`provided`) replaces `commons-lang`; the `commons-configuration` dependency and the `commons-lang.version` property are gone; `blueprints-core` excludes `stax:stax-api` and `commons-beanutils:commons-beanutils-core`, `pipes` also excludes `stax:stax-api`. commons-configuration 1.6, commons-digester and commons-lang 2 still appear on the test class path through blueprints-core and kettle-core (`testOpen_Map` and `testOpen_File` need configuration); the zip drops configuration and lang 2 (see the plugin section).
- A second surefire execution, `no-legacy-commons`, runs `NoLegacyCommonsClasspathTest` and the step analyzer tests with `commons-lang:commons-lang` and `commons-configuration:commons-configuration` removed from the class path (`classpathDependencyExcludes`); the default execution excludes the guard. Do not use `-Dtest=` for the guard: it overrides the includes and excludes of both executions. The guard test analyses a mocked transformation on the real default graph; it cannot call `KettleEnvironment.init()`, because the helix2 Kettle jars still use commons-lang 2.
- New tests: `NoLegacyCommonsClasspathTest`, `CommonsLang3ContractTest` (the lang3 calls of `BaseMappingAnalyzer`, the HTTP analyzers and others, which have no unit test), `SelectValuesStepAnalyzerTest.testGetChangeRecords_select_modifiedProperty`, `BaseRuntimeExtensionPointTest.testAllowedAsync`.
- The build workflow runs with `-DskipTests`, so the tests and the second execution run only when someone builds locally.

What changes
- `core` stops using `org.pentaho.platform.engine` and `org.pentaho.platform.util`. `Messages` takes the locale from `Locale.getDefault()` on each lookup and formats with `java.text.MessageFormat`, with the same `!key!` and `.ERROR_nnnn` rules as the api. The unused `org.jaxen.expr.Step` import in `StepAnalyzerProvider` is deleted (jaxen only reached the classpath through platform-core).
- `PentahoSystem` was used as a service locator (18 lookups and about 50 `registerObject` calls). The new `com.crosswalkdata.metaverse.core.MetaverseCoreRegistry` replaces it: a static, thread-safe registry that publishes an object under every interface, superclass and its own class, and returns the first registered match (`get`) or all matches in registration order (`getAll`). SPDX header Apache-2.0.
- Registration: the new `MetaverseServicesRegistrar` registers the config, the object factory and the graph. In OSGi the Blueprint bean `metaverseServicesRegistrar` (init and destroy methods) does it with the `lineage.*`-configured config bean. Outside OSGi the Kettle lifecycle listener does it on `onEnvironmentInit()` and undoes it in `onEnvironmentShutdown()`, and only fills in what a Blueprint registration has not already set.
- One observable change: before, nothing in core made `IMetaverseConfig` visible to the api, so the api ran on its null defaults. Now it sees the real configuration.
- The Blueprint config bean and `MetaverseConfig.getInstance()` stay two objects, as before.

Registry and registration order
- The entry builds `-pl :pentaho-metaverse-core -am`, which also builds the parent `pentaho-metaverse` and `pentaho-metaverse-api`. The `pentaho-metaverse` entry publishes both at `10.1.0.0-helix2` and a release version can be uploaded only once, so the patch sets `maven.deploy.skip` to `true` in the root and api poms and `false` in the core pom (the mechanism of `helix-plugins-cli`). The core pom in the registry points at that parent, so `pentaho-metaverse` has to run first.
- The root `<modules>` are `api` and `core`; `web`, `sample` and `assemblies` stay out.

Dropped and pinned dependencies
- Removed from `core/pom.xml`: `pentaho-platform-core`, `pentaho-platform-repository`, `kettle-ui-swt` (in the exec plugin's dependencies) and the commented-out plugin block (`meta-inject-plugin`, `pdi-core-plugins-impl`, `pentaho-streaming-jms-plugin`) with its `pdi.version` line. The unused `pentaho-mongodb-plugin.version` property is gone.
- Pinned to what the registry holds: `pentaho-platform-api` and `metastore` `10.1.0.0-helix1`, `pentaho-mongo-utils` `10.1.0.0-helix1`, Kettle `10.1.0.0-helix2` (also the kettle-core `tests` jar). The platform api helix1 has Java 8 class files, which JDK 11 can read; helix2 and helix3 of the platform modules are Jakarta builds with Java 17 class files.
- The root properties `dependency.pentaho.pentaho-platform-core.version` and `dependency.pentaho.pentaho-platform-repository.version` stay; only `web/pom.xml`, which is out of the reactor, still names them.

Lost: the custom repository path strategy (accepted)
- `RepositoryLocator` used `ClientRepositoryPaths.getRootFolderPath()` from `pentaho-platform-repository` for the root path. It now uses `RepositoryFile.SEPARATOR` (`/`, from the platform api, inlined by javac), which is what the default strategy returns. A strategy set with the system property `pentaho.repository.client.pathsStrategy` is no longer honoured for that path. Dropping this dependency is deliberate: platform-repository counts like platform-core.

feature.xml removal
- `core/src/main/feature/feature.xml` is deleted. The file's existence activates the parent's `feature-generation` profile, which needs `org.hitachivantara.karaf.tooling:karaf-maven-plugin` (an extension that is on neither Central nor this registry), so Maven could not read the pom. The jar is unchanged, because that directory is not a resource directory. No Karaf features artifact is published.

Tests: the existing core tests run unchanged, except `MetaverseBeanUtilTest.testGet`, which now registers with the core registry. New or extended: `MessagesTest`, `MetaverseCoreRegistryTest`, `MetaverseServicesRegistrarTest`, the lifecycle listener test, `MetaverseBeanUtilTest`, and one registry case each for the step analyzer, step consumer and job entry consumer providers. `-DrunITs` no longer compiles: `core/src/it` is untouched and starts the platform through platform-core.

## pentaho-metaverse-plugin
Applies to upstream `pentaho/pentaho-metaverse` 10.1 (`77c22b424d`). The file is the full diff against upstream: it equals `pentaho-metaverse-core.patch` plus the changes below. It publishes the plugin zip `pentaho:metaverse-plugin:zip` and the two poms it needs.

What the zip is: module `assemblies/plugin` (artifactId `metaverse-plugin`, parent `metaverse-assemblies`). The `maven-assembly-plugin` (from Central, bound by the parent pom's `assembly` profile because `src/assembly/assembly.xml` exists) packs `pentaho-metaverse-core` and its runtime libraries under `metaverse-plugin/`, with `version.xml`. Its only dependency is `pentaho-metaverse-core`. `web` and `sample` are not in it. The Karaf profile `feature-generation` stays off: `assemblies` and `assemblies/plugin` have no `src/main/feature` directory.

Changes on top of the core patch (build only; no source file changes)
- Root `<modules>`: `assemblies` is back (`api`, `core`, `assemblies`); `web` and `sample` stay out.
- `maven.deploy.skip`: `true` in the root, `api` and `core` poms (the core flips from `false`, because the core is published by its own entry and a release version uploads once), `false` in `assemblies/pom.xml` and `assemblies/plugin/pom.xml`. Uploaded: `pentaho:metaverse-assemblies:pom`, `pentaho:metaverse-plugin:pom` and `pentaho:metaverse-plugin:zip`, all `10.1.0.0-helix2`. The assemblies pom is the parent of the plugin pom, so it is needed.
- `assemblies/plugin/src/assembly/assembly.xml`: excludes `commons-configuration:commons-configuration` and `commons-lang:commons-lang` from the zip's `lib/`. The CVE lane forbids both in the PDI distribution.

The recorded patch includes the MV-03 code change (the `pentaho-metaverse-core.patch` changes: commons-lang3, `getDefaultGraph()` on `new TinkerGraph()`, no `open( Configuration )`, the pins and the exclusions), so the two assembly exclusions are safe. Because the change alters the api and core jars, api, core and the zip are all published at `10.1.0.0-helix2` (a release version uploads once).

What the zip contains (`metaverse-plugin/`): `pentaho-metaverse-core-10.1.0.0-helix2.jar`, `version.xml`, and 12 third-party jars in `lib/`: `commons-beanutils-1.11.0`, `commons-collections-3.2.2`, `commons-digester-1.8`, `commons-logging-1.2`, `flexjson-2.1`, `gremlin-java-2.6.0`, `hppc-0.6.0`, `jackson-annotations-2.18.11`, `jackson-core-2.18.11`, `jackson-databind-2.18.11`, `jettison-1.3.3`, `pipes-2.6.0`. helix1 had 13 (it also had stax-api, jackson 2.14.2 and beanutils 1.9.4).
- jackson 2.18.11 and beanutils 1.11.0 are the distribution's pins, set in the root pom.
- No stax-api: JDK 11 provides `javax.xml.stream`. No commons-configuration and no commons-lang 2: the assembly excludes stay, since both still reach the dependency set through blueprints-core.
- commons-lang3 is `provided` and comes from the distribution.
- commons-digester 1.8 stays. It was only needed by commons-configuration and is harmless; dropping it (and with it beanutils) would be a one-line assembly change. Licence: the jar carries its own `META-INF/LICENSE.txt`, the Apache License 2.0 text, which is the primary source (sha256 of the jar `05662373044f3dff112567b7bb5dfa1174e91e074c0c727b4412788013f49d56`).
- An end-to-end lineage run with real Kettle and without commons-lang 2 still depends on a Kettle built on commons-lang3 only: the registry's published `pentaho-kettle:kettle-core` and `kettle-engine` at `10.1.0.0-helix2` (built from upstream 10.1 unchanged) have classes that call `org.apache.commons.lang` (19 of 500 and 55 of 1,406 classes; checked by a byte search of the jars). This is about those registry jars only. A Kettle built elsewhere on commons-lang3 does not have the references.
- The build workflow runs with `-DskipTests`; the tests run only when someone builds locally.

## helix-plugins-cli
Applies to `rmansoor/helix-plugin-core` v0.4.0 (`8303f443`). Build only; no source file changes.
The workflow builds `-pl :helix-plugins-cli -am`, which also builds the parent `helix-plugin-core-parent` and `helix-plugin-core`. Both are already published at 0.4.0 by the `helix-plugin-core` entry, and a release version can be uploaded only once. The patch sets `maven.deploy.skip` to `true` in the root pom and back to `false` in `cli/pom.xml`. Only `org.pentaho.helix:helix-plugins-cli:0.4.0` is uploaded: the jar, the `all` runnable jar and the zip.

