package io.github.yrashid.actualschema.maven;

import org.apache.maven.plugins.annotations.Mojo;

/** Apply the Liquibase changelog and write the resulting PostgreSQL DDL to the configured snapshot. */
@Mojo(name = "generate")
public class GenerateSchemaMojo extends AbstractSchemaMojo {
    @Override
    void executeGoal() {
        generate(outputFile);
    }
}
