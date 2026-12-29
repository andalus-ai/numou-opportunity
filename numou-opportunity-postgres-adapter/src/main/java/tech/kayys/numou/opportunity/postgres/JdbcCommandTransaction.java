package tech.kayys.numou.opportunity.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.opportunity.application.*;

/** Writes audit and outbox rows using the executor's already-open connection. */
final class JdbcCommandTransaction implements CommandTransaction {
    private final Connection connection;
    private final UUID tenantId;
    JdbcCommandTransaction(Connection connection, UUID tenantId) {
        this.connection = Objects.requireNonNull(connection);
        this.tenantId = Objects.requireNonNull(tenantId);
    }
    @Override public void appendAudit(AuditRecord record) {
        requireTenant(record.tenantId());
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO opportunity_audit
                (audit_id, command_id, tenant_id, actor_id, aggregate_type, aggregate_id, action,
                 revision_before, revision_after, occurred_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setObject(1, record.auditId()); statement.setObject(2, record.commandId());
            statement.setObject(3, record.tenantId()); statement.setObject(4, record.actorId());
            statement.setString(5, record.aggregateType()); statement.setString(6, record.aggregateId());
            statement.setString(7, record.action()); statement.setLong(8, record.revisionBefore());
            statement.setLong(9, record.revisionAfter()); statement.setTimestamp(10, Timestamp.from(record.occurredAt()));
            statement.executeUpdate();
        } catch (SQLException failure) { throw new JdbcPersistenceException("Unable to append audit record", failure); }
    }
    @Override public void appendOutbox(OutboxMessage event) {
        requireTenant(event.tenantId());
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO opportunity_outbox
                (event_id, command_id, tenant_id, aggregate_type, aggregate_id, event_type,
                 schema_version, payload, correlation_id, causation_id, occurred_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?)
                """)) {
            statement.setObject(1, event.eventId()); statement.setObject(2, event.commandId());
            statement.setObject(3, event.tenantId()); statement.setString(4, event.aggregateType());
            statement.setString(5, event.aggregateId()); statement.setString(6, event.eventType());
            statement.setInt(7, event.schemaVersion()); statement.setString(8, event.payload());
            statement.setObject(9, event.correlationId()); statement.setObject(10, event.causationId());
            statement.setTimestamp(11, Timestamp.from(event.occurredAt())); statement.executeUpdate();
        } catch (SQLException failure) { throw new JdbcPersistenceException("Unable to append outbox event", failure); }
    }
    private void requireTenant(UUID value) {
        if (!tenantId.equals(value)) throw new SecurityException("Audit/outbox tenant differs from transaction tenant");
    }
}