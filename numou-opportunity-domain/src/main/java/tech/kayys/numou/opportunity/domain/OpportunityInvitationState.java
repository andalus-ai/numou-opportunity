package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Explicit persistence state for an opportunity invitation. */
public record OpportunityInvitationState(OpportunityInvitationId id, UUID tenantId, OpportunityId opportunityId,
        UUID inviteeSubjectId, UUID inviterSubjectId, ParticipantCapacity proposedCapacity, Instant invitedAt,
        Instant expiresAt, OpportunityInvitation.Status status, long revision, List<ParticipationDecision> history) {
    public OpportunityInvitationState {
        Objects.requireNonNull(id); Objects.requireNonNull(tenantId); Objects.requireNonNull(opportunityId);
        Objects.requireNonNull(inviteeSubjectId); Objects.requireNonNull(inviterSubjectId);
        Objects.requireNonNull(proposedCapacity); Objects.requireNonNull(invitedAt); Objects.requireNonNull(expiresAt);
        Objects.requireNonNull(status);
        history = List.copyOf(Objects.requireNonNull(history));
        if (!expiresAt.isAfter(invitedAt) || revision < 0 || history.size() != revision) {
            throw new IllegalArgumentException("Invalid invitation persistence metadata");
        }
    }
}
