package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Tenant-scoped, revisioned eligibility review pinned to an application and immutable requirements snapshot.
 * Qualification is an eligibility result only; it never accepts an application or creates a downstream deal.
 */
public final class EligibilityEvaluation {
    public enum Vote { QUALIFIED, NOT_QUALIFIED }
    public enum Result { OPEN, QUALIFIED, NOT_QUALIFIED, INCONCLUSIVE }

    private final UUID id;
    private final UUID tenantId;
    private final OpportunityApplicationId applicationId;
    private final long requirementsVersion;
    private final List<OpportunityRequirement> requirements;
    private final int requiredVotes;
    private final int approvalsRequired;
    private final Map<String, List<CriterionAssessment>> assessments = new HashMap<>();
    private final Map<UUID, ReviewerConflictDeclaration> conflicts = new HashMap<>();
    private final Map<UUID, ReviewerVote> votes = new HashMap<>();
    private Result result = Result.OPEN;
    private long revision;

    public EligibilityEvaluation(UUID id, UUID tenantId, OpportunityApplicationId applicationId,
            OpportunityRequirementSet requirementSet, int requiredVotes, int approvalsRequired) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.applicationId = Objects.requireNonNull(applicationId, "applicationId");
        Objects.requireNonNull(requirementSet, "requirementSet");
        if (requiredVotes < 1 || approvalsRequired < 1 || approvalsRequired > requiredVotes) {
            throw new IllegalArgumentException("Invalid reviewer approval threshold");
        }
        this.requirementsVersion = requirementSet.version();
        this.requirements = List.copyOf(requirementSet.requirements());
        if (requirements.isEmpty()) throw new IllegalArgumentException("Evaluation requires at least one criterion");
        this.requiredVotes = requiredVotes;
        this.approvalsRequired = approvalsRequired;
    }

    public void assess(CriterionAssessment assessment, long expectedRevision) {
        assertOpenAndRevision(expectedRevision);
        Objects.requireNonNull(assessment, "assessment");
        if (conflicted(assessment.reviewerSubjectId())) throw new IllegalStateException("Conflicted reviewer cannot assess");
        if (requirements.stream().noneMatch(r -> r.code().equals(assessment.criterionCode()))) {
            throw new IllegalArgumentException("Assessment references a criterion outside the pinned requirement set");
        }
        assessments.computeIfAbsent(assessment.criterionCode(), ignored -> new ArrayList<>()).add(assessment);
        revision++;
    }

    public void declareConflict(ReviewerConflictDeclaration declaration, long expectedRevision) {
        assertOpenAndRevision(expectedRevision);
        Objects.requireNonNull(declaration, "declaration");
        ReviewerConflictDeclaration existing = conflicts.get(declaration.reviewerSubjectId());
        if (declaration.status() == ReviewerConflictDeclaration.Status.CLEARED_BY_AUTHORIZED_REVIEW
                && (existing == null || existing.status() != ReviewerConflictDeclaration.Status.DECLARED)) {
            throw new IllegalStateException("No active conflict exists to clear");
        }
        if (existing != null && existing.status() == ReviewerConflictDeclaration.Status.DECLARED
                && declaration.status() == ReviewerConflictDeclaration.Status.DECLARED) {
            throw new IllegalStateException("Active conflict is already declared");
        }
        conflicts.put(declaration.reviewerSubjectId(), declaration);
        if (declaration.status() == ReviewerConflictDeclaration.Status.DECLARED) {
            votes.remove(declaration.reviewerSubjectId());
            assessments.values().forEach(items ->
                    items.removeIf(item -> item.reviewerSubjectId().equals(declaration.reviewerSubjectId())));
            assessments.values().removeIf(List::isEmpty);
        }
        revision++;
    }

    public void castVote(UUID reviewerSubjectId, Vote vote, Instant at, long expectedRevision) {
        castVote(reviewerSubjectId, vote, at, "", expectedRevision);
    }

    public void castVote(UUID reviewerSubjectId, Vote vote, Instant at, String rationale, long expectedRevision) {
        assertOpenAndRevision(expectedRevision);
        Objects.requireNonNull(reviewerSubjectId, "reviewerSubjectId");
        Objects.requireNonNull(vote, "vote");
        Objects.requireNonNull(at, "at");
        if (conflicted(reviewerSubjectId)) throw new IllegalStateException("Conflicted reviewer cannot vote");
        if (votes.containsKey(reviewerSubjectId)) throw new IllegalStateException("Reviewer has already voted");
        votes.put(reviewerSubjectId, new ReviewerVote(reviewerSubjectId, vote, at, rationale));
        revision++;
    }

    /** Closes the evaluation only after the configured number of independent reviewer votes. */
    public Result finalizeEvaluation(long expectedRevision) {
        assertOpenAndRevision(expectedRevision);
        if (votes.size() < requiredVotes) throw new IllegalStateException("Reviewer quorum has not been reached");
        boolean allCriteriaAssessed = requirements.stream().allMatch(r ->
                assessments.containsKey(r.code()) && !assessments.get(r.code()).isEmpty());
        if (!allCriteriaAssessed) throw new IllegalStateException("Every criterion must be assessed before finalization");

        boolean mandatoryFailure = requirements.stream().filter(OpportunityRequirement::mandatory)
                .anyMatch(r -> assessments.get(r.code()).stream()
                        .anyMatch(a -> a.outcome() == CriterionAssessment.Outcome.NOT_MET));
        boolean clarificationRequired = requirements.stream()
                .anyMatch(r -> assessments.get(r.code()).stream()
                        .anyMatch(a -> a.outcome() == CriterionAssessment.Outcome.NEEDS_CLARIFICATION));
        long qualifiedVotes = votes.values().stream().filter(v -> v.vote() == Vote.QUALIFIED).count();

        if (mandatoryFailure || votes.values().stream().filter(v -> v.vote() == Vote.NOT_QUALIFIED).count()
                > requiredVotes - approvalsRequired) {
            result = Result.NOT_QUALIFIED;
        } else if (clarificationRequired || qualifiedVotes < approvalsRequired) {
            result = Result.INCONCLUSIVE;
        } else {
            result = Result.QUALIFIED;
        }
        revision++;
        return result;
    }

    private boolean conflicted(UUID reviewer) {
        ReviewerConflictDeclaration declaration = conflicts.get(reviewer);
        return declaration != null && declaration.status() == ReviewerConflictDeclaration.Status.DECLARED;
    }

    private void assertOpenAndRevision(long expectedRevision) {
        if (revision != expectedRevision) throw new IllegalStateException("Stale evaluation revision");
        if (result != Result.OPEN) throw new IllegalStateException("Evaluation is already finalized");
    }

    public UUID id() { return id; }
    public UUID tenantId() { return tenantId; }
    public OpportunityApplicationId applicationId() { return applicationId; }
    public long requirementsVersion() { return requirementsVersion; }
    public int requiredVotes() { return requiredVotes; }
    public int approvalsRequired() { return approvalsRequired; }
    public Result result() { return result; }
    public long revision() { return revision; }
    public Map<String, List<CriterionAssessment>> assessments() {
        Map<String, List<CriterionAssessment>> copy = new HashMap<>();
        assessments.forEach((key, value) -> copy.put(key, List.copyOf(value)));
        return Map.copyOf(copy);
    }
    public Map<UUID, ReviewerConflictDeclaration> conflicts() { return Map.copyOf(conflicts); }
    public Map<UUID, ReviewerVote> votes() { return Map.copyOf(votes); }
}
