package tech.kayys.numou.opportunity.application;

import java.util.UUID;
import tech.kayys.numou.opportunity.domain.Opportunity;

public interface ParticipationAuthorization {
    boolean mayExpressInterest(UUID subjectId, Opportunity opportunity);
    boolean mayApply(UUID subjectId, Opportunity opportunity);
    boolean mayInvite(UUID actorSubjectId, Opportunity opportunity);
}
