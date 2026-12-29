package tech.kayys.numou.opportunity.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Trusted metadata for one retriable tenant-scoped application command. */
public record CommandEnvelope(
        UUID commandId, UUID tenantId, UUID actorId, String commandType,
        String aggregateType, String aggregateId, String idempotencyKey,
        String payloadFingerprint, long expectedAggregateRevision, Instant occurredAt,
        UUID correlationId, UUID causationId) {
    public CommandEnvelope {
        Objects.requireNonNull(commandId, "commandId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        commandType = required(commandType, "commandType");
        aggregateType = required(aggregateType, "aggregateType");
        aggregateId = required(aggregateId, "aggregateId");
        idempotencyKey = required(idempotencyKey, "idempotencyKey");
        payloadFingerprint = required(payloadFingerprint, "payloadFingerprint");
        if (expectedAggregateRevision < 0) throw new IllegalArgumentException("Expected revision cannot be negative");
    }

    private static String required(String value, String field) {
        Objects.requireNonNull(value, field);
        String normalized = value.strip();
        if (normalized.isBlank()) throw new IllegalArgumentException(field + " is required");
        return normalized;
    }

    public void requireTarget(String expectedType, String expectedId, String expectedCommand) {
        if (!aggregateType.equals(expectedType) || !aggregateId.equals(expectedId)
                || !commandType.equals(expectedCommand)) {
            throw new IllegalArgumentException("Command envelope does not match requested operation target");
        }
    }
}
