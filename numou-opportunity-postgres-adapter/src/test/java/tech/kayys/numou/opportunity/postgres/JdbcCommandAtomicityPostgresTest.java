package tech.kayys.numou.opportunity.postgres;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import tech.kayys.numou.opportunity.application.*;
import tech.kayys.numou.opportunity.domain.*;

class JdbcCommandAtomicityPostgresTest {
    private static String jdbcUrl;
    private static String adminUser;
    private static String adminPassword;

    @BeforeAll static void prepareDatabase() throws Exception {
        jdbcUrl = System.getenv("OPPORTUNITY_TEST_DATABASE_URL");
        adminUser = System.getenv().getOrDefault("OPPORTUNITY_TEST_DATABASE_USER", "postgres");
        adminPassword = System.getenv().getOrDefault("OPPORTUNITY_TEST_DATABASE_PASSWORD", "postgres");
        Assumptions.assumeTrue(jdbcUrl != null && !jdbcUrl.isBlank());
        Flyway.configure().dataSource(jdbcUrl, adminUser, adminPassword)
                .locations("classpath:db/migration").load().migrate();
        try (Connection connection = DriverManager.getConnection(jdbcUrl, adminUser, adminPassword);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    DO $$ BEGIN
                      CREATE ROLE opportunity_runtime LOGIN PASSWORD 'runtime-secret';
                    EXCEPTION WHEN duplicate_object THEN NULL;
                    END $$;
                    """);
            statement.execute("GRANT USAGE ON SCHEMA public TO opportunity_runtime");
            statement.execute("GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA public TO opportunity_runtime");
        }
    }

    @Test void aggregateAuditOutboxAndReceiptCommitTogetherAndReplayOnce() {
        UUID tenant = UUID.randomUUID(), actor = UUID.randomUUID();
        Opportunity opportunity = opportunity(tenant, actor);
        JdbcTenantTransactionRunner runner = new JdbcTenantTransactionRunner(runtimeDataSource());
        JdbcOpportunityStore store = new JdbcOpportunityStore(runner);
        JdbcOpportunityCommandExecutor executor = new JdbcOpportunityCommandExecutor(runner, new StringResultCodec());
        CommandEnvelope command = command(tenant, actor, opportunity.id(), "atomic-success");

        int[] executions = {0};
        CommandResult<String> first = executor.execute(command, String.class, tx -> {
            executions[0]++;
            store.save(opportunity);
            tx.appendAudit(audit(command, opportunity.id()));
            tx.appendOutbox(event(command, opportunity.id()));
            return opportunity.id().value().toString();
        });
        CommandResult<String> replay = executor.execute(command, String.class, tx -> {
            executions[0]++;
            throw new AssertionError("A replay must not execute command work");
        });

        assertFalse(first.replayed());
        assertTrue(replay.replayed());
        assertEquals(first.value(), replay.value());
        assertEquals(1, executions[0]);
        assertTrue(store.findById(tenant, opportunity.id()).isPresent());
        assertEquals(1, count("opportunity_command_receipt", tenant));
        assertEquals(1, count("opportunity_audit", tenant));
        assertEquals(1, count("opportunity_outbox", tenant));
    }

    @Test void failedCommandRollsBackAggregateAuditOutboxAndReceipt() {
        UUID tenant = UUID.randomUUID(), actor = UUID.randomUUID();
        Opportunity opportunity = opportunity(tenant, actor);
        JdbcTenantTransactionRunner runner = new JdbcTenantTransactionRunner(runtimeDataSource());
        JdbcOpportunityStore store = new JdbcOpportunityStore(runner);
        JdbcOpportunityCommandExecutor executor = new JdbcOpportunityCommandExecutor(runner, new StringResultCodec());
        CommandEnvelope command = command(tenant, actor, opportunity.id(), "atomic-failure");

        assertThrows(IllegalStateException.class, () -> executor.execute(command, String.class, tx -> {
            store.save(opportunity);
            tx.appendAudit(audit(command, opportunity.id()));
            tx.appendOutbox(event(command, opportunity.id()));
            throw new IllegalStateException("simulate downstream application failure");
        }));

        assertTrue(store.findById(tenant, opportunity.id()).isEmpty());
        assertEquals(0, count("opportunity_command_receipt", tenant));
        assertEquals(0, count("opportunity_audit", tenant));
        assertEquals(0, count("opportunity_outbox", tenant));
    }

    private static Opportunity opportunity(UUID tenant, UUID actor) {
        Instant now = Instant.parse("2027-01-02T06:00:00Z");
        return Opportunity.draft(OpportunityId.newId(), tenant, actor, null,
                OpportunityType.of("collaboration"), "Atomicity test", "Test aggregate",
                OpportunityVisibility.TENANT, now, now.plusSeconds(3600), java.util.List.of());
    }

    private static CommandEnvelope command(UUID tenant, UUID actor, OpportunityId id, String key) {
        return new CommandEnvelope(UUID.randomUUID(), tenant, actor, "opportunity.create",
                "Opportunity", id.value().toString(), key, "fingerprint-" + key, 0,
                Instant.parse("2027-01-02T06:00:01Z"), null, null);
    }

    private static AuditRecord audit(CommandEnvelope c, OpportunityId id) {
        return new AuditRecord(UUID.randomUUID(), c.commandId(), c.tenantId(), c.actorId(),
                "Opportunity", id.value().toString(), c.commandType(), 0, 0, c.occurredAt());
    }

    private static OutboxMessage event(CommandEnvelope c, OpportunityId id) {
        return new OutboxMessage(UUID.randomUUID(), c.commandId(), c.tenantId(), "Opportunity",
                id.value().toString(), "opportunity.created.v1", 1, "{\"opportunityId\":\"" + id.value() + "\"}",
                c.correlationId(), c.causationId(), c.occurredAt());
    }

    private static long count(String table, UUID tenant) {
        if (!table.matches("opportunity_(command_receipt|audit|outbox)")) throw new IllegalArgumentException("Unexpected table");
        try (Connection connection = DriverManager.getConnection(jdbcUrl, adminUser, adminPassword);
             PreparedStatement statement = connection.prepareStatement("SELECT count(*) FROM " + table + " WHERE tenant_id=?")) {
            statement.setObject(1, tenant);
            try (ResultSet row = statement.executeQuery()) { row.next(); return row.getLong(1); }
        } catch (Exception failure) { throw new RuntimeException(failure); }
    }

    private static DataSource runtimeDataSource() {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(jdbcUrl); dataSource.setUser("opportunity_runtime"); dataSource.setPassword("runtime-secret");
        return dataSource;
    }

    private static final class StringResultCodec implements CommandResultCodec {
        @Override public String encode(Object value) {
            return "\"" + value.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        }
        @Override public <T> T decode(String payload, Class<T> resultType) {
            if (resultType != String.class) throw new IllegalArgumentException("Unsupported result type");
            return resultType.cast(payload.substring(1, payload.length() - 1));
        }
    }
}
