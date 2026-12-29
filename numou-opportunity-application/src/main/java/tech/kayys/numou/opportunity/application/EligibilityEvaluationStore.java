package tech.kayys.numou.opportunity.application;

import java.util.Optional;
import java.util.UUID;
import tech.kayys.numou.opportunity.domain.EligibilityEvaluation;

public interface EligibilityEvaluationStore {
    Optional<EligibilityEvaluation> findById(UUID tenantId, UUID evaluationId);
    EligibilityEvaluation save(EligibilityEvaluation evaluation);
}
