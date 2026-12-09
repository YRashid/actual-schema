plugins {
    id("io.github.yrashid.actual-schema")
}

actualSchema {
    changelogFile.set(layout.projectDirectory.file("src/main/resources/db/changelog.sql"))
    outputFile.set(layout.projectDirectory.file("schema.sql"))
    liquibaseParameters.put("tableName", "parity_widget")
}
