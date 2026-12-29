package tech.kayys.numou.opportunity.application;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.opportunity.domain.*;

class EligibilityEvaluationServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-29T06:00:00Z");
    private final UUID tenant = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID applicant = UUID.randomUUID();
    private final UUID reviewer = UUID.randomUUID();

    @Test void startsEvaluationAgainstApplicationPinnedVersion() {
        Opportunity opportunity = Opportunity.draft(OpportunityId.newId(), tenant, owner, null,
                OpportunityType.of("business-formation"), "Seeking co-founder", "",
                OpportunityVisibility.PUBLIC, NOW, NOW.plusSeconds(3600),
                List.of(new OpportunityRequirement("experience", "Relevant experience", true)));
        var application = OpportunityApplication.submit(OpportunityApplicationId.newId(), tenant,
                opportunity.id(), applicant, null, ParticipantCapacity.of("founder"), 1, "I can contribute.", NOW);
        opportunity.reviseRequirements(List.of(new OpportunityRequirement("capital", "Capital contribution", true)),
                NOW.plusSeconds(10), 0);

        var store = new EvaluationStore();
        var service = new EligibilityEvaluationService(
                (t, id) -> t.equals(tenant) && id.equals(application.id()) ? Optional.of(application) : Optional.empty(),
                (t, id) -> t.equals(tenant) && id.equals(opportunity.id()) ? Optional.of(opportunity) : Optional.empty(),
                store, new AllowReviewer());
        EligibilityEvaluation result = service.start(tenant, owner, application.id(), 2, 1);

        assertEquals(1, result.requirementsVersion());
        assertTrue(result.assessments().isEmpty());
        assertEquals(1, store.saved);
    }

    @Test void rejectsCrossTenantApplicationLookup() {
        var service = new EligibilityEvaluationService((t, id) -> Optional.empty(),
                (t, id) -> Optional.empty(), new EvaluationStore(), new AllowReviewer());
        assertThrows(IllegalArgumentException.class,
                () -> service.start(UUID.randomUUID(), owner, OpportunityApplicationId.newId(), 1, 1));
    }

    private static final class EvaluationStore implements EligibilityEvaluationStore {
        private EligibilityEvaluation value;
        int saved;
        @Override public Optional<EligibilityEvaluation> findById(UUID tenantId, UUID id) {
            return value != null && value.tenantId().equals(tenantId) && value.id().equals(id)
                    ? Optional.of(value) : Optional.empty();
        }
        @Override public EligibilityEvaluation save(EligibilityEvaluation evaluation) {
            value = evaluation;
            saved++;
            return evaluation;
        }
    }

    private final class AllowReviewer implements EvaluationAuthorization {
        @Override public boolean mayStartEvaluation(UUID subjectId, OpportunityApplication application) {
            return owner.equals(subjectId);
        }
        @Override public boolean mayReview(UUID subjectId, EligibilityEvaluation evaluation) {
            return reviewer.equals(subjectId);
        }
        @Override public boolean mayClearConflict(UUID subjectId, EligibilityEvaluation evaluation) {
            return owner.equals(subjectId);
        }
    }
}
