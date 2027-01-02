package tech.kayys.numou.opportunity.postgres;

import tech.kayys.numou.opportunity.domain.*;

/** Canonical production codec registrations for aggregates with explicit domain persistence state. */
public final class JacksonAggregateCodecs {
    private JacksonAggregateCodecs() {}

    public static AggregateCodec<Opportunity> opportunity() {
        return new JacksonAggregateCodec<>(1, OpportunityState.class, Opportunity::snapshot, Opportunity::reconstitute);
    }
    public static AggregateCodec<ExpressionOfInterest> expressionOfInterest() {
        return new JacksonAggregateCodec<>(1, ExpressionOfInterestState.class,
                ExpressionOfInterest::snapshot, ExpressionOfInterest::reconstitute);
    }
    public static AggregateCodec<OpportunityApplication> application() {
        return new JacksonAggregateCodec<>(1, OpportunityApplicationState.class,
                OpportunityApplication::snapshot, OpportunityApplication::reconstitute);
    }
    public static AggregateCodec<EligibilityEvaluation> eligibilityEvaluation() {
        return new JacksonAggregateCodec<>(1, EligibilityEvaluationState.class,
                EligibilityEvaluation::snapshot, EligibilityEvaluation::reconstitute);
    }
    public static AggregateCodec<OpportunityInvitation> invitation() {
        return new JacksonAggregateCodec<>(1, OpportunityInvitationState.class,
                OpportunityInvitation::snapshot, OpportunityInvitation::reconstitute);
    }
}
