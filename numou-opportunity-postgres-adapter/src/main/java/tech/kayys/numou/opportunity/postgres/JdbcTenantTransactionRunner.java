package tech.kayys.numou.opportunity.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;
import java.util.UUID;
import javax.sql.DataSource;

/**
 * Establishes PostgreSQL RLS scope before application SQL. Nested calls on the same thread and
 * tenant join the existing transaction; cross-tenant nesting is rejected.
 */
public final class JdbcTenantTransactionRunner {
    private final DataSource dataSource;
    public JdbcTenantTransactionRunner(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }
    public <T> T execute(UUID tenantId, SqlWork<T> work) {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(work, "work");
        JdbcTransactionContext.Scope current = JdbcTransactionContext.current();
        if (current != null) {
            if (!current.tenantId().equals(tenantId))
                throw new SecurityException("A transaction cannot cross tenant boundaries");
            try { return work.apply(current.connection()); }
            catch (RuntimeException failure) { throw failure; }
            catch (Exception failure) { throw new JdbcPersistenceException("Joined tenant transaction failed", failure); }
        }
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            JdbcTransactionContext.bind(new JdbcTransactionContext.Scope(tenantId, connection));
            try {
                try (PreparedStatement scope = connection.prepareStatement(
                        "select set_config('numou.tenant_id', ?, true)")) {
                    scope.setString(1, tenantId.toString());
                    scope.execute();
                }
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (Exception failure) {
                try { connection.rollback(); } catch (SQLException rollback) { failure.addSuppressed(rollback); }
                if (failure instanceof RuntimeException runtime) throw runtime;
                throw new JdbcPersistenceException("Tenant transaction failed", failure);
            } finally {
                JdbcTransactionContext.clear();
            }
        } catch (SQLException failure) {
            throw new JdbcPersistenceException("Unable to acquire tenant transaction", failure);
        }
    }
    @FunctionalInterface public interface SqlWork<T> { T apply(Connection connection) throws Exception; }
}