# ![Actual Schema — Your PostgreSQL schema in one file.](.github/assets/actual-schema-readme.png)

[English](README.md) | [Русский](README.ru.md)

[![CI](https://github.com/YRashid/actual-schema/actions/workflows/ci.yml/badge.svg)](https://github.com/YRashid/actual-schema/actions/workflows/ci.yml)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.yrashid.actual-schema)](https://plugins.gradle.org/plugin/io.github.yrashid.actual-schema)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.yrashid/actual-schema-maven-plugin)](https://central.sonatype.com/artifact/io.github.yrashid/actual-schema-maven-plugin)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

Actual Schema generates the final PostgreSQL DDL produced by your Liquibase migrations. The Gradle
and Maven plugins use the same code to generate, normalize and verify `schema.sql`.

You do not need an existing database, a PostgreSQL installation, `pg_dump`, or the Liquibase CLI.
The plugin starts a disposable PostgreSQL container, applies the changelog, exports the resulting
schema, and removes the container when the task finishes.

This is useful when you want to:

- keep a reviewable `schema.sql` snapshot in Git;
- detect migrations that changed the final schema without updating that snapshot;
- provide the current DDL to code generators, documentation tools, or reviewers;
- inspect the final database state instead of the individual migration statements.

Unlike `liquibase update-sql`, which describes migration steps, this plugin captures the state of a
real PostgreSQL database after those steps have been executed.

[Gradle quick start](#gradle) · [Maven quick start](#maven) · [Configuration reference](#configuration-reference) · [CI setup](#ci-usage) · [Troubleshooting](#troubleshooting)

## Requirements

- Gradle 8.5+ or Maven 3.9.0+.
- Java 17+ to run your build tool.
- A running Docker-compatible daemon accessible to the current user.
- A Liquibase changelog in your project.

The PostgreSQL image is downloaded automatically by Testcontainers when it is not already available
locally. No PostgreSQL server or client tools need to be installed on the host.

## Quick start

The examples below use version `0.2.0`. Published versions are listed on the
[Gradle Plugin Portal](https://plugins.gradle.org/plugin/io.github.yrashid.actual-schema) and
[Maven Central](https://central.sonatype.com/artifact/io.github.yrashid/actual-schema-maven-plugin). For a source build, see
[CONTRIBUTING.md](CONTRIBUTING.md).

### Gradle

In `build.gradle.kts`, apply the plugin and point it to the root changelog. Set `outputFile` to
a path you can commit to Git.

```kotlin
plugins {
    id("io.github.yrashid.actual-schema") version "0.2.0"
}

actualSchema {
    changelogFile.set(layout.projectDirectory.file("src/main/resources/db/changelog/db.changelog-master.yaml"))
    outputFile.set(layout.projectDirectory.file("database/schema.sql"))
}
```

```bash
./gradlew generateActualSchema
./gradlew checkActualSchema
```

### Maven

Add the plugin under `build/plugins` in the module containing the migrations.

```xml
<build>
    <plugins>
        <plugin>
            <groupId>io.github.yrashid</groupId>
            <artifactId>actual-schema-maven-plugin</artifactId>
            <version>0.2.0</version>
            <configuration>
                <changelogFile>src/main/resources/db/changelog/db.changelog-master.yaml</changelogFile>
                <outputFile>database/schema.sql</outputFile>
            </configuration>
        </plugin>
    </plugins>
</build>
```

```bash
mvn actual-schema:generate
mvn actual-schema:check
```

To check the committed snapshot during `mvn verify`, add this execution to the same `<plugin>` element.

```xml
<executions>
    <execution>
        <phase>verify</phase>
        <goals><goal>check</goal></goals>
    </execution>
</executions>
```

## Typical Spring Boot, Liquibase, and PostgreSQL setup

A common project layout looks like this:

```text
src/main/resources/
├── application.yaml
└── db/changelog/
    ├── db.changelog-master.yaml
    └── changes/
        ├── 001-create-users.yaml
        └── 002-add-user-status.yaml
database/
└── schema.sql
```

Configure Spring Boot and the plugin to use the same root changelog:

```kotlin
plugins {
    id("org.springframework.boot") version "<your Spring Boot version>"
    id("io.spring.dependency-management") version "<compatible version>"
    id("io.github.yrashid.actual-schema") version "0.2.0"
}

dependencies {
    implementation("org.liquibase:liquibase-core")
    runtimeOnly("org.postgresql:postgresql")
}

actualSchema {
    changelogFile.set(
        layout.projectDirectory.file("src/main/resources/db/changelog/db.changelog-master.yaml")
    )
    resourceBaseDir.set(layout.projectDirectory.dir("src/main/resources"))

    // Store the snapshot in Git so checkActualSchema can verify it in CI.
    outputFile.set(layout.projectDirectory.file("database/schema.sql"))

    postgresImage.set("postgres:16")
    schemas.set(listOf("public"))
}
```

```yaml
# src/main/resources/application.yaml
spring:
  liquibase:
    change-log: classpath:/db/changelog/db.changelog-master.yaml
```

Create and commit the initial snapshot:

```bash
./gradlew generateActualSchema
git add database/schema.sql
```

The application and the plugin configure Liquibase independently. If your application uses
contexts, labels, or changelog parameters, configure the same values in Gradle’s `actualSchema`
block or Maven’s `<configuration>` element. The plugin runs migrations with Liquibase 5.0.3.

## Commands

| Action | Gradle | Maven |
| --- | --- | --- |
| Generate or update the snapshot | `./gradlew generateActualSchema` | `mvn actual-schema:generate` |
| Check the saved snapshot | `./gradlew checkActualSchema` | `mvn actual-schema:check` |

Generate the snapshot after changing migrations and review the SQL diff. Set `outputFile` to a
path outside the build directory, such as `database/schema.sql`, to keep the snapshot in Git.
The check generates a separate candidate, compares it byte-for-byte with `outputFile`, and fails
if the saved file is missing or stale.

## Configuration

Gradle and Maven use the same parameter names. For example, the Gradle setting
`schemas.set(listOf("public", "reporting"))` corresponds to
`<schemas><schema>public</schema><schema>reporting</schema></schemas>` inside Maven’s `<configuration>`.

### Output file, schemas, PostgreSQL image, and startup timeout

```kotlin
actualSchema {
    outputFile.set(layout.projectDirectory.file("database/schema.sql"))

    postgresImage.set("postgres:16")
    postgresStartupTimeoutSeconds.set(60)
    schemas.set(listOf("public", "reporting"))
    excludeTables.set(setOf("public.audit_log"))

    includeLiquibaseTables.set(false)
    normalizeOutput.set(true)
}
```

- An empty `schemas` list means “dump all schemas”.
- `excludeTables` values are passed to `pg_dump --exclude-table`.
- Liquibase metadata tables are omitted by default.
- Output normalization removes PostgreSQL version headers, random `\\restrict`/`\\unrestrict`
  keys, and trailing whitespace differences.

### Liquibase contexts, labels, and parameters

```kotlin
actualSchema {
    liquibaseContexts.set(listOf("production"))
    liquibaseLabels.set(listOf("core"))
    liquibaseParameters.putAll(
        mapOf(
            "schemaName" to "public",
            "tablePrefix" to "app_"
        )
    )

    liquibaseDefaultSchema.set("public")
    liquibaseSchema.set("public")
    liquibaseChangeLogTable.set("databasechangelog")
    liquibaseChangeLogLockTable.set("databasechangeloglock")
}
```

Only configure values that your changelog needs. Empty context and label lists apply migrations
using Liquibase's default selection behavior.

### Configuration reference

| Property | Default | Purpose |
| --- | --- | --- |
| `changelogFile` | required | Root Liquibase changelog |
| `resourceBaseDir` | `src/main/resources` | Base directory for included changelog resources |
| `outputFile` | `generated/actual-schema/schema.sql` in the build directory (Gradle `build/`, Maven `target/`) | Generated schema snapshot |
| `postgresImage` | `postgres:16` | PostgreSQL-compatible container image |
| `postgresImageCompatibleSubstituteFor` | `postgres` | Canonical image name used by Testcontainers |
| `postgresStartupTimeoutSeconds` | `60` | Startup timeout for the temporary PostgreSQL container |
| `databaseName` | `actual_schema` | Name of the temporary database |
| `username` / `password` | `actual_schema` | Credentials used only for the temporary database |
| `schemas` | `public` | Schemas passed to `pg_dump`; empty means all schemas |
| `excludeTables` | empty | Table patterns excluded from the dump |
| `liquibaseContexts` | empty | Liquibase contexts to enable |
| `liquibaseLabels` | empty | Liquibase labels to enable |
| `liquibaseParameters` | empty | Changelog parameters |
| `liquibaseDefaultSchema` | unset | Default schema used by Liquibase |
| `liquibaseSchema` | unset | Schema containing Liquibase metadata tables |
| `liquibaseChangeLogTable` | `databasechangelog` | Name of the Liquibase changelog metadata table |
| `liquibaseChangeLogLockTable` | `databasechangeloglock` | Name of the Liquibase changelog lock table |
| `includeLiquibaseTables` | `false` | Include Liquibase metadata tables in the snapshot |
| `normalizeOutput` | `true` | Remove volatile `pg_dump` output and group index-like statements by table |

## PostgreSQL and PostGIS images

Testcontainers automatically pulls the configured image through Docker. To use another PostgreSQL
version, set `postgresImage`:

```kotlin
actualSchema {
    postgresImage.set("postgres:17")
}
```

PostgreSQL-compatible images such as PostGIS can be declared as substitutes for the official image:

```kotlin
actualSchema {
    postgresImage.set("postgis/postgis:16-3.4")
    postgresImageCompatibleSubstituteFor.set("postgres")
}
```

For reproducible snapshots, pin the image by digest. Registry authentication is handled by Docker
and Testcontainers using the host's normal registry configuration.

## Liquibase extensions and custom changes

Add extension JARs, parsers, serializers, or project classes to the plugin's isolated Liquibase
runtime:

```kotlin
dependencies {
    add("actualSchemaLiquibaseRuntime", "org.liquibase.ext:liquibase-hibernate6:VERSION")
    add("actualSchemaLiquibaseRuntime", project(":database-custom-changes"))
}
```

In Maven, put the dependency in the **plugin’s** `<dependencies>` element in `pom.xml`. For
custom changes from another module, use the coordinates of its JAR.

Extensions must be compatible with the Liquibase version used by the plugin.

## Groovy DSL

```groovy
plugins {
    id 'io.github.yrashid.actual-schema' version '0.2.0'
}

actualSchema {
    changelogFile.set(
        layout.projectDirectory.file('src/main/resources/db/changelog/db.changelog-master.yaml')
    )
    resourceBaseDir.set(layout.projectDirectory.dir('src/main/resources'))
    outputFile.set(layout.projectDirectory.file('database/schema.sql'))

    postgresImage.set('postgres:16')
    postgresStartupTimeoutSeconds.set(60)
    schemas.set(['public'])
    excludeTables.set(['public.audit_log'] as Set)

    liquibaseContexts.set(['production'])
    liquibaseLabels.set(['core'])
    liquibaseParameters.put('schemaName', 'public')

    includeLiquibaseTables.set(false)
    normalizeOutput.set(true)
}
```

## CI usage

Generate `database/schema.sql` locally and commit it. Maven projects can run `mvn actual-schema:check`
in CI, or `mvn verify` when the goal is bound to that phase. For Gradle projects using GitHub Actions:

```yaml
name: Check database schema

on:
  pull_request:
  push:
    branches: [main]

jobs:
  schema:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v6
      - uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: "17"
      - uses: gradle/actions/setup-gradle@v6
      - run: ./gradlew checkActualSchema --configuration-cache
```

GitHub-hosted Ubuntu runners already provide Docker. A self-hosted runner must expose a compatible
Docker daemon to the build user.

## Troubleshooting

### Docker is unavailable

Start Docker and verify that it is reachable from the same user that runs your build:

```bash
docker info
```

For Colima, Podman, remote Docker, or other compatible runtimes, configure Testcontainers using the
runtime's normal environment variables and socket settings.

### Changelog not found

Use a project-relative Gradle file provider and make sure `resourceBaseDir` contains the changelog
resources:

```kotlin
actualSchema {
    changelogFile.set(
        layout.projectDirectory.file("src/main/resources/db/changelog/db.changelog-master.yaml")
    )
    resourceBaseDir.set(layout.projectDirectory.dir("src/main/resources"))
}
```

Also verify the file name and extension: `.yaml`, `.yml`, `.xml`, `.json`, or formatted SQL.

### Snapshot is out of date

Regenerate it, inspect the diff, and commit the expected change:

```bash
./gradlew generateActualSchema
git diff -- database/schema.sql
```

### Testcontainers cannot pull the PostgreSQL image

Try pulling the configured image directly:

```bash
docker pull postgres:16
```

Check network access, registry credentials, proxy configuration, the image name, and the requested
tag. Private registries must be authenticated through Docker before running the build.

If the image is available but PostgreSQL starts too slowly on a self-hosted runner, increase
`postgresStartupTimeoutSeconds`.

### Liquibase extension is not discovered

Check `actualSchemaLiquibaseRuntime` in Gradle or the plugin’s `<dependencies>` in Maven.

### Plugin cannot be resolved

Check that the requested version is listed on the [Gradle Plugin Portal](https://plugins.gradle.org/plugin/io.github.yrashid.actual-schema)
or [Maven Central](https://central.sonatype.com/artifact/io.github.yrashid/actual-schema-maven-plugin).

## Security and trust model

Liquibase changelogs, SQL files, and custom change classes are executable build inputs. Run the
plugin only on trusted repository contents, particularly in CI jobs with Docker or secret access.
The database itself is temporary and isolated, but access to the Docker daemon is privileged.

Report suspected vulnerabilities privately as described in [SECURITY.md](SECURITY.md).

## Current limitations

- PostgreSQL is the only supported database.
- Docker or a Testcontainers-compatible runtime is required.
- Generated DDL can change when the PostgreSQL image or Liquibase version changes.
- Gradle build-cache storage is disabled because Docker image tags may be mutable.

## Project information

User-visible changes are documented in [CHANGELOG.md](CHANGELOG.md). If you want to contribute to
the plugin itself, see [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Licensed under the [Apache License 2.0](LICENSE).
