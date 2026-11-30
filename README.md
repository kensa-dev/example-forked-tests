# example-forked-tests

A small [Kensa](https://kensa.dev) project for a cinema box office, written to show a Gradle test task that runs in several JVMs, and to catch a bug that comes with it.

## What it shows

- About 20 Kensa test classes in Kotlin (Given/When/Then, captured interactions between Customer, Box Office, Payments and Notifications, sequence diagrams, one suite-wide `@KensaTab`).
- The Gradle plugin set up with `maxParallelForks = 4` on the default `test` task.
- A check that compares each Kensa report with the JUnit results of the same run.

Forked test tasks currently produce incomplete reports: every JVM wipes and rewrites the same Kensa output folder. This is tracked in https://github.com/kensa-dev/kensa/issues/294. The verify tasks below are expected to fail for the forked tasks until that is fixed.

## Run it

```
./gradlew test verifyTestBundle
```

Reports are written to `build/kensa/<task>/kensa-output`. Open `index.html` there.

## The four test tasks

All four run the same classes and each writes to its own folder (via the `kensa.output.root` system property).

| Task | JVMs |
|---|---|
| `test` | `maxParallelForks = 4` |
| `singleJvmTest` | one JVM, the control |
| `forkEveryTest` | `forkEvery = 1`, a new JVM per class, one at a time |
| `forkedParallelTest` | `maxParallelForks = 4` plus JUnit parallel execution of classes |

## The verify tasks

`verifyTestBundle`, `verifySingleJvmTestBundle`, `verifyForkEveryTestBundle` and `verifyForkedParallelTestBundle` are not part of `check`. Each one fails, listing what is missing, unless:

- every class in `build/test-results/<task>/TEST-*.xml` has `results/<class>.json` in the bundle;
- every one of those classes is in the bundle's `indices.json`;
- `run.json` has a `finishedAt`, and its `classes`, `passed` and `failed` match the JUnit XML totals.

The JUnit XML is the reference; nothing is derived from the Kensa bundle.

## Other Kensa versions

The build uses released versions from Maven Central and the plugin portal. To try a local or snapshot build:

- `-PkensaVersion=<v>` and `-PkensaPluginVersion=<v>` override the core and plugin versions independently.
- `-PkensaLocal` (or either property above) adds `mavenLocal()` and the Sonatype snapshots repository for both plugins and dependencies.
