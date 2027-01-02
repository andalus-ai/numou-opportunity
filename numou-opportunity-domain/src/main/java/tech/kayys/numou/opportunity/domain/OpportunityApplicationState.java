package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Explicit persistence state for a formal opportunity application. */
public record OpportunityApplicationState(OpportunityApplicationId id, UUID tenantId, OpportunityId opportunityId,
        UUID applicantSubjectId, UUID representedOrganizationId, ParticipantCapacity capacity,
        long requirementsVersion, String statement, Instant submittedAt, OpportunityApplication.Status status,
        long revision, List<ParticipationDecision> history) {
    public OpportunityApplicationState {
        Objects.requireNonNull(id); Objects.requireNonNull(tenantId); Objects.requireNonNull(opportunityId);
        Objects.requireNonNull(applicantSubjectId); Objects.requireNonNull(capacity); Objects.requireNonNull(statement);
        Objects.requireNonNull(submittedAt); Objects.requireNonNull(status);
        history = List.copyOf(Objects.requireNonNull(history));
        if (requirementsVersion < 1 || revision < 0 || history.size() != revision) {
            throw new IllegalArgumentException("Invalid application persistence metadata");
        }
    }
}
