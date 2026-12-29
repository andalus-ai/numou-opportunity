package tech.kayys.numou.opportunity.postgres;

import java.sql.*;
import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.opportunity.application.*;

/** PostgreSQL-backed idempotent command executor. Work, receipt, audit and outbox share one transaction. */
public final class JdbcOpportunityCommandExecutor implements OpportunityCommandExecutor {
    private final JdbcTenantTransactionRunner transactions;
    private final CommandResultCodec codec;
    public JdbcOpportunityCommandExecutor(JdbcTenantTransactionRunner transactions, CommandResultCodec codec) {
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public <T> CommandResult<T> execute(CommandEnvelope envelope, Class<T> resultType, CommandWork<T> work) {
        Objects.requireNonNull(envelope); Objects.requireNonNull(resultType); Objects.requireNonNull(work);
        return transactions.execute(envelope.tenantId(), connection -> {
            lockIdempotencyKey(connection, envelope.tenantId(), envelope.idempotencyKey());
            CommandResult<T> replay = findReceipt(connection, envelope, resultType);
            if (replay != null) return replay;
            JdbcCommandTransaction transaction = new JdbcCommandTransaction(connection, envelope.tenantId());
            T value = work.execute(transaction);
            String payload = codec.encode(value);
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO opportunity_command_receipt
                    (tenant_id, idempotency_key, command_id, command_type, aggregate_type, aggregate_id,
                     payload_fingerprint, result_type, result_payload, completed_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
                    """)) {
                insert.setObject(1, envelope.tenantId());
                insert.setString(2, envelope.idempotencyKey());
                insert.setObject(3, envelope.commandId());
                insert.setString(4, envelope.commandType());
                insert.setString(5, envelope.aggregateType());
                insert.setString(6, envelope.aggregateId());
                insert.setString(7, envelope.payloadFingerprint());
                insert.setString(8, resultType.getName());
                insert.setString(9, payload);
                insert.setTimestamp(10, Timestamp.from(envelope.occurredAt()));
                insert.executeUpdate();
            }
            return new CommandResult<>(envelope.commandId(), value, false);
        });
    }

    private void lockIdempotencyKey(Connection connection, UUID tenantId, String key) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "select pg_advisory_xact_lock(hashtextextended(?::text, 0))")) {
            statement.setString(1, tenantId + ":" + key);
            statement.execute();
        }
    }

    private <T> CommandResult<T> findReceipt(Connection connection, CommandEnvelope command,
                                               Class<T> resultType) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT command_id, command_type, aggregate_type, aggregate_id, payload_fingerprint,
                       result_type, result_payload::text
                FROM opportunity_command_receipt WHERE tenant_id=? AND idempotency_key=?
                """)) {
            statement.setObject(1, command.tenantId());
            statement.setString(2, command.idempotencyKey());
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) return null;
                boolean matches = row.getString("command_type").equals(command.commandType())
                        && row.getString("aggregate_type").equals(command.aggregateType())
                        && row.getString("aggregate_id").equals(command.aggregateId())
                        && row.getString("payload_fingerprint").equals(command.payloadFingerprint())
                        && row.getString("result_type").equals(resultType.getName());
                if (!matches) throw new IdempotencyConflictException("Idempotency key was reused for a different command");
                UUID originalCommandId = row.getObject("command_id", UUID.class);
                T value = codec.decode(row.getString("result_payload"), resultType);
                return new CommandResult<>(originalCommandId, value, true);
            }
        }
    }
}