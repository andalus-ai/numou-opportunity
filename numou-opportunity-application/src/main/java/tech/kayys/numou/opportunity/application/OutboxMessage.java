package tech.kayys.numou.opportunity.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Versioned integration event envelope. Payload contains references/minimal facts, never private evidence. */
public record OutboxMessage(
        UUID eventId, UUID commandId, UUID tenantId, String aggregateType, String aggregateId,
        String eventType, int schemaVersion, String payload,
        UUID correlationId, UUID causationId, Instant occurredAt) {
    public OutboxMessage {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(commandId, "commandId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        aggregateType = required(aggregateType);
        aggregateId = required(aggregateId);
        eventType = required(eventType);
        payload = required(payload);
        if (schemaVersion < 1) throw new IllegalArgumentException("Schema version must be positive");
    }
    private static String required(String value) {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) throw new IllegalArgumentException("Outbox field is required");
        return value.strip();
    }
}
