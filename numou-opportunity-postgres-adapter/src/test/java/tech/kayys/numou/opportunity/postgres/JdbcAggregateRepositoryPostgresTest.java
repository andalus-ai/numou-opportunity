package tech.kayys.numou.opportunity.postgres;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.postgresql.ds.PGSimpleDataSource;

class JdbcAggregateRepositoryPostgresTest {
    private static String jdbcUrl;
    private static String adminUser;
    private static String adminPassword;

    @BeforeAll
    static void migrateAndPrepareRuntimeRole() throws Exception {
        jdbcUrl = System.getenv("OPPORTUNITY_TEST_DATABASE_URL");
        adminUser = System.getenv().getOrDefault("OPPORTUNITY_TEST_DATABASE_USER", "postgres");
        adminPassword = System.getenv().getOrDefault("OPPORTUNITY_TEST_DATABASE_PASSWORD", "postgres");
        Assumptions.assumeTrue(jdbcUrl != null && !jdbcUrl.isBlank(),
                "Set OPPORTUNITY_TEST_DATABASE_URL to run PostgreSQL integration tests");

        Flyway.configure()
                .dataSource(jdbcUrl, adminUser, adminPassword)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection = DriverManager.getConnection(jdbcUrl, adminUser, adminPassword);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    DO $$
                    BEGIN
                      CREATE ROLE opportunity_runtime LOGIN PASSWORD 'runtime-secret';
                    EXCEPTION WHEN duplicate_object THEN
                      NULL;
                    END $$;
                    """);
            statement.execute("GRANT USAGE ON SCHEMA public TO opportunity_runtime");
            statement.execute("GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA public TO opportunity_runtime");
        }
    }

    @Test
    void migrationCreatesTenantProtectedTablesAndRuntimeCannotReadAnotherTenant() {
        JdbcTenantTransactionRunner runner = new JdbcTenantTransactionRunner(runtimeDataSource());
        JdbcAggregateRepository<StoredAggregate> repository = repository(runner);
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();

        repository.save(new StoredAggregate(tenantA, aggregateId, 0, "private-to-A"));

        assertEquals(Optional.of(new StoredAggregate(tenantA, aggregateId, 0, "private-to-A")),
                repository.find(tenantA, aggregateId));
        assertTrue(repository.find(tenantB, aggregateId).isEmpty());
    }

    @Test
    void optimisticRevisionGuardRejectsStaleWriterWithoutOverwritingCurrentState() {
        JdbcTenantTransactionRunner runner = new JdbcTenantTransactionRunner(runtimeDataSource());
        JdbcAggregateRepository<StoredAggregate> repository = repository(runner);
        UUID tenant = UUID.randomUUID();
        UUID id = UUID.randomUUID();

        repository.save(new StoredAggregate(tenant, id, 0, "initial"));
        repository.save(new StoredAggregate(tenant, id, 1, "updated"));

        assertThrows(OptimisticConcurrencyException.class,
                () -> repository.save(new StoredAggregate(tenant, id, 1, "stale-overwrite")));
        assertEquals(Optional.of(new StoredAggregate(tenant, id, 1, "updated")),
                repository.find(tenant, id));
    }

    private static JdbcAggregateRepository<StoredAggregate> repository(JdbcTenantTransactionRunner runner) {
        return new JdbcAggregateRepository<>(runner, "opportunity_aggregate", "StoredAggregate",
                new StoredAggregateCodec(), StoredAggregate::tenantId, StoredAggregate::id,
                StoredAggregate::revision);
    }

    private static DataSource runtimeDataSource() {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(jdbcUrl);
        dataSource.setUser("opportunity_runtime");
        dataSource.setPassword("runtime-secret");
        return dataSource;
    }

    private record StoredAggregate(UUID tenantId, UUID id, long revision, String value) {}

    /** Test-only codec: production aggregates require dedicated invariant-preserving codecs. */
    private static final class StoredAggregateCodec implements AggregateCodec<StoredAggregate> {
        @Override public int schemaVersion() { return 1; }

        @Override
        public String encode(StoredAggregate value) {
            String wire = value.tenantId() + "|" + value.id() + "|" + value.revision() + "|" + value.value();
            String encoded = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(wire.getBytes(StandardCharsets.UTF_8));
            return "{\"encoded\":\"" + encoded + "\"}";
        }

        @Override
        public StoredAggregate decode(String payload, int schemaVersion) {
            if (schemaVersion != 1) throw new IllegalArgumentException("Unsupported test payload version");
            int valueStart = payload.indexOf("\"", payload.indexOf(":")) + 1;
            String encoded = payload.substring(valueStart, payload.lastIndexOf("\""));
            String wire = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            String[] fields = wire.split("\\|", 4);
            return new StoredAggregate(UUID.fromString(fields[0]), UUID.fromString(fields[1]),
                    Long.parseLong(fields[2]), fields[3]);
        }
    }
}
