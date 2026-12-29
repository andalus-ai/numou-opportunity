package tech.kayys.numou.opportunity.application;

/**
 * Atomic idempotent command boundary.
 *
 * Implementations must serialize concurrent executions for (tenantId, idempotencyKey), reject a
 * reused key with a different command type, aggregate target, result type or payload fingerprint,
 * and atomically commit aggregate writes made by enlisted repositories, audit rows, outbox rows,
 * and the command receipt. Failed work commits none of those records. A retry with the same key and
 * fingerprint returns the stored result without executing work again. Aggregate revision checks
 * remain enforced by the domain and storage adapter. Tenant and actor values must originate from
 * trusted request context, never untrusted command payload fields.
 */
public interface OpportunityCommandExecutor {
    <T> CommandResult<T> execute(CommandEnvelope envelope, Class<T> resultType, CommandWork<T> work);
}
