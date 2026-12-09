package io.github.yrashid.actualschema.maven;

import io.github.yrashid.actualschema.core.ActualSchema;
import io.github.yrashid.actualschema.core.PostgreSqlGenerationConfig;
import io.github.yrashid.actualschema.core.SchemaException;
import io.github.yrashid.actualschema.core.SchemaLogger;
import io.github.yrashid.actualschema.core.SnapshotMismatchException;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Parameter;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Shared configuration for the Actual Schema goals. */
public abstract class AbstractSchemaMojo extends AbstractMojo {
    /** Root Liquibase changelog to apply. */
    @Parameter(property = "actualSchema.changelogFile", required = true)
    private File changelogFile;

    /** Root directory for changelog resources. */
    @Parameter(property = "actualSchema.resourceBaseDir", defaultValue = "${project.basedir}/src/main/resources")
    private File resourceBaseDir;

    /** Snapshot to write during generation or compare during verification. */
    @Parameter(property = "actualSchema.outputFile", defaultValue = "${project.build.directory}/generated/actual-schema/schema.sql")
    protected File outputFile;

    /** PostgreSQL-compatible Docker image. */
    @Parameter(property = "actualSchema.postgresImage", defaultValue = "postgres:16")
    private String postgresImage;

    /** Canonical image name for compatible substitutes such as PostGIS. */
    @Parameter(property = "actualSchema.postgresImageCompatibleSubstituteFor", defaultValue = "postgres")
    private String postgresImageCompatibleSubstituteFor;

    /** Maximum time in seconds to wait for PostgreSQL to start. */
    @Parameter(property = "actualSchema.postgresStartupTimeoutSeconds", defaultValue = "60")
    private int postgresStartupTimeoutSeconds;

    /** Temporary database name. */
    @Parameter(property = "actualSchema.databaseName", defaultValue = "actual_schema")
    private String databaseName;

    /** Temporary database user. */
    @Parameter(property = "actualSchema.username", defaultValue = "actual_schema")
    private String username;

    /** Temporary database password. */
    @Parameter(property = "actualSchema.password", defaultValue = "actual_schema")
    private String password;

    /** PostgreSQL schemas to dump. Defaults to public. An empty list selects all schemas. */
    @Parameter
    private List<String> schemas = List.of("public");

    /** Table patterns to exclude from the dump. */
    @Parameter
    private Set<String> excludeTables = Set.of();

    /** Liquibase contexts enabled while applying the changelog. */
    @Parameter
    private List<String> liquibaseContexts = List.of();

    /** Liquibase labels enabled while applying the changelog. */
    @Parameter
    private List<String> liquibaseLabels = List.of();

    /** Parameters passed to the Liquibase changelog. */
    @Parameter
    private Map<String, String> liquibaseParameters = Map.of();

    /** Default schema for Liquibase. */
    @Parameter(property = "actualSchema.liquibaseDefaultSchema")
    private String liquibaseDefaultSchema;

    /** Schema containing the Liquibase metadata tables. */
    @Parameter(property = "actualSchema.liquibaseSchema")
    private String liquibaseSchema;

    /** Liquibase changelog history table name. */
    @Parameter(property = "actualSchema.liquibaseChangeLogTable", defaultValue = "databasechangelog")
    private String liquibaseChangeLogTable;

    /** Liquibase changelog lock table name. */
    @Parameter(property = "actualSchema.liquibaseChangeLogLockTable", defaultValue = "databasechangeloglock")
    private String liquibaseChangeLogLockTable;

    /** Include Liquibase metadata tables in the snapshot. */
    @Parameter(property = "actualSchema.includeLiquibaseTables", defaultValue = "false")
    private boolean includeLiquibaseTables;

    /** Normalize volatile pg_dump output and group indexes by table. */
    @Parameter(property = "actualSchema.normalizeOutput", defaultValue = "true")
    private boolean normalizeOutput;

    @Override
    public final void execute() throws MojoExecutionException, MojoFailureException {
        try {
            executeGoal();
        } catch (SnapshotMismatchException exception) {
            throw new MojoFailureException(exception.getMessage(), exception);
        } catch (SchemaException exception) {
            throw new MojoExecutionException(exception.getMessage(), exception);
        }
    }

    abstract void executeGoal();

    void generate(File destination) {
        PostgreSqlGenerationConfig config = new PostgreSqlGenerationConfig(
                changelogFile, resourceBaseDir, postgresImage, postgresImageCompatibleSubstituteFor,
                postgresStartupTimeoutSeconds, databaseName, username, password, schemas, excludeTables,
                liquibaseContexts, liquibaseLabels, liquibaseParameters, liquibaseDefaultSchema, liquibaseSchema,
                liquibaseChangeLogTable, liquibaseChangeLogLockTable, includeLiquibaseTables, normalizeOutput);
        ActualSchema.generate(config, destination, new SchemaLogger() {
            @Override
            public void info(String message) {
                getLog().info(message);
            }

            @Override
            public void warn(String message, Throwable cause) {
                getLog().warn(message, cause);
            }
        });
    }
}
