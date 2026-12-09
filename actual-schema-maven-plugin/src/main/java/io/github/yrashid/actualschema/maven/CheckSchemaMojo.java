package io.github.yrashid.actualschema.maven;

import io.github.yrashid.actualschema.core.ActualSchema;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

import java.io.File;

/** Fail the build when the configured snapshot differs from the current Liquibase migrations. */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VERIFY)
public class CheckSchemaMojo extends AbstractSchemaMojo {
    /** Module build directory for the generated comparison candidate. */
    @Parameter(defaultValue = "${project.build.directory}", readonly = true, required = true)
    private File buildDirectory;

    @Override
    void executeGoal() {
        File defaultCandidate = new File(buildDirectory, "generated/actual-schema/check/schema.sql");
        File candidate = ActualSchema.checkCandidate(outputFile, defaultCandidate);
        generate(candidate);
        ActualSchema.check(outputFile, candidate, "mvn actual-schema:generate");
        getLog().info("Actual database schema is up to date: " + outputFile);
    }
}
