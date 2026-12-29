package tech.kayys.numou.opportunity.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ParticipationTest {
    private static final Instant NOW = Instant.parse("2026-12-29T04:00:00Z");
    private final UUID tenant = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID applicant = UUID.randomUUID();

    private OpportunityId opportunityId() { return OpportunityId.newId(); }

    @Test void applicationPinsRequirementsAndRecordsDecisionHistory() {
        var application = OpportunityApplication.submit(OpportunityApplicationId.newId(), tenant,
                opportunityId(), applicant, null, ParticipantCapacity.of("operating-partner"),
                3, "I can lead operations.", NOW);
        assertEquals(3, application.requirementsVersion());
        application.transitionTo(OpportunityApplication.Status.UNDER_REVIEW, owner, NOW.plusSeconds(1), "Initial review", 0);
        application.transitionTo(OpportunityApplication.Status.SHORTLISTED, owner, NOW.plusSeconds(2), "Meets initial criteria", 1);
        assertEquals(2, application.revision());
        assertEquals(2, application.history().size());
    }

    @Test void applicationCannotTransitionAfterTerminalDecision() {
        var application = OpportunityApplication.submit(OpportunityApplicationId.newId(), tenant,
                opportunityId(), applicant, null, ParticipantCapacity.of("investor"),
                1, "Interested in evaluating.", NOW);
        application.transitionTo(OpportunityApplication.Status.REJECTED, owner, NOW.plusSeconds(1), "Not eligible", 0);
        assertThrows(IllegalStateException.class, () -> application.transitionTo(
                OpportunityApplication.Status.ACCEPTED, owner, NOW.plusSeconds(2), "", 1));
    }

    @Test void invitationEnforcesInviteeAndExpiry() {
        UUID invitee = UUID.randomUUID();
        var invitation = OpportunityInvitation.issue(OpportunityInvitationId.newId(), tenant,
                opportunityId(), invitee, owner, ParticipantCapacity.of("advisor"),
                NOW, NOW.plusSeconds(60));
        assertThrows(IllegalArgumentException.class, () -> invitation.respond(
                OpportunityInvitation.Status.ACCEPTED, owner, NOW.plusSeconds(1), "", 0));
        invitation.respond(OpportunityInvitation.Status.ACCEPTED, invitee, NOW.plusSeconds(59), "", 0);
        assertEquals(OpportunityInvitation.Status.ACCEPTED, invitation.status());
    }

    @Test void expiredInvitationCannotBeAccepted() {
        UUID invitee = UUID.randomUUID();
        var invitation = OpportunityInvitation.issue(OpportunityInvitationId.newId(), tenant,
                opportunityId(), invitee, owner, ParticipantCapacity.of("founder"),
                NOW, NOW.plusSeconds(60));
        assertThrows(IllegalStateException.class, () -> invitation.respond(
                OpportunityInvitation.Status.ACCEPTED, invitee, NOW.plusSeconds(60), "", 0));
    }

    @Test void expressionOfInterestIsDistinctAndCanBeWithdrawn() {
        var interest = ExpressionOfInterest.create(ExpressionOfInterestId.newId(), tenant,
                opportunityId(), applicant, ParticipantCapacity.of("specialist"), NOW);
        interest.transitionTo(ExpressionOfInterest.Status.WITHDRAWN, applicant, NOW.plusSeconds(5), "Changed plans", 0);
        assertEquals(ExpressionOfInterest.Status.WITHDRAWN, interest.status());
    }

    @Test void participantCapacityIsNormalizedAndValidated() {
        assertEquals("operating-partner", ParticipantCapacity.of(" Operating-Partner ").code());
        assertThrows(IllegalArgumentException.class, () -> ParticipantCapacity.of("x"));
    }
}
