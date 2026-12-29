package tech.kayys.numou.opportunity.application;

import java.util.UUID;
import tech.kayys.numou.opportunity.domain.EligibilityEvaluation;
import tech.kayys.numou.opportunity.domain.OpportunityApplication;

public interface EvaluationAuthorization {
    boolean mayStartEvaluation(UUID subjectId, OpportunityApplication application);
    boolean mayReview(UUID subjectId, EligibilityEvaluation evaluation);
    boolean mayClearConflict(UUID subjectId, EligibilityEvaluation evaluation);
}
