package tech.kayys.numou.opportunity.domain;

import java.util.Objects;
import java.util.UUID;

public record OpportunityInvitationId(UUID value) {
    public OpportunityInvitationId { Objects.requireNonNull(value, "value"); }
    public static OpportunityInvitationId newId() { return new OpportunityInvitationId(UUID.randomUUID()); }
}
