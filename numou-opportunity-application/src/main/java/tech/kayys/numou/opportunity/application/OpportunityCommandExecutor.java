package tech.kayys.numou.opportunity.application;

/**
 * Atomic idempotent command boundary.
 *
 * Implementations must serialize concurrent executions for (tenantId, idempotencyKey), reject a
 * reused key with a different payload fingerprint, and atomically commit the aggregate writes made
 * by enlisted repositories, audit rows, outbox rows, and the command receipt. Failed work commits
 * none of those records. A retry with the same key/fingerprint returns the stored result without
 * executing work again. Aggregate revision checks remain enforced by the domain and storage adapter.
 */
public interface OpportunityCommandExecutor {
    <T> CommandResult<T> execute(CommandEnvelope envelope, Class<T> resultType, CommandWork<T> work);
}
