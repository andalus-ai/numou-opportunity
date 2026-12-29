package tech.kayys.numou.opportunity.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.opportunity.domain.CriterionAssessment;
import tech.kayys.numou.opportunity.domain.EligibilityEvaluation;
import tech.kayys.numou.opportunity.domain.Opportunity;
import tech.kayys.numou.opportunity.domain.OpportunityApplication;
import tech.kayys.numou.opportunity.domain.ReviewerConflictDeclaration;

public final class EligibilityEvaluationService {
    private final OpportunityApplicationLookup applications;
    private final OpportunityLookup opportunities;
    private final EligibilityEvaluationStore evaluations;
    private final EvaluationAuthorization authorization;

    public EligibilityEvaluationService(OpportunityApplicationLookup applications, OpportunityLookup opportunities,
            EligibilityEvaluationStore evaluations, EvaluationAuthorization authorization) {
        this.applications = Objects.requireNonNull(applications, "applications");
        this.opportunities = Objects.requireNonNull(opportunities, "opportunities");
        this.evaluations = Objects.requireNonNull(evaluations, "evaluations");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
    }

    public EligibilityEvaluation start(UUID tenantId, UUID actorId,
            tech.kayys.numou.opportunity.domain.OpportunityApplicationId applicationId,
            int requiredVotes, int approvalsRequired) {
        OpportunityApplication application = applications.findById(tenantId, applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        if (!tenantId.equals(application.tenantId())) throw new SecurityException("Tenant context mismatch");
        if (!authorization.mayStartEvaluation(actorId, application)) {
            throw new SecurityException("Subject is not authorized to start eligibility evaluation");
        }
        Opportunity opportunity = opportunities.findById(tenantId, application.opportunityId())
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));
        if (!tenantId.equals(opportunity.tenantId())) throw new SecurityException("Tenant context mismatch");
        var snapshot = opportunity.requirementsAtVersion(application.requirementsVersion());
        if (snapshot.version() != application.requirementsVersion()) {
            throw new IllegalStateException("Evaluation must use the application's pinned requirements version");
        }
        return evaluations.save(new EligibilityEvaluation(UUID.randomUUID(), tenantId, applicationId,
                snapshot, requiredVotes, approvalsRequired));
    }

    public EligibilityEvaluation assess(UUID tenantId, UUID evaluationId, UUID reviewerId,
            CriterionAssessment assessment, long expectedRevision) {
        EligibilityEvaluation evaluation = load(tenantId, evaluationId);
        requireReviewer(reviewerId, evaluation);
        if (!reviewerId.equals(assessment.reviewerSubjectId())) throw new SecurityException("Assessment reviewer does not match actor");
        evaluation.assess(assessment, expectedRevision);
        return evaluations.save(evaluation);
    }

    public EligibilityEvaluation declareConflict(UUID tenantId, UUID evaluationId, UUID reviewerId,
            String rationale, Instant at, long expectedRevision) {
        EligibilityEvaluation evaluation = load(tenantId, evaluationId);
        requireReviewer(reviewerId, evaluation);
        evaluation.declareConflict(new ReviewerConflictDeclaration(reviewerId,
                ReviewerConflictDeclaration.Status.DECLARED, rationale, at), expectedRevision);
        return evaluations.save(evaluation);
    }

    public EligibilityEvaluation clearConflict(UUID tenantId, UUID evaluationId, UUID actorId,
            UUID reviewerId, Instant at, long expectedRevision) {
        EligibilityEvaluation evaluation = load(tenantId, evaluationId);
        if (!authorization.mayClearConflict(actorId, evaluation)) {
            throw new SecurityException("Subject cannot clear reviewer conflict");
        }
        evaluation.declareConflict(new ReviewerConflictDeclaration(reviewerId,
                ReviewerConflictDeclaration.Status.CLEARED_BY_AUTHORIZED_REVIEW, "Cleared by authorized review", at),
                expectedRevision);
        return evaluations.save(evaluation);
    }

    public EligibilityEvaluation vote(UUID tenantId, UUID evaluationId, UUID reviewerId,
            EligibilityEvaluation.Vote vote, Instant at, String rationale, long expectedRevision) {
        EligibilityEvaluation evaluation = load(tenantId, evaluationId);
        requireReviewer(reviewerId, evaluation);
        evaluation.castVote(reviewerId, vote, at, rationale, expectedRevision);
        return evaluations.save(evaluation);
    }

    public EligibilityEvaluation finalizeEvaluation(UUID tenantId, UUID evaluationId, UUID actorId,
            long expectedRevision) {
        EligibilityEvaluation evaluation = load(tenantId, evaluationId);
        requireReviewer(actorId, evaluation);
        evaluation.finalizeEvaluation(expectedRevision);
        return evaluations.save(evaluation);
    }

    private EligibilityEvaluation load(UUID tenantId, UUID evaluationId) {
        Objects.requireNonNull(tenantId, "tenantId");
        return evaluations.findById(tenantId, evaluationId)
                .orElseThrow(() -> new IllegalArgumentException("Eligibility evaluation not found"));
    }

    private void requireReviewer(UUID subjectId, EligibilityEvaluation evaluation) {
        if (!authorization.mayReview(subjectId, evaluation)) {
            throw new SecurityException("Subject is not authorized to review this evaluation");
        }
    }
}
