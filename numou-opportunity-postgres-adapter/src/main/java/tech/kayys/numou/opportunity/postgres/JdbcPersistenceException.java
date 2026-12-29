package tech.kayys.numou.opportunity.postgres;
public final class JdbcPersistenceException extends RuntimeException {
    public JdbcPersistenceException(String message, Throwable cause) { super(message, cause); }
}