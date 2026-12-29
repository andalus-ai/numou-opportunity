package tech.kayys.numou.opportunity.postgres;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

class JdbcTenantTransactionRunnerTest {
    @Test void nestedSameTenantWorkJoinsSingleConnectionAndCommit() {
        Fixture fixture = new Fixture();
        var runner = new JdbcTenantTransactionRunner(fixture.dataSource());
        UUID tenant = UUID.randomUUID();
        String result = runner.execute(tenant, outer -> runner.execute(tenant, inner -> {
            assertSame(outer, inner);
            return "joined";
        }));
        assertEquals("joined", result);
        assertEquals(1, fixture.connections.get());
        assertEquals(1, fixture.commits.get());
        assertEquals(0, fixture.rollbacks.get());
    }

    @Test void rejectsCrossTenantNestedWorkAndRollsBackOuterTransaction() {
        Fixture fixture = new Fixture();
        var runner = new JdbcTenantTransactionRunner(fixture.dataSource());
        UUID tenant = UUID.randomUUID();
        assertThrows(SecurityException.class, () -> runner.execute(tenant,
                connection -> runner.execute(UUID.randomUUID(), nested -> "invalid")));
        assertEquals(1, fixture.rollbacks.get());
        assertEquals(0, fixture.commits.get());
    }

    @Test void failedWorkRollsBackAndClearsTransactionContext() {
        Fixture fixture = new Fixture();
        var runner = new JdbcTenantTransactionRunner(fixture.dataSource());
        UUID tenant = UUID.randomUUID();
        assertThrows(IllegalStateException.class, () -> runner.execute(tenant,
                connection -> { throw new IllegalStateException("failure"); }));
        assertEquals(1, fixture.rollbacks.get());
        assertNull(JdbcTransactionContext.current());
        assertEquals("recovered", runner.execute(tenant, connection -> "recovered"));
        assertEquals(1, fixture.commits.get());
    }

    private static final class Fixture {
        final AtomicInteger connections = new AtomicInteger();
        final AtomicInteger commits = new AtomicInteger();
        final AtomicInteger rollbacks = new AtomicInteger();
        DataSource dataSource() {
            return (DataSource) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{DataSource.class}, (proxy, method, args) -> {
                        if (method.getName().equals("getConnection")) {
                            connections.incrementAndGet();
                            return connection();
                        }
                        if (method.getName().equals("isWrapperFor")) return false;
                        if (method.getName().equals("unwrap")) throw new UnsupportedOperationException();
                        return defaultValue(method.getReturnType());
                    });
        }
        Connection connection() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                        return switch (method.getName()) {
                            case "prepareStatement" -> statement();
                            case "commit" -> { commits.incrementAndGet(); yield null; }
                            case "rollback" -> { rollbacks.incrementAndGet(); yield null; }
                            case "isClosed" -> false;
                            case "getAutoCommit" -> false;
                            default -> defaultValue(method.getReturnType());
                        };
                    });
        }
        PreparedStatement statement() {
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{PreparedStatement.class}, (proxy, method, args) -> {
                        if (method.getName().equals("execute")) return true;
                        if (method.getName().equals("executeUpdate")) return 1;
                        return defaultValue(method.getReturnType());
                    });
        }
        static Object defaultValue(Class<?> type) {
            if (!type.isPrimitive() || type == void.class) return null;
            if (type == boolean.class) return false;
            if (type == int.class) return 0;
            if (type == long.class) return 0L;
            if (type == double.class) return 0D;
            if (type == float.class) return 0F;
            if (type == short.class) return (short) 0;
            if (type == byte.class) return (byte) 0;
            if (type == char.class) return (char) 0;
            return null;
        }
    }
}