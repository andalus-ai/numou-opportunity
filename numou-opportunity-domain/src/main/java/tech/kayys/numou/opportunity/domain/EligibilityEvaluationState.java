package tech.kayys.numou.opportunity.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Explicit persistence state for an eligibility evaluation, including its pinned criteria and decisions. */
public record EligibilityEvaluationState(UUID id, UUID tenantId, OpportunityApplicationId applicationId,
        long requirementsVersion, List<OpportunityRequirement> requirements, int requiredVotes,
        int approvalsRequired, Map<String, List<CriterionAssessment>> assessments,
        Map<UUID, ReviewerConflictDeclaration> conflicts, Map<UUID, ReviewerVote> votes,
        EligibilityEvaluation.Result result, long revision) {
    public EligibilityEvaluationState {
        Objects.requireNonNull(id); Objects.requireNonNull(tenantId); Objects.requireNonNull(applicationId);
        if (requirementsVersion < 1 || requiredVotes < 1 || approvalsRequired < 1 || approvalsRequired > requiredVotes || revision < 0)
            throw new IllegalArgumentException("Invalid evaluation persistence metadata");
        requirements = List.copyOf(Objects.requireNonNull(requirements));
        assessments = assessments.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
        conflicts = Map.copyOf(Objects.requireNonNull(conflicts));
        votes = Map.copyOf(Objects.requireNonNull(votes));
        Objects.requireNonNull(result);
    }
}
