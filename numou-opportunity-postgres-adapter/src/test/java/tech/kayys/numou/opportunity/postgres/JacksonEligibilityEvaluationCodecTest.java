package tech.kayys.numou.opportunity.postgres;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.opportunity.domain.*;

class JacksonEligibilityEvaluationCodecTest {
    @Test void roundTripsFinalizedEvaluationAndItsPinnedCriteria() {
        Instant now = Instant.parse("2026-12-29T04:00:00Z");
        UUID tenant = UUID.randomUUID();
        UUID reviewer = UUID.randomUUID();
        OpportunityRequirementSet requirements = new OpportunityRequirementSet(3, now,
                List.of(new OpportunityRequirement("experience", "Relevant experience", true)));
        EligibilityEvaluation value = new EligibilityEvaluation(UUID.randomUUID(), tenant,
                OpportunityApplicationId.newId(), requirements, 1, 1);
        value.assess(new CriterionAssessment("experience", CriterionAssessment.Outcome.MET,
                reviewer, now, "Evidence reviewed", List.of(new EvidenceReference("document", "doc-123", "CV"))), 0);
        value.castVote(reviewer, EligibilityEvaluation.Vote.QUALIFIED, now.plusSeconds(1), "Meets threshold", 1);
        assertEquals(EligibilityEvaluation.Result.QUALIFIED, value.finalizeEvaluation(2));

        AggregateCodec<EligibilityEvaluation> codec = JacksonAggregateCodecs.eligibilityEvaluation();
        EligibilityEvaluation restored = codec.decode(codec.encode(value), codec.schemaVersion());
        assertEquals(value.snapshot(), restored.snapshot());
        assertEquals(EligibilityEvaluation.Result.QUALIFIED, restored.result());
    }

    @Test void rejectsStateWithActiveConflictAndReviewerVote() {
        Instant now = Instant.parse("2026-12-29T04:00:00Z");
        UUID tenant = UUID.randomUUID(), reviewer = UUID.randomUUID();
        EligibilityEvaluationState invalid = new EligibilityEvaluationState(UUID.randomUUID(), tenant,
                OpportunityApplicationId.newId(), 1,
                List.of(new OpportunityRequirement("experience", "Relevant experience", true)), 1, 1,
                java.util.Map.of(), java.util.Map.of(reviewer, new ReviewerConflictDeclaration(reviewer,
                        ReviewerConflictDeclaration.Status.DECLARED, "Related party", now)),
                java.util.Map.of(reviewer, new ReviewerVote(reviewer, EligibilityEvaluation.Vote.QUALIFIED,
                        now, "")), EligibilityEvaluation.Result.OPEN, 2);
        assertThrows(IllegalArgumentException.class, () -> EligibilityEvaluation.reconstitute(invalid));
    }

    @Test void rejectsPersistedResultThatDisagreesWithAssessmentsAndVotes() {
        Instant now = Instant.parse("2026-12-29T04:00:00Z");
        UUID reviewer = UUID.randomUUID();
        EligibilityEvaluation value = new EligibilityEvaluation(UUID.randomUUID(), UUID.randomUUID(),
                OpportunityApplicationId.newId(), new OpportunityRequirementSet(1, now,
                List.of(new OpportunityRequirement("experience", "Relevant experience", true))), 1, 1);
        value.assess(new CriterionAssessment("experience", CriterionAssessment.Outcome.MET,
                reviewer, now, "", List.of()), 0);
        value.castVote(reviewer, EligibilityEvaluation.Vote.QUALIFIED, now.plusSeconds(1), 1);
        value.finalizeEvaluation(2);
        EligibilityEvaluationState valid = value.snapshot();
        EligibilityEvaluationState tampered = new EligibilityEvaluationState(valid.id(), valid.tenantId(),
                valid.applicationId(), valid.requirementsVersion(), valid.requirements(), valid.requiredVotes(),
                valid.approvalsRequired(), valid.assessments(), valid.conflicts(), valid.votes(),
                EligibilityEvaluation.Result.INCONCLUSIVE, valid.revision());
        assertThrows(IllegalArgumentException.class, () -> EligibilityEvaluation.reconstitute(tampered));
    }

}
