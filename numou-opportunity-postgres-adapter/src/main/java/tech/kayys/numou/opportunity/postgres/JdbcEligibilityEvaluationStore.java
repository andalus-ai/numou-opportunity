package tech.kayys.numou.opportunity.postgres;

import java.util.Optional;
import java.util.UUID;
import tech.kayys.numou.opportunity.application.EligibilityEvaluationStore;
import tech.kayys.numou.opportunity.domain.EligibilityEvaluation;

public final class JdbcEligibilityEvaluationStore implements EligibilityEvaluationStore {
    private final JdbcAggregateRepository<EligibilityEvaluation> repository;
    public JdbcEligibilityEvaluationStore(JdbcTenantTransactionRunner transactions) {\n        this(transactions, JacksonAggregateCodecs.eligibilityEvaluation());\n    }\n\n    public JdbcEligibilityEvaluationStore(JdbcTenantTransactionRunner transactions,
            AggregateCodec<EligibilityEvaluation> codec) {
        repository = new JdbcAggregateRepository<>(transactions, "opportunity_eligibility_evaluation",
                "EligibilityEvaluation", codec, EligibilityEvaluation::tenantId,
                EligibilityEvaluation::id, EligibilityEvaluation::revision);
    }
    @Override public Optional<EligibilityEvaluation> findById(UUID tenantId, UUID evaluationId) {
        return repository.find(tenantId, evaluationId);
    }
    @Override public EligibilityEvaluation save(EligibilityEvaluation evaluation) {
        return repository.save(evaluation);
    }
}
