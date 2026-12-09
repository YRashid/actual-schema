#!/usr/bin/env bash
set -euo pipefail

project_root=$(cd "$(dirname "$0")/.." && pwd)
version=$(sed -n 's/^version=//p' "$project_root/gradle.properties")
fixture=$(mktemp -d)
trap 'rm -rf "$fixture"' EXIT
cp -R "$project_root/src/it/parity/." "$fixture/"
cd "$fixture"
gradle=("${GRADLE_BIN:-$project_root/gradlew}" --console=plain "-PpluginVersion=$version")
maven=(mvn -B -ntp "-DpluginVersion=$version")

"${gradle[@]}" generateActualSchema
grep -Fq "CREATE TABLE public.parity_widget" schema.sql
mv schema.sql from-gradle.sql
"${maven[@]}" actual-schema:generate
cmp from-gradle.sql schema.sql
"${gradle[@]}" checkActualSchema
"${maven[@]}" actual-schema:check

# A check against newer migrations must fail and preserve the committed snapshot.
cat >> src/main/resources/db/changelog.sql <<'SQL'

--changeset example:update-widget
ALTER TABLE ${tableName} ADD COLUMN quantity integer;
SQL

expect_stale() {
    if "$@" > check.log 2>&1; then
        echo "Expected the build to report a stale snapshot" >&2
        exit 1
    fi
    if ! grep -Fq "Actual database schema is out of date" check.log; then
        cat check.log >&2
        exit 1
    fi
    cmp from-gradle.sql schema.sql
}
expect_stale "${gradle[@]}" checkActualSchema
expect_stale "${maven[@]}" verify
echo "Gradle and Maven generated identical SQL and detected the stale snapshot."
