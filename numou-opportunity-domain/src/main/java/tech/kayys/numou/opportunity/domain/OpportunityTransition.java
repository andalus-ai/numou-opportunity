package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Append-only lifecycle decision metadata. */
public record OpportunityTransition(
        OpportunityStatus from,
        OpportunityStatus to,
        UUID actorSubjectId,
        Instant occurredAt,
        String reason,
        long revision) {
    public OpportunityTransition {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(actorSubjectId, "actorSubjectId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        reason = reason == null ? "" : reason.strip();
        if (revision < 1) throw new IllegalArgumentException("Transition revision must be positive");
    }
}
