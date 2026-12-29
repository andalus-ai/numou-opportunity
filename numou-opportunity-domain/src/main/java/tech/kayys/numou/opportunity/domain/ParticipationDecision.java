package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Auditable state change for an application, expression of interest or invitation. */
public record ParticipationDecision(
        String from, String to, UUID actorSubjectId, Instant occurredAt, String rationale, long revision) {
    public ParticipationDecision {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(actorSubjectId, "actorSubjectId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        rationale = rationale == null ? "" : rationale.strip();
        if (revision < 1) throw new IllegalArgumentException("Revision must be positive");
    }
}
