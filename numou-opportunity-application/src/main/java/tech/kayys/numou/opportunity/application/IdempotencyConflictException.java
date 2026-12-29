package tech.kayys.numou.opportunity.application;

/** Raised when a tenant reuses an idempotency key for a different command or payload. */
public final class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
