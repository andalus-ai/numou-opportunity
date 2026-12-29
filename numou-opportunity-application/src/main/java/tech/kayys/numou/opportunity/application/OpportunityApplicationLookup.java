package tech.kayys.numou.opportunity.application;

import java.util.Optional;
import java.util.UUID;
import tech.kayys.numou.opportunity.domain.OpportunityApplication;
import tech.kayys.numou.opportunity.domain.OpportunityApplicationId;

public interface OpportunityApplicationLookup {
    Optional<OpportunityApplication> findById(UUID tenantId, OpportunityApplicationId applicationId);
}
