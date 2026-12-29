package tech.kayys.numou.opportunity.postgres;

public final class OptimisticConcurrencyException extends RuntimeException {
    public OptimisticConcurrencyException(String aggregateType, java.util.UUID aggregateId, long revision) {
        super("Concurrent or duplicate write for " + aggregateType + " " + aggregateId
                + " at revision " + revision);
    }
}
