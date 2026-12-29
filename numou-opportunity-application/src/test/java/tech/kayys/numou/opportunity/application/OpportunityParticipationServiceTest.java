package tech.kayys.numou.opportunity.application;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.opportunity.domain.*;

class OpportunityParticipationServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-29T04:00:00Z");
    private final UUID tenant = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID applicant = UUID.randomUUID();

    private Opportunity openOpportunity() {
        Opportunity opportunity = Opportunity.draft(OpportunityId.newId(), tenant, owner, null,
                OpportunityType.of("business-formation"), "Seeking an operating partner", "",
                OpportunityVisibility.PUBLIC, NOW, NOW.plusSeconds(86_400), java.util.List.of());
        opportunity.transitionTo(OpportunityStatus.SUBMITTED_FOR_REVIEW, owner, NOW.plusSeconds(1), "", 0);
        opportunity.transitionTo(OpportunityStatus.APPROVED_FOR_PUBLICATION, owner, NOW.plusSeconds(2), "", 1);
        opportunity.transitionTo(OpportunityStatus.PUBLISHED, owner, NOW.plusSeconds(3), "", 2);
        opportunity.transitionTo(OpportunityStatus.RECEIVING_INTEREST, owner, NOW.plusSeconds(4), "", 3);
        return opportunity;
    }

    @Test void submitsApplicationAgainstCurrentRequirementsVersion() {
        Opportunity opportunity = openOpportunity();
        var store = new InMemoryStore();
        var service = new OpportunityParticipationService((t, id) -> t.equals(tenant) && id.equals(opportunity.id())
                ? Optional.of(opportunity) : Optional.empty(), store, new AllowAll());
        var result = service.submitApplication(tenant, opportunity.id(), applicant, null,
                ParticipantCapacity.of("founder"), 1, "I will lead product.", NOW.plusSeconds(5));
        assertEquals(opportunity.id(), result.opportunityId());
        assertEquals(1, result.requirementsVersion());
        assertEquals(1, store.applications);
    }

    @Test void rejectsStaleRequirementsVersion() {
        Opportunity opportunity = openOpportunity();
        opportunity.reviseRequirements(java.util.List.of(
                new OpportunityRequirement("experience", "Five years experience", true)),
                NOW.plusSeconds(5), opportunity.revision());
        var store = new InMemoryStore();
        var service = new OpportunityParticipationService((t, id) -> Optional.of(opportunity),
                store, new AllowAll());
        assertThrows(IllegalStateException.class, () -> service.submitApplication(tenant,
                opportunity.id(), applicant, null, ParticipantCapacity.of("founder"),
                1, "Statement", NOW.plusSeconds(6)));
        assertEquals(0, store.applications);
    }

    @Test void rejectsCrossTenantLookup() {
        Opportunity opportunity = openOpportunity();
        var service = new OpportunityParticipationService((t, id) -> Optional.of(opportunity),
                new InMemoryStore(), new AllowAll());
        assertThrows(SecurityException.class, () -> service.expressInterest(UUID.randomUUID(),
                opportunity.id(), applicant, ParticipantCapacity.of("advisor"), NOW.plusSeconds(5)));
    }

    private static final class InMemoryStore implements ParticipationStore {
        int applications;
        @Override public ExpressionOfInterest save(ExpressionOfInterest value) { return value; }
        @Override public OpportunityApplication save(OpportunityApplication value) { applications++; return value; }
        @Override public OpportunityInvitation save(OpportunityInvitation value) { return value; }
    }

    private static final class AllowAll implements ParticipationAuthorization {
        @Override public boolean mayExpressInterest(UUID subject, Opportunity opportunity) { return true; }
        @Override public boolean mayApply(UUID subject, Opportunity opportunity) { return true; }
        @Override public boolean mayInvite(UUID subject, Opportunity opportunity) { return true; }
    }
}
