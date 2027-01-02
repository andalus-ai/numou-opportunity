package tech.kayys.numou.opportunity.postgres;

import tech.kayys.numou.opportunity.application.ParticipationStore;
import tech.kayys.numou.opportunity.domain.ExpressionOfInterest;
import tech.kayys.numou.opportunity.domain.OpportunityApplication;
import tech.kayys.numou.opportunity.domain.OpportunityInvitation;

public final class JdbcParticipationStore implements ParticipationStore {
    private final JdbcAggregateRepository<ExpressionOfInterest> interests;
    private final JdbcAggregateRepository<OpportunityApplication> applications;
    private final JdbcAggregateRepository<OpportunityInvitation> invitations;

    public JdbcParticipationStore(JdbcTenantTransactionRunner transactions) {\n        this(transactions, JacksonAggregateCodecs.expressionOfInterest(),\n                JacksonAggregateCodecs.application(), JacksonAggregateCodecs.invitation());\n    }\n\n    public JdbcParticipationStore(JdbcTenantTransactionRunner transactions,
            AggregateCodec<ExpressionOfInterest> interestCodec,
            AggregateCodec<OpportunityApplication> applicationCodec,
            AggregateCodec<OpportunityInvitation> invitationCodec) {
        interests = new JdbcAggregateRepository<>(transactions, "opportunity_expression_of_interest",
                "ExpressionOfInterest", interestCodec, ExpressionOfInterest::tenantId,
                value -> value.id().value(), ExpressionOfInterest::revision);
        applications = new JdbcAggregateRepository<>(transactions, "opportunity_application",
                "OpportunityApplication", applicationCodec, OpportunityApplication::tenantId,
                value -> value.id().value(), OpportunityApplication::revision);
        invitations = new JdbcAggregateRepository<>(transactions, "opportunity_invitation",
                "OpportunityInvitation", invitationCodec, OpportunityInvitation::tenantId,
                value -> value.id().value(), OpportunityInvitation::revision);
    }
    @Override public ExpressionOfInterest save(ExpressionOfInterest value) { return interests.save(value); }
    @Override public OpportunityApplication save(OpportunityApplication value) { return applications.save(value); }
    @Override public OpportunityInvitation save(OpportunityInvitation value) { return invitations.save(value); }
}
