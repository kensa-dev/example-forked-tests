# example-forked-tests

A small [Kensa](https://kensa.dev) project for a cinema box office, set up to run its tests in several JVMs under Gradle and Maven and still produce one Kensa report.

## What it shows

- About 20 Kensa test classes in Kotlin (Given/When/Then, captured interactions between Customer, Box Office, Payments and Notifications, sequence diagrams, one suite-wide `@KensaTab`).
- The Gradle and Maven plugins configured for forked test JVMs: Gradle `maxParallelForks` and `forkEvery`, Surefire `forkCount` and `reuseForks=false`, each with and without JUnit parallel execution.
- A check that each Kensa report covers every class in the JUnit results of the same run.

Forked runs need `kensa-core` 1.0.4 and plugin 1.0.3 or later. See [Tests that run in several JVMs](https://kensa.dev/docs/build-plugins/gradle-plugin#tests-that-run-in-several-jvms) for Gradle and [for Maven](https://kensa.dev/docs/build-plugins/maven-plugin#tests-that-run-in-several-jvms).

## Gradle

```
./gradlew test verifyTestBundle
```

Reports are written to `build/kensa/<task>/kensa-output`. Open `index.html` there.

With the plugin applied there is nothing else to configure: each test JVM writes its own part of the output and the plugin merges the parts into one report when the task ends. `build.gradle.kts` only sets the fork options.

### The four test tasks

All four run the same classes and each writes to its own folder (via the `kensa.output.root` system property).

| Task | JVMs |
|---|---|
| `test` | `maxParallelForks = 4` |
| `singleJvmTest` | one JVM, for comparison |
| `forkEveryTest` | `forkEvery = 1`, a new JVM per class, one at a time |
| `forkedParallelTest` | `maxParallelForks = 4` plus JUnit parallel execution of classes |

### The verify tasks

`verifyTestBundle`, `verifySingleJvmTestBundle`, `verifyForkEveryTestBundle` and `verifyForkedParallelTestBundle` are not part of `check`. Each one fails, listing what it could not find, unless:

- every class in `build/test-results/<task>/TEST-*.xml` has `results/<class>.json` in the bundle;
- every one of those classes is in the bundle's `indices.json`;
- `run.json` has a `finishedAt`, and its `classes`, `passed` and `failed` match the JUnit XML totals.

The JUnit XML is the reference; nothing is derived from the Kensa bundle.

### Other Kensa versions

- `-PkensaVersion=<v>` and `-PkensaPluginVersion=<v>` override the core and plugin versions independently.
- `-PkensaLocal` (or either property above) adds `mavenLocal()` and the Sonatype snapshots repository for both plugins and dependencies.

## Maven

The same tests run under Maven, with the Kensa Maven plugin in place of the Gradle plugin. The pom compiles `src/main/kotlin` and `src/test/kotlin` with `kotlin-maven-plugin`, and Surefire runs them. Use the wrapper (`./mvnw`) or your own Maven 3.9.

```
./mvnw -P forks verify
```

Reports are written to `target/kensa/<profile>/kensa-output`. Open `index.html` there. The Surefire XML is in `target/surefire-reports/<profile>`.

The Kensa plugin is declared with `<extensions>true</extensions>` and runs `prepare-forked-output`, which sets up each JVM's output; the plugin merges it into one report. The Surefire `argLine` ends with `@{argLine}` so that the flags reach each JVM. The pom also binds `merge-forked-output` to `verify`, so the report is complete before the verify step reads it.

### The profiles

Each runs the same classes and writes to its own folder.

| Profile | Gradle task | JVMs |
|---|---|---|
| `forks` (default) | `test` | `forkCount = 4` |
| `single-jvm` | `singleJvmTest` | one JVM, for comparison |
| `fork-every` | `forkEveryTest` | `reuseForks = false`, a new JVM per class, one at a time |
| `forked-parallel` | `forkedParallelTest` | `forkCount = 4` plus JUnit parallel execution of classes |

### The verify step

`./mvnw -P <profile> verify` runs the tests, merges, then runs `verify/VerifyKensaBundle.java`, which makes the same checks as the Gradle verify tasks and also fails if a `partials/` folder is left behind. It reads `target/surefire-reports/<profile>/TEST-*.xml` as the reference. To check a bundle on its own, even after failing tests, run `./mvnw -P <profile> exec:exec@verify-bundle`. CI does that.

The Gradle check is a Gradle task and the Maven one is a standalone Java file; they are kept in step by hand.

### Other Kensa versions

- `-Dkensa.version=<v>` and `-Dkensa.plugin.version=<v>` override the core and plugin versions independently.
- `-Dkensa.snapshots` adds the Sonatype snapshots repository (Maven local is always searched).

For example, against snapshots:

```
./mvnw -P forks verify -Dkensa.version=1.0.4-SNAPSHOT -Dkensa.plugin.version=1.0.3-SNAPSHOT -Dkensa.snapshots
```
