package tech.kayys.numou.opportunity.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.opportunity.domain.ExpressionOfInterest;
import tech.kayys.numou.opportunity.domain.ExpressionOfInterestId;
import tech.kayys.numou.opportunity.domain.Opportunity;
import tech.kayys.numou.opportunity.domain.OpportunityApplication;
import tech.kayys.numou.opportunity.domain.OpportunityApplicationId;
import tech.kayys.numou.opportunity.domain.OpportunityId;
import tech.kayys.numou.opportunity.domain.OpportunityInvitation;
import tech.kayys.numou.opportunity.domain.OpportunityInvitationId;
import tech.kayys.numou.opportunity.domain.OpportunityStatus;
import tech.kayys.numou.opportunity.domain.ParticipantCapacity;

/** Orchestrates participation use cases; identity, authorization and persistence are supplied by ports. */
public final class OpportunityParticipationService {
    private final OpportunityLookup opportunities;
    private final ParticipationStore participations;
    private final ParticipationAuthorization authorization;

    public OpportunityParticipationService(OpportunityLookup opportunities,
            ParticipationStore participations, ParticipationAuthorization authorization) {
        this.opportunities = Objects.requireNonNull(opportunities, "opportunities");
        this.participations = Objects.requireNonNull(participations, "participations");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
    }

    public ExpressionOfInterest expressInterest(UUID tenantId, OpportunityId opportunityId,
            UUID subjectId, ParticipantCapacity capacity, Instant at) {
        Opportunity opportunity = loadOpenOpportunity(tenantId, opportunityId);
        if (!authorization.mayExpressInterest(subjectId, opportunity)) {
            throw new SecurityException("Subject is not authorized to express interest");
        }
        return participations.save(ExpressionOfInterest.create(ExpressionOfInterestId.newId(),
                tenantId, opportunityId, subjectId, capacity, at));
    }

    public OpportunityApplication submitApplication(UUID tenantId, OpportunityId opportunityId,
            UUID applicantSubjectId, UUID representedOrganizationId, ParticipantCapacity capacity,
            long requirementsVersion, String statement, Instant at) {
        Opportunity opportunity = loadOpenOpportunity(tenantId, opportunityId);
        if (!authorization.mayApply(applicantSubjectId, opportunity)) {
            throw new SecurityException("Subject is not authorized to apply");
        }
        if (requirementsVersion != opportunity.requirementsVersion()) {
            throw new IllegalStateException("Application must use the current requirements version");
        }
        opportunity.requirementsAtVersion(requirementsVersion);
        return participations.save(OpportunityApplication.submit(OpportunityApplicationId.newId(),
                tenantId, opportunityId, applicantSubjectId, representedOrganizationId, capacity,
                requirementsVersion, statement, at));
    }

    public OpportunityInvitation invite(UUID tenantId, OpportunityId opportunityId,
            UUID inviterSubjectId, UUID inviteeSubjectId, ParticipantCapacity proposedCapacity,
            Instant at, Instant expiresAt) {
        Opportunity opportunity = loadOpenOpportunity(tenantId, opportunityId);
        if (!authorization.mayInvite(inviterSubjectId, opportunity)) {
            throw new SecurityException("Subject is not authorized to invite participants");
        }
        return participations.save(OpportunityInvitation.issue(OpportunityInvitationId.newId(),
                tenantId, opportunityId, inviteeSubjectId, inviterSubjectId, proposedCapacity, at, expiresAt));
    }

    private Opportunity loadOpenOpportunity(UUID tenantId, OpportunityId opportunityId) {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(opportunityId, "opportunityId");
        Opportunity opportunity = opportunities.findById(tenantId.toString(), opportunityId)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));
        if (!tenantId.equals(opportunity.tenantId())) throw new SecurityException("Tenant context mismatch");
        if (opportunity.status() != OpportunityStatus.RECEIVING_INTEREST) {
            throw new IllegalStateException("Opportunity is not accepting participation");
        }
        return opportunity;
    }
}
