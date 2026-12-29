package tech.kayys.numou.opportunity.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Minimal immutable audit metadata. Sensitive rationale and evidence content must not be copied here. */
public record AuditRecord(
        UUID auditId, UUID commandId, UUID tenantId, UUID actorId,
        String aggregateType, String aggregateId, String action,
        long revisionBefore, long revisionAfter, Instant occurredAt) {
    public AuditRecord {
        Objects.requireNonNull(auditId, "auditId");
        Objects.requireNonNull(commandId, "commandId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        aggregateType = required(aggregateType);
        aggregateId = required(aggregateId);
        action = required(action);
        if (revisionBefore < 0 || revisionAfter < revisionBefore) {
            throw new IllegalArgumentException("Invalid audit revision range");
        }
    }
    private static String required(String value) {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) throw new IllegalArgumentException("Audit field is required");
        return value.strip();
    }
}
