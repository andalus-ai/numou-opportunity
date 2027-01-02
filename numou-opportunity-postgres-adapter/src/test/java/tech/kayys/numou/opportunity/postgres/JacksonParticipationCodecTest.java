package tech.kayys.numou.opportunity.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.opportunity.domain.*;

class JacksonParticipationCodecTest {
    private static final Instant NOW = Instant.parse("2026-12-29T04:00:00Z");

    @Test void roundTripsExpressionOfInterestAndItsDecisionHistory() {
        UUID tenant = UUID.randomUUID(), subject = UUID.randomUUID();
        OpportunityId opportunityId = OpportunityId.newId();
        ExpressionOfInterest value = ExpressionOfInterest.create(ExpressionOfInterestId.newId(), tenant,
                opportunityId, subject, ParticipantCapacity.of("investor"), NOW);
        value.transitionTo(ExpressionOfInterest.Status.WITHDRAWN, subject, NOW.plusSeconds(1), "Changed plans", 0);
        AggregateCodec<ExpressionOfInterest> codec = JacksonAggregateCodecs.expressionOfInterest();
        assertEquals(value.snapshot(), codec.decode(codec.encode(value), codec.schemaVersion()).snapshot());
    }

    @Test void roundTripsApplicationAndItsPinnedRequirementVersion() {
        UUID tenant = UUID.randomUUID(), subject = UUID.randomUUID();
        OpportunityApplication value = OpportunityApplication.submit(OpportunityApplicationId.newId(), tenant,
                OpportunityId.newId(), subject, null, ParticipantCapacity.of("operator"), 4,
                "I can operate this venture", NOW);
        value.transitionTo(OpportunityApplication.Status.UNDER_REVIEW, subject, NOW.plusSeconds(1), "Review started", 0);
        value.transitionTo(OpportunityApplication.Status.SHORTLISTED, subject, NOW.plusSeconds(2), "Qualified", 1);
        AggregateCodec<OpportunityApplication> codec = JacksonAggregateCodecs.application();
        assertEquals(value.snapshot(), codec.decode(codec.encode(value), codec.schemaVersion()).snapshot());
    }

    @Test void roundTripsInvitationAndAcceptance() {
        UUID tenant = UUID.randomUUID(), invitee = UUID.randomUUID(), inviter = UUID.randomUUID();
        OpportunityInvitation value = OpportunityInvitation.issue(OpportunityInvitationId.newId(), tenant,
                OpportunityId.newId(), invitee, inviter, ParticipantCapacity.of("advisor"),
                NOW, NOW.plusSeconds(3600));
        value.respond(OpportunityInvitation.Status.ACCEPTED, invitee, NOW.plusSeconds(1), "Accepted", 0);
        AggregateCodec<OpportunityInvitation> codec = JacksonAggregateCodecs.invitation();
        assertEquals(value.snapshot(), codec.decode(codec.encode(value), codec.schemaVersion()).snapshot());
    }
}
