package tech.kayys.numou.opportunity.postgres;

import java.sql.Connection;
import java.util.UUID;

/** Explicitly scoped, thread-bound JDBC transaction for synchronous application command execution. */
final class JdbcTransactionContext {
    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();
    record Scope(UUID tenantId, Connection connection) { }
    static Scope current() { return CURRENT.get(); }
    static void bind(Scope scope) {
        if (CURRENT.get() != null) throw new IllegalStateException("A JDBC transaction is already bound");
        CURRENT.set(scope);
    }
    static void clear() { CURRENT.remove(); }
    private JdbcTransactionContext() { }
}