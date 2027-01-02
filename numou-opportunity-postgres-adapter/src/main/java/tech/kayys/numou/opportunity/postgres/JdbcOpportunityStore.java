package tech.kayys.numou.opportunity.postgres;

import java.util.Optional;
import java.util.UUID;
import tech.kayys.numou.opportunity.application.OpportunityStore;
import tech.kayys.numou.opportunity.domain.Opportunity;
import tech.kayys.numou.opportunity.domain.OpportunityId;

public final class JdbcOpportunityStore implements OpportunityStore {
    private final JdbcAggregateRepository<Opportunity> repository;
    public JdbcOpportunityStore(JdbcTenantTransactionRunner transactions) {\n        this(transactions, JacksonAggregateCodecs.opportunity());\n    }\n\n    public JdbcOpportunityStore(JdbcTenantTransactionRunner transactions, AggregateCodec<Opportunity> codec) {
        repository = new JdbcAggregateRepository<>(transactions, "opportunity_aggregate", "Opportunity", codec,
                Opportunity::tenantId, value -> value.id().value(), Opportunity::revision);
    }
    @Override public Optional<Opportunity> findById(UUID tenantId, OpportunityId opportunityId) {
        return repository.find(tenantId, opportunityId.value());
    }
    @Override public Opportunity save(Opportunity opportunity) { return repository.save(opportunity); }
}
