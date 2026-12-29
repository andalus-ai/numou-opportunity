package tech.kayys.numou.opportunity.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EligibilityEvaluationTest {
    private static final Instant NOW = Instant.parse("2026-12-29T05:00:00Z");
    private final UUID tenant = UUID.randomUUID();
    private final UUID reviewerA = UUID.randomUUID();
    private final UUID reviewerB = UUID.randomUUID();
    private final UUID reviewerC = UUID.randomUUID();
    private final OpportunityRequirementSet requirements = new OpportunityRequirementSet(4, NOW, List.of(
            new OpportunityRequirement("experience", "Relevant experience", true),
            new OpportunityRequirement("availability", "Available to contribute", false)));

    private EligibilityEvaluation evaluation() {
        return new EligibilityEvaluation(UUID.randomUUID(), tenant, OpportunityApplicationId.newId(),
                requirements, 3, 2);
    }

    private CriterionAssessment assessment(String code, CriterionAssessment.Outcome outcome, UUID reviewer) {
        return new CriterionAssessment(code, outcome, reviewer, NOW, "Reviewed against submitted evidence",
                List.of(new EvidenceReference("numou-document", "doc:123", "Supporting document")));
    }

    @Test void evaluationPinsVersionAndRequiresEveryCriterion() {
        var evaluation = evaluation();
        assertEquals(4, evaluation.requirementsVersion());
        evaluation.assess(assessment("experience", CriterionAssessment.Outcome.MET, reviewerA), 0);
        evaluation.castVote(reviewerA, EligibilityEvaluation.Vote.QUALIFIED, NOW, 1);
        evaluation.castVote(reviewerB, EligibilityEvaluation.Vote.QUALIFIED, NOW, 2);
        evaluation.castVote(reviewerC, EligibilityEvaluation.Vote.QUALIFIED, NOW, 3);
        assertThrows(IllegalStateException.class, () -> evaluation.finalizeEvaluation(4));
    }

    @Test void qualifiedRequiresThresholdAndDoesNotAcceptApplication() {
        var evaluation = evaluation();
        evaluation.assess(assessment("experience", CriterionAssessment.Outcome.MET, reviewerA), 0);
        evaluation.assess(assessment("availability", CriterionAssessment.Outcome.MET, reviewerB), 1);
        evaluation.castVote(reviewerA, EligibilityEvaluation.Vote.QUALIFIED, NOW, 2);
        evaluation.castVote(reviewerB, EligibilityEvaluation.Vote.QUALIFIED, NOW, 3);
        evaluation.castVote(reviewerC, EligibilityEvaluation.Vote.NOT_QUALIFIED, NOW, 4);
        assertEquals(EligibilityEvaluation.Result.QUALIFIED, evaluation.finalizeEvaluation(5));
        assertNotEquals("ACCEPTED", evaluation.result().name());
    }

    @Test void mandatoryFailurePreventsQualification() {
        var evaluation = evaluation();
        evaluation.assess(assessment("experience", CriterionAssessment.Outcome.NOT_MET, reviewerA), 0);
        evaluation.assess(assessment("availability", CriterionAssessment.Outcome.MET, reviewerB), 1);
        evaluation.castVote(reviewerA, EligibilityEvaluation.Vote.QUALIFIED, NOW, 2);
        evaluation.castVote(reviewerB, EligibilityEvaluation.Vote.QUALIFIED, NOW, 3);
        evaluation.castVote(reviewerC, EligibilityEvaluation.Vote.QUALIFIED, NOW, 4);
        assertEquals(EligibilityEvaluation.Result.NOT_QUALIFIED, evaluation.finalizeEvaluation(5));
    }

    @Test void conflictedReviewerCannotAssessOrVote() {
        var evaluation = evaluation();
        evaluation.declareConflict(new ReviewerConflictDeclaration(reviewerA,
                ReviewerConflictDeclaration.Status.DECLARED, "Family relationship", NOW), 0);
        assertThrows(IllegalStateException.class, () -> evaluation.assess(
                assessment("experience", CriterionAssessment.Outcome.MET, reviewerA), 1));
        assertThrows(IllegalStateException.class, () -> evaluation.castVote(
                reviewerA, EligibilityEvaluation.Vote.QUALIFIED, NOW, 1));
    }

    @Test void duplicateVotesAndStaleRevisionsAreRejected() {
        var evaluation = evaluation();
        evaluation.castVote(reviewerA, EligibilityEvaluation.Vote.QUALIFIED, NOW, 0);
        assertThrows(IllegalStateException.class, () -> evaluation.castVote(
                reviewerA, EligibilityEvaluation.Vote.QUALIFIED, NOW, 1));
        assertThrows(IllegalStateException.class, () -> evaluation.castVote(
                reviewerB, EligibilityEvaluation.Vote.QUALIFIED, NOW, 0));
    }

    @Test void conflictCannotBeClearedWithoutPriorDeclaration() {
        var evaluation = evaluation();
        assertThrows(IllegalStateException.class, () -> evaluation.declareConflict(
                new ReviewerConflictDeclaration(reviewerA,
                        ReviewerConflictDeclaration.Status.CLEARED_BY_AUTHORIZED_REVIEW, "Reviewed", NOW), 0));
    }

    @Test void assessmentCannotReferenceUnpinnedCriterion() {
        var evaluation = evaluation();
        assertThrows(IllegalArgumentException.class, () -> evaluation.assess(
                assessment("new-requirement", CriterionAssessment.Outcome.MET, reviewerA), 0));
    }
}
