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

    /** Reconstitutes a persisted evaluation after validating all current decision references. */
    public static EligibilityEvaluation reconstitute(EligibilityEvaluationState state) {
        Objects.requireNonNull(state, "state");
        EligibilityEvaluation value = new EligibilityEvaluation(state.id(), state.tenantId(), state.applicationId(),
                new OpportunityRequirementSet(state.requirementsVersion(), Instant.EPOCH, state.requirements()),
                state.requiredVotes(), state.approvalsRequired());
        Set<String> criterionCodes = state.requirements().stream().map(OpportunityRequirement::code)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        int assessmentCount = 0;
        for (Map.Entry<String, List<CriterionAssessment>> entry : state.assessments().entrySet()) {
            if (!criterionCodes.contains(entry.getKey()) || entry.getValue().isEmpty())
                throw new IllegalArgumentException("Assessment references unknown or empty criterion");
            for (CriterionAssessment assessment : entry.getValue()) {
                if (!entry.getKey().equals(assessment.criterionCode()))
                    throw new IllegalArgumentException("Assessment criterion key mismatch");
                if (state.conflicts().get(assessment.reviewerSubjectId()) != null
                        && state.conflicts().get(assessment.reviewerSubjectId()).status()
                            == ReviewerConflictDeclaration.Status.DECLARED)
                    throw new IllegalArgumentException("Active conflicted reviewer has an assessment");
                assessmentCount++;
            }
        }
        for (Map.Entry<UUID, ReviewerConflictDeclaration> entry : state.conflicts().entrySet()) {
            if (!entry.getKey().equals(entry.getValue().reviewerSubjectId()))
                throw new IllegalArgumentException("Conflict reviewer key mismatch");
        }
        for (Map.Entry<UUID, ReviewerVote> entry : state.votes().entrySet()) {
            if (!entry.getKey().equals(entry.getValue().reviewerSubjectId()))
                throw new IllegalArgumentException("Vote reviewer key mismatch");
            ReviewerConflictDeclaration conflict = state.conflicts().get(entry.getKey());
            if (conflict != null && conflict.status() == ReviewerConflictDeclaration.Status.DECLARED)
                throw new IllegalArgumentException("Active conflicted reviewer has a vote");
        }
        int minimumRevision = assessmentCount + state.conflicts().size() + state.votes().size();
        if (state.revision() < minimumRevision)
            throw new IllegalArgumentException("Evaluation revision predates persisted decisions");
        value.assessments.clear();
        state.assessments().forEach((key, items) -> value.assessments.put(key, new ArrayList<>(items)));
        value.conflicts.clear();
        value.conflicts.putAll(state.conflicts());
        value.votes.clear();
        value.votes.putAll(state.votes());
        value.result = state.result();
        value.revision = state.revision();
        if (value.result != Result.OPEN) {
            if (value.votes.size() < value.requiredVotes
                    || !value.requirements.stream().allMatch(r -> value.assessments.containsKey(r.code())
                        && !value.assessments.get(r.code()).isEmpty())) {
                throw new IllegalArgumentException("Finalized evaluation lacks quorum or complete assessments");
            }
            boolean mandatoryFailure = value.requirements.stream().filter(OpportunityRequirement::mandatory)
                    .anyMatch(r -> value.assessments.get(r.code()).stream()
                            .anyMatch(a -> a.outcome() == CriterionAssessment.Outcome.NOT_MET));
            boolean clarificationRequired = value.requirements.stream()
                    .anyMatch(r -> value.assessments.get(r.code()).stream()
                            .anyMatch(a -> a.outcome() == CriterionAssessment.Outcome.NEEDS_CLARIFICATION));
            long qualifiedVotes = value.votes.values().stream()
                    .filter(v -> v.vote() == Vote.QUALIFIED).count();
            Result calculated = mandatoryFailure || value.votes.values().stream()
                    .filter(v -> v.vote() == Vote.NOT_QUALIFIED).count()
                    > value.requiredVotes - value.approvalsRequired ? Result.NOT_QUALIFIED
                    : clarificationRequired || qualifiedVotes < value.approvalsRequired ? Result.INCONCLUSIVE
                    : Result.QUALIFIED;
            if (calculated != value.result) {
                throw new IllegalArgumentException("Persisted evaluation result does not match its evidence and votes");
            }
        }
        if (value.result == Result.OPEN && value.revision == 0
                && (!value.assessments.isEmpty() || !value.conflicts.isEmpty() || !value.votes.isEmpty()))
            throw new IllegalArgumentException("Mutated evaluation cannot have revision zero");
        return value;
    }

    public EligibilityEvaluationState snapshot() {
        return new EligibilityEvaluationState(id, tenantId, applicationId, requirementsVersion, requirements,
                requiredVotes, approvalsRequired, assessments(), conflicts(), votes(), result, revision);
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
