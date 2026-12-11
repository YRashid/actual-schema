# ![Actual Schema — ваша схема PostgreSQL в одном файле.](.github/assets/actual-schema-readme.png)

[English](README.md) | [Русский](README.ru.md)

[![CI](https://github.com/YRashid/actual-schema/actions/workflows/ci.yml/badge.svg)](https://github.com/YRashid/actual-schema/actions/workflows/ci.yml)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.yrashid.actual-schema)](https://plugins.gradle.org/plugin/io.github.yrashid.actual-schema)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.yrashid/actual-schema-maven-plugin)](https://central.sonatype.com/artifact/io.github.yrashid/actual-schema-maven-plugin)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

Actual Schema генерирует итоговый DDL PostgreSQL по миграциям Liquibase. Плагины для Gradle и Maven
используют общий код генерации, нормализации и проверки `schema.sql`.

Для работы не нужны существующая база данных, установленная PostgreSQL, `pg_dump` или Liquibase
CLI. Плагин сам запускает временный контейнер PostgreSQL, применяет changelog, выгружает полученную
схему и удаляет контейнер после завершения задачи.

Плагин полезен, когда требуется:

- хранить в Git понятный для code review снимок `schema.sql`;
- обнаруживать миграции, изменившие итоговую схему без обновления снимка;
- передавать актуальный DDL генераторам кода, инструментам документирования или ревьюерам;
- видеть конечное состояние базы, а не отдельные SQL-команды миграций.

В отличие от `liquibase update-sql`, который описывает шаги миграции, плагин фиксирует состояние
реальной базы PostgreSQL после выполнения этих шагов.

[Подключение в Gradle](#gradle) · [Подключение в Maven](#maven) · [Справочник параметров](#справочник-параметров) · [Настройка CI](#использование-в-ci) · [Частые проблемы](#частые-проблемы)

## Требования

- Gradle 8.5+ или Maven 3.9.0+.
- Java 17+ для запуска выбранного сборщика.
- Запущенный Docker Desktop, Docker Engine или другая совместимая с Testcontainers среда.
- Changelog Liquibase в проекте.

Если нужного Docker-образа PostgreSQL ещё нет локально, Testcontainers скачает его автоматически.
Устанавливать PostgreSQL server или клиентские утилиты на компьютер не требуется.

## Быстрый старт

В примерах используется версия `0.2.0`. Опубликованные версии можно проверить в
[Gradle Plugin Portal](https://plugins.gradle.org/plugin/io.github.yrashid.actual-schema) и
[Maven Central](https://central.sonatype.com/artifact/io.github.yrashid/actual-schema-maven-plugin). Для проверки версии из исходников
см. [CONTRIBUTING.md](CONTRIBUTING.md).

### Gradle

В `build.gradle.kts` подключите плагин и укажите корневой changelog. Параметр `outputFile` задаёт
путь к снимку, который можно добавить в Git.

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

Добавьте плагин в `build/plugins` модуля с миграциями.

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

Чтобы `mvn verify` проверял сохранённый снимок, добавьте в тот же `<plugin>` блок `<executions>`.

```xml
<executions>
    <execution>
        <phase>verify</phase>
        <goals><goal>check</goal></goals>
    </execution>
</executions>
```

## Типовой проект на Spring Boot, Liquibase и PostgreSQL

Обычная структура проекта может выглядеть так:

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

Настройте Spring Boot и плагин на один корневой changelog:

```kotlin
plugins {
    id("org.springframework.boot") version "<ваша версия Spring Boot>"
    id("io.spring.dependency-management") version "<совместимая версия>"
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

    // Храним снимок в Git, чтобы checkActualSchema мог проверять его в CI.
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

Создайте и добавьте в Git первый снимок:

```bash
./gradlew generateActualSchema
git add database/schema.sql
```

Приложение и плагин настраивают Liquibase независимо. Если приложение использует contexts, labels
или параметры changelog, укажите те же значения в Gradle-блоке `actualSchema` или Maven-блоке
`<configuration>`. Плагин выполняет миграции через Liquibase 5.0.3.

## Команды

| Действие | Gradle | Maven |
| --- | --- | --- |
| Создать или обновить снимок | `./gradlew generateActualSchema` | `mvn actual-schema:generate` |
| Проверить сохранённый снимок | `./gradlew checkActualSchema` | `mvn actual-schema:check` |

После изменения миграций обновите снимок и проверьте diff. Чтобы хранить его в Git, задайте
`outputFile` вне каталога сборки, например `database/schema.sql`. Проверка записывает результат
в отдельный файл, побайтово сравнивает его с `outputFile` и завершается с ошибкой, если сохранённый
снимок отсутствует или устарел.

## Конфигурация

Имена параметров совпадают в Gradle и Maven. Например, Gradle-настройке
`schemas.set(listOf("public", "reporting"))` в Maven соответствует
`<schemas><schema>public</schema><schema>reporting</schema></schemas>` внутри `<configuration>`.

### Output file, схемы, образ PostgreSQL и timeout запуска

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

- Пустой список `schemas` означает «выгрузить все схемы».
- Значения `excludeTables` передаются в `pg_dump --exclude-table`.
- Служебные таблицы Liquibase по умолчанию не попадают в снимок.
- Нормализация удаляет заголовки с версиями PostgreSQL, случайные ключи
  `\\restrict`/`\\unrestrict` и различия в завершающих пробелах.

### Liquibase contexts, labels и parameters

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

Указывайте только те значения, которые нужны вашему changelog. Пустые списки contexts и labels
оставляют стандартное поведение выбора миграций Liquibase.

### Справочник параметров

| Свойство | По умолчанию | Назначение |
| --- | --- | --- |
| `changelogFile` | обязательный параметр | Корневой changelog Liquibase |
| `resourceBaseDir` | `src/main/resources` | Базовый каталог подключаемых ресурсов changelog |
| `outputFile` | `generated/actual-schema/schema.sql` в каталоге сборки (`build/` у Gradle, `target/` у Maven) | Путь к снимку |
| `postgresImage` | `postgres:16` | PostgreSQL-совместимый Docker-образ |
| `postgresImageCompatibleSubstituteFor` | `postgres` | Каноническое имя образа для Testcontainers |
| `postgresStartupTimeoutSeconds` | `60` | Timeout запуска временного контейнера PostgreSQL |
| `databaseName` | `actual_schema` | Имя временной базы |
| `username` / `password` | `actual_schema` | Учётные данные только для временной базы |
| `schemas` | `public` | Схемы для `pg_dump`; пустой список означает все схемы |
| `excludeTables` | пусто | Шаблоны таблиц, исключаемых из dump |
| `liquibaseContexts` | пусто | Включённые contexts Liquibase |
| `liquibaseLabels` | пусто | Включённые labels Liquibase |
| `liquibaseParameters` | пусто | Параметры changelog |
| `liquibaseDefaultSchema` | не задан | Default schema для Liquibase |
| `liquibaseSchema` | не задан | Схема служебных таблиц Liquibase |
| `liquibaseChangeLogTable` | `databasechangelog` | Имя служебной таблицы changelog Liquibase |
| `liquibaseChangeLogLockTable` | `databasechangeloglock` | Имя lock-таблицы changelog Liquibase |
| `includeLiquibaseTables` | `false` | Включать служебные таблицы в снимок |
| `normalizeOutput` | `true` | Удалять изменчивые строки `pg_dump` и группировать блоки, создающие индексы, по таблицам |

## Образы PostgreSQL и PostGIS

Testcontainers сам скачивает настроенный образ через Docker. Чтобы использовать другую версию
PostgreSQL, задайте `postgresImage`:

```kotlin
actualSchema {
    postgresImage.set("postgres:17")
}
```

PostgreSQL-совместимые образы, например PostGIS, можно объявить заменой официального образа:

```kotlin
actualSchema {
    postgresImage.set("postgis/postgis:16-3.4")
    postgresImageCompatibleSubstituteFor.set("postgres")
}
```

Для воспроизводимых снимков закрепите образ по digest. Для авторизации в registry Docker и
Testcontainers используют обычную конфигурацию реестра на компьютере пользователя.

## Расширения Liquibase и custom changes

Добавляйте JAR-файлы расширений, парсеры, сериализаторы или классы проекта в изолированный runtime
Liquibase плагина:

```kotlin
dependencies {
    add("actualSchemaLiquibaseRuntime", "org.liquibase.ext:liquibase-hibernate6:VERSION")
    add("actualSchemaLiquibaseRuntime", project(":database-custom-changes"))
}
```

В Maven добавьте зависимость в блок `<dependencies>` **самого плагина** в `pom.xml`. Для классов
из другого модуля укажите координаты его JAR.

Расширения должны быть совместимы с версией Liquibase, которую использует плагин.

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

## Использование в CI

Сгенерируйте `database/schema.sql` локально и добавьте его в Git. Для Maven-проекта в CI
выполните `mvn actual-schema:check` или `mvn verify`, если цель привязана к этой фазе.
Пример для Gradle и GitHub Actions:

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

На GitHub-hosted Ubuntu runners Docker уже установлен. На self-hosted runner Docker-совместимый
daemon должен быть доступен пользователю, запускающему build.

## Частые проблемы

### Docker недоступен

Запустите Docker и проверьте доступ от того же пользователя, который запускает сборку:

```bash
docker info
```

Для Colima, Podman, remote Docker и других совместимых runtimes настройте Testcontainers через
обычные environment variables и параметры socket выбранного runtime.

### Changelog не найден

Используйте project-relative Gradle file provider и убедитесь, что `resourceBaseDir` содержит
ресурсы changelog:

```kotlin
actualSchema {
    changelogFile.set(
        layout.projectDirectory.file("src/main/resources/db/changelog/db.changelog-master.yaml")
    )
    resourceBaseDir.set(layout.projectDirectory.dir("src/main/resources"))
}
```

Также проверьте имя и расширение файла: `.yaml`, `.yml`, `.xml`, `.json` или formatted SQL.

### Snapshot устарел

Пересоздайте его, проверьте diff и закоммитьте ожидаемое изменение:

```bash
./gradlew generateActualSchema
git diff -- database/schema.sql
```

### Testcontainers не может скачать образ PostgreSQL

Попробуйте скачать настроенный образ напрямую:

```bash
docker pull postgres:16
```

Проверьте сеть, учётные данные registry, proxy, имя образа и запрошенный tag. Перед запуском сборки
необходимо отдельно авторизовать Docker в private registry.

Если образ доступен, но PostgreSQL медленно стартует на self-hosted runner, увеличьте
`postgresStartupTimeoutSeconds`.

### Расширение Liquibase не обнаружено

В Gradle проверьте `actualSchemaLiquibaseRuntime`, в Maven — `<dependencies>` самого плагина.

### Плагин не разрешается

Проверьте наличие версии в [Gradle Plugin Portal](https://plugins.gradle.org/plugin/io.github.yrashid.actual-schema)
или [Maven Central](https://central.sonatype.com/artifact/io.github.yrashid/actual-schema-maven-plugin).

## Безопасность и модель доверия

Changelog Liquibase, SQL-файлы и custom change classes являются исполняемыми входными данными.
Запускайте плагин только для доверенного содержимого репозитория, особенно в CI с доступом к Docker
или секретам. Сама база временная и изолированная, но доступ к Docker daemon является привилегией.

О подозрениях на уязвимость сообщайте приватно по инструкции в [SECURITY.md](SECURITY.md).

## Текущие ограничения

- Поддерживается только PostgreSQL.
- Нужен Docker или совместимый с Testcontainers runtime.
- DDL может измениться при обновлении образа PostgreSQL или версии Liquibase.
- В Gradle build cache для генерации отключён, потому что Docker tags могут быть изменяемыми.

## Информация о проекте

Пользовательские изменения описаны в [CHANGELOG.md](CHANGELOG.md). Если вы хотите участвовать в
разработке самого плагина, прочитайте [CONTRIBUTING.md](CONTRIBUTING.md).

## Лицензия

Проект распространяется по [Apache License 2.0](LICENSE).
