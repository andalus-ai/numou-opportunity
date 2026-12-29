package tech.kayys.numou.opportunity.application;

import java.util.UUID;
import tech.kayys.numou.opportunity.domain.EligibilityEvaluation;

public interface EvaluationAuthorization {
    boolean mayReview(UUID subjectId, EligibilityEvaluation evaluation);
    boolean mayClearConflict(UUID subjectId, EligibilityEvaluation evaluation);
}
