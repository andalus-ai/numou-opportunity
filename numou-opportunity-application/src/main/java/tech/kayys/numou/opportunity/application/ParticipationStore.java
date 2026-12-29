package tech.kayys.numou.opportunity.application;

import tech.kayys.numou.opportunity.domain.ExpressionOfInterest;
import tech.kayys.numou.opportunity.domain.OpportunityApplication;
import tech.kayys.numou.opportunity.domain.OpportunityInvitation;

public interface ParticipationStore {
    ExpressionOfInterest save(ExpressionOfInterest expression);
    OpportunityApplication save(OpportunityApplication application);
    OpportunityInvitation save(OpportunityInvitation invitation);
}
