# Releasing Compencil

The library uses one version for every module: `version` in the root
`build.gradle.kts`, currently `0.1.0`. Coordinates are
`cn.enaium.compencil:<module>:<version>` for JVM and Android and
`cn.enaium.compencil:<module>-<target>:<version>` for Kotlin/Native, JS and
Wasm publications.

## Requirements

- JDK 21
- Gradle wrapper `9.9.3`
- Android SDK 36 for Android publications
- `cn.enaium.harfbuzz:harfbuzz-kmp:1.0.0-fixed.15.2.0` from Maven Central for the
  JVM and native text engines
- A PGP signing key for a production release
- Maven Central Portal credentials for the final upload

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
declared in `build-logic/build.gradle.kts`; the plugin version is `0.1.0`.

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
declares `cn.enaium.compencil:compencil-compiler:<version>` as its Kotlin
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

1. Run the full verifier:
   `./gradlew jvmTest :compiler-contract:test apiCheck :platform-web:wasmJsBrowserTest :runtime:wasmWasiNodeTest :renderer:wasmWasiNodeTest`
2. Build both Android galleries and both web distributions.
3. Verify the signed staging repository by consuming it from a separate Gradle build.
4. Update `docs/RELEASE_QUALIFICATION.md` with the release result.
5. Confirm the compiler plugin artifact is published from its standalone build.

## API compatibility
