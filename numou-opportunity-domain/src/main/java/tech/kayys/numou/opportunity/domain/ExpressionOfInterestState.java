package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Explicit persistence state for an expression of interest. */
public record ExpressionOfInterestState(ExpressionOfInterestId id, UUID tenantId, OpportunityId opportunityId,
        UUID subjectId, ParticipantCapacity capacity, Instant expressedAt, ExpressionOfInterest.Status status,
        long revision, List<ParticipationDecision> history) {
    public ExpressionOfInterestState {
        Objects.requireNonNull(id); Objects.requireNonNull(tenantId); Objects.requireNonNull(opportunityId);
        Objects.requireNonNull(subjectId); Objects.requireNonNull(capacity); Objects.requireNonNull(expressedAt);
        Objects.requireNonNull(status);
        history = List.copyOf(Objects.requireNonNull(history));
        if (revision < 0 || history.size() != revision) throw new IllegalArgumentException("Invalid expression history revision");
    }
}
