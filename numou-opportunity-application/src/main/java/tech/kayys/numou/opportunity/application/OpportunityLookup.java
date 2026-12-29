package tech.kayys.numou.opportunity.application;

import java.util.Optional;
import java.util.UUID;
import tech.kayys.numou.opportunity.domain.Opportunity;
import tech.kayys.numou.opportunity.domain.OpportunityId;

/** Tenant-scoped read port. Implementations must enforce tenant predicates in storage queries. */
public interface OpportunityLookup {
    Optional<Opportunity> findById(UUID tenantId, OpportunityId opportunityId);
}
