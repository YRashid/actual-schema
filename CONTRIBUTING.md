# Contributing to Actual Schema

## Development setup

Use JDK 17, Maven 3.9.0+ and a running Docker-compatible daemon. Run these commands from the repository root:

```bash
./gradlew clean check publishToMavenLocal --configuration-cache
mvn -B -f actual-schema-maven-plugin/pom.xml install
scripts/check-plugin-parity.sh
```

Gradle builds `actual-schema-core` and `actual-schema-gradle-plugin`, runs the unit and TestKit
tests, and installs the artifacts into your local Maven repository. Maven then builds and installs
`actual-schema-maven-plugin` against that same core. The last command runs both plugins against the
same migrations, compares their SQL snapshots, and checks how they handle a stale snapshot.

For a quick Gradle check without Docker, run `./gradlew test validatePlugins`.

### Trying a development build in another project

After the local installation above, use the version from `gradle.properties` in your example
project. Maven resolves locally installed plugins automatically. For Gradle, add the local
repository in the example project's `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
    }
}
```

## Proposing a change

1. Open an issue first for substantial behavior or public API changes.
2. Keep each pull request focused on one problem.
3. Add or update tests for observable behavior.
4. Update `README.md`, `README.ru.md`, and `CHANGELOG.md` when user-facing behavior changes.
5. Run the full checks before requesting review.

The Gradle plugin supports Gradle 8.5+, and the Maven plugin supports Maven 3.9.0+. Both run on
Java 17+. Keep generation and comparison behavior in `actual-schema-core`, so fixes apply to both
build tools.

## Releasing

Set the same version in `gradle.properties` and the Maven plugin POM. Pushing a matching
`v<version>` tag starts the release workflow. It publishes `actual-schema-core` and
`actual-schema-maven-plugin` to Maven Central, then publishes the Gradle plugin to the Gradle Plugin Portal.

After publication, move the released changes from `Unreleased` into a dated section in `CHANGELOG.md`
and create a GitHub Release for the existing tag using those notes.

Configure the following repository secrets for publication:

- `CENTRAL_USERNAME` and `CENTRAL_PASSWORD` from a Central Portal user token with publishing access to `io.github.yrashid`.
- `GPG_PUBLIC_KEY` and `GPG_PRIVATE_KEY` containing the ASCII-armored release signing keys. Set `GPG_PASSPHRASE` if the private key is password-protected. The public key must be available to Maven Central.
- `GRADLE_PUBLISH_KEY` and `GRADLE_PUBLISH_SECRET` for the Gradle Plugin Portal.

## Pull requests

Describe the problem, the chosen approach, and how you verified it. Include a minimal reproducer for
bug fixes when practical. Do not include publishing credentials, Docker registry credentials,
database passwords, generated build output, or unrelated formatting changes.

By participating, you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md).
