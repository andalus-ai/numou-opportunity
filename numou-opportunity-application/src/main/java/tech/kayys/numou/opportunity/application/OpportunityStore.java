package tech.kayys.numou.opportunity.application;

import tech.kayys.numou.opportunity.domain.Opportunity;

/** Write port paired with the tenant-scoped opportunity lookup port. */
public interface OpportunityStore extends OpportunityLookup {
    Opportunity save(Opportunity opportunity);
}
