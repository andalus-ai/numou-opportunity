package tech.kayys.numou.opportunity.postgres;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/**
 * Shared JSONB aggregate persistence primitive. Table names are fixed by adapter constructors;
 * payload encoding is delegated to an explicit codec. All SQL joins the tenant transaction.
 */
final class JdbcAggregateRepository<T> {
    private final JdbcTenantTransactionRunner transactions;
    private final String table;
    private final String aggregateType;
    private final AggregateCodec<T> codec;
    private final Function<T, UUID> tenantId;
    private final Function<T, UUID> aggregateId;
    private final ToLongFunction<T> revision;

    JdbcAggregateRepository(JdbcTenantTransactionRunner transactions, String table, String aggregateType,
            AggregateCodec<T> codec, Function<T, UUID> tenantId,
            Function<T, UUID> aggregateId, ToLongFunction<T> revision) {
        this.transactions = Objects.requireNonNull(transactions);
        if (table == null || !table.matches("[a-z][a-z0-9_]*")) throw new IllegalArgumentException("Invalid table");
        this.table = table;
        this.aggregateType = Objects.requireNonNull(aggregateType);
        this.codec = Objects.requireNonNull(codec);
        if (codec.schemaVersion() < 1) throw new IllegalArgumentException("Codec schema version must be positive");
        this.tenantId = Objects.requireNonNull(tenantId);
        this.aggregateId = Objects.requireNonNull(aggregateId);
        this.revision = Objects.requireNonNull(revision);
    }

    Optional<T> find(UUID tenant, UUID id) {
        return transactions.execute(tenant, connection -> {
            String sql = "select payload::text, payload_schema_version from " + table
                    + " where tenant_id = ? and aggregate_id = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setObject(1, tenant);
                statement.setObject(2, id);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) return Optional.empty();
                    T aggregate = codec.decode(rows.getString(1), rows.getInt(2));
                    if (aggregate == null || !tenant.equals(tenantId.apply(aggregate))
                            || !id.equals(aggregateId.apply(aggregate))) {
                        throw new JdbcPersistenceException(
                                "Decoded " + aggregateType + " identity does not match its tenant-scoped row", null);
                    }
                    return Optional.of(aggregate);
                }
            }
        });
    }

    T save(T aggregate) {
        Objects.requireNonNull(aggregate, "aggregate");
        UUID tenant = Objects.requireNonNull(tenantId.apply(aggregate), "tenantId");
        UUID id = Objects.requireNonNull(aggregateId.apply(aggregate), "aggregateId");
        long currentRevision = revision.applyAsLong(aggregate);
        if (currentRevision < 0) throw new IllegalArgumentException("Aggregate revision cannot be negative");
        String payload = Objects.requireNonNull(codec.encode(aggregate), "encoded payload");
        return transactions.execute(tenant, connection -> {
            String sql = "insert into " + table
                    + " (tenant_id, aggregate_id, revision, payload_schema_version, payload, created_at, updated_at)"
                    + " values (?, ?, ?, ?, cast(? as jsonb), current_timestamp, current_timestamp)"
                    + " on conflict (tenant_id, aggregate_id) do update set"
                    + " revision = excluded.revision, payload_schema_version = excluded.payload_schema_version,"
                    + " payload = excluded.payload, updated_at = current_timestamp"
                    + " where " + table + ".revision = excluded.revision - 1"
                    + " returning revision";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setObject(1, tenant);
                statement.setObject(2, id);
                statement.setLong(3, currentRevision);
                statement.setInt(4, codec.schemaVersion());
                statement.setObject(5, payload, Types.OTHER);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) throw new OptimisticConcurrencyException(aggregateType, id, currentRevision);
                }
            }
            return aggregate;
        });
    }
}
