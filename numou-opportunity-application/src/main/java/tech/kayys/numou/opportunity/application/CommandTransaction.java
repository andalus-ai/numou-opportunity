package tech.kayys.numou.opportunity.application;

/**
 * Transaction-scoped append ports. Implementations must persist audit and outbox rows in the same
 * database transaction as aggregate writes performed by enlisted application persistence adapters.
 */
public interface CommandTransaction {
    void appendAudit(AuditRecord record);
    void appendOutbox(OutboxMessage message);
}
