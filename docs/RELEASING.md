# Releasing Compencil

Library versions and the Gradle plugin version are declared separately in
`gradle/libs.versions.toml`:

- `compencil` is the version of every library module and of the standalone
  `compencil-compiler` artifact. Coordinates are
  `cn.enaium.compencil:<module>:<compencil>` for JVM and Android and
  `cn.enaium.compencil:<module>-<target>:<compencil>` for Kotlin/Native, JS and
  Wasm publications.
- `compencilGradlePlugin` is the independent Gradle Plugin Portal version in
  `build-logic`. The compiler artifact embedded by the plugin follows the
  library `compencil` version.

## Requirements

- JDK 21
- Gradle wrapper `9.9.3`
- Android SDK 36 for Android publications
- `cn.enaium.harfbuzz:harfbuzz-kmp:1.0.0-fixed.15.2.0` from Maven Central for the
  JVM and native text engines
- A PGP signing key for a production release
- Maven Central Portal credentials for the final upload

## Manual release workflows

Two GitHub Actions workflows replace the previous push/PR CI:

- **Test** (`.github/workflows/test.yml`): manually runs the release verifier,
  builds Android and web distributions, links the macOS executables, publishes
  every library plus `compencil-compiler` to Maven Local with signing enabled,
  verifies the `.asc` files, and resolves the library UI artifact from a
  separate temporary Gradle consumer using the version catalog value.
- **Publish** (`.github/workflows/publish.yml`): manually uploads all library
  modules and `compencil-compiler` to Maven Central. It deliberately does not
  publish the Gradle plugin, samples, or benchmarks.

Both workflows require these repository secrets:

| Secret | Source |
| --- | --- |
| `MAVEN_CENTRAL_USERNAME` | Central Portal user-token username |
| `MAVEN_CENTRAL_PASSWORD` | Central Portal user-token password |
| `SIGNING_KEY` | base64 of the ASCII-armored private key |
| `SIGNING_KEY_ID` | 8 hex digits without `0x` |
| `SIGNING_PASSWORD` | private-key passphrase |

The Test workflow always publishes to the runner's Maven Local repository, not
to Central. The Publish workflow uploads a Central Portal deployment with
automatic release disabled; release the deployment manually in the Portal after
validation. Gradle Plugin Portal publication remains a separate manual process.

## Build the staging repository

Every library module applies `com.vanniktech.maven.publish` through
`build-logic/src/main/kotlin/cn.enaium.compencil.kmp.gradle.kts`. The plugin owns the
Maven publications, POMs, sources jars, empty javadoc jars, signing, and Central
upload tasks. Samples, benchmarks, and the dependency-only `testing` aggregator
are excluded. A plain `staging` repository is also registered for offline
verification.

```bash
./gradlew publishAllPublicationsToStagingRepository
(cd compiler && ../gradlew publishAllPublicationsToStagingRepository)
```

Artifacts are written to `build/staging-repo`. The plugin produces the Kotlin
Multiplatform root publication, each target publication, source jars, empty
javadoc jars, and Gradle module metadata. The standalone compiler build
publishes `cn.enaium.compencil:compencil-compiler` into the same repository.

## Sign artifacts

Set an armored in-memory PGP key and its passphrase, then run the same task:

```bash
export SIGNING_IN_MEMORY_KEY="$(cat /secure/compencil-signing-key.asc)"
export SIGNING_IN_MEMORY_KEY_PASSWORD="..."
./gradlew publishAllPublicationsToStagingRepository --no-parallel
```

The Vanniktech plugin signs every Maven publication when
`signingInMemoryKey` or `SIGNING_IN_MEMORY_KEY` is present. The convention
bridges the environment variable into the plugin's in-memory PGP signing setup.
Verify `.asc` files next to every `.jar`, `.aar`, `.klib`, `.module` and `.pom`.

## Publish Gradle plugins

The Gradle integration lives in the included `build-logic` build and is
published separately to the official Gradle Plugin Portal. It exposes:

- `cn.enaium.compencil.compiler` — Kotlin compiler plugin integration.
- `cn.enaium.compencil.kmp` — the shared Kotlin Multiplatform convention plugin.

Plugin metadata (display name, description, tags, website and VCS URL) is
declared in `build-logic/build.gradle.kts`; the plugin version comes from
`compencilGradlePlugin` in `gradle/libs.versions.toml` and can be bumped
independently of the library version.

Portal credentials are read from `gradle.publish.key` and
`gradle.publish.secret` in `~/.gradle/gradle.properties` (or the corresponding
`ORG_GRADLE_PROJECT_` environment variables).

Validate the plugin without uploading:

```bash
./gradlew -p build-logic validatePlugins
./gradlew -p build-logic publishPlugins --validate-only
```

Publish after a release decision:

```bash
./gradlew -p build-logic publishPlugins
```

The Portal publication is independent of Maven Central. The compiler plugin
declares `cn.enaium.compencil:compencil-compiler:<compencil>` as its Kotlin
compiler artifact, so publish that implementation artifact to Central before
publishing the Gradle plugin.

## Publish to Maven Central

Maven Central does not accept an unsigned deployment. The plugin publishes
signed artifacts through the Sonatype Central Portal. Configure credentials and
the in-memory key, then publish:

```bash
export ORG_GRADLE_PROJECT_mavenCentralUsername="<portal-token-user>"
export ORG_GRADLE_PROJECT_mavenCentralPassword="<portal-token-password>"
export ORG_GRADLE_PROJECT_signingInMemoryKey="$(cat /secure/compencil-signing-key.asc)"
export ORG_GRADLE_PROJECT_signingInMemoryKeyPassword="..."

./gradlew publishToMavenCentral
(cd compiler && ../gradlew publishToMavenCentral)
```

`publishToMavenCentral` uploads a deployment that must be released manually in
the Central Portal. To release automatically after validation, use
`publishAndReleaseToMavenCentral`. Snapshot versions go to the Central snapshot
repository. The module tasks are created by
`com.vanniktech.maven.publish`; do not hand-upload a staging directory.

Before uploading:

1. Run the manual **Test** workflow on the release candidate commit.
2. Confirm its signed Maven Local publication and separate consumer resolution steps pass.
3. Run the full verifier locally as well when iterating:
   `./gradlew jvmTest :compiler-contract:test apiCheck :platform-web:wasmJsBrowserTest :runtime:wasmWasiNodeTest :renderer:wasmWasiNodeTest`
4. Build both Android galleries and both web distributions.
5. Update `docs/RELEASE_QUALIFICATION.md` with the release result.
6. Confirm the compiler artifact is published from its standalone build. The
   Gradle plugin is intentionally outside CI and is published separately after
   the compiler artifact.

## API compatibility
