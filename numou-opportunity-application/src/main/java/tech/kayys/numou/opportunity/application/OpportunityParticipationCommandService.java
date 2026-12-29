package tech.kayys.numou.opportunity.application;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import tech.kayys.numou.opportunity.domain.ExpressionOfInterest;
import tech.kayys.numou.opportunity.domain.OpportunityApplication;
import tech.kayys.numou.opportunity.domain.OpportunityId;
import tech.kayys.numou.opportunity.domain.OpportunityInvitation;
import tech.kayys.numou.opportunity.domain.ParticipantCapacity;

/**
 * Idempotent command boundary for participation creation. The participation store used by the
 * delegate must enlist in the transaction opened by OpportunityCommandExecutor.
 */
public final class OpportunityParticipationCommandService {
    private static final String OPPORTUNITY = "opportunity";
    private static final String EXPRESSION = "expression-of-interest";
    private static final String APPLICATION = "opportunity-application";
    private static final String INVITATION = "opportunity-invitation";

    private final OpportunityParticipationService delegate;
    private final OpportunityCommandExecutor commands;

    public OpportunityParticipationCommandService(OpportunityParticipationService delegate,
            OpportunityCommandExecutor commands) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.commands = Objects.requireNonNull(commands, "commands");
    }

    public CommandResult<ExpressionOfInterest> expressInterest(CommandEnvelope command,
            OpportunityId opportunityId, ParticipantCapacity capacity) {
        command.requireTarget(OPPORTUNITY, opportunityId.value().toString(), "opportunity.express-interest");
        return execute(command, EXPRESSION, "opportunity.expression_of_interest.created.v1",
                () -> delegate.expressInterest(command.tenantId(), opportunityId, command.actorId(),
                        capacity, command.occurredAt()),
                value -> value.id().value().toString(), ExpressionOfInterest::revision,
                value -> value.status().name());
    }

    public CommandResult<OpportunityApplication> submitApplication(CommandEnvelope command,
            OpportunityId opportunityId, UUID representedOrganizationId, ParticipantCapacity capacity,
            long requirementsVersion, String statement) {
        command.requireTarget(OPPORTUNITY, opportunityId.value().toString(), "opportunity.submit-application");
        return execute(command, APPLICATION, "opportunity.application.submitted.v1",
                () -> delegate.submitApplication(command.tenantId(), opportunityId, command.actorId(),
                        representedOrganizationId, capacity, requirementsVersion, statement,
                        command.occurredAt()),
                value -> value.id().value().toString(), OpportunityApplication::revision,
                value -> value.status().name());
    }

    public CommandResult<OpportunityInvitation> invite(CommandEnvelope command,
            OpportunityId opportunityId, UUID inviteeSubjectId, ParticipantCapacity proposedCapacity,
            java.time.Instant expiresAt) {
        command.requireTarget(OPPORTUNITY, opportunityId.value().toString(), "opportunity.invite");
        return execute(command, INVITATION, "opportunity.invitation.issued.v1",
                () -> delegate.invite(command.tenantId(), opportunityId, command.actorId(), inviteeSubjectId,
                        proposedCapacity, command.occurredAt(), expiresAt),
                value -> value.id().value().toString(), OpportunityInvitation::revision,
                value -> value.status().name());
    }

    private <T> CommandResult<T> execute(CommandEnvelope command, String aggregateType, String eventType,
            java.util.function.Supplier<T> operation, Function<T, String> aggregateId,
            ToLongFunction<T> revision, Function<T, String> status) {
        return commands.execute(command, resultClass(aggregateType), transaction -> {
            T result = operation.get();
            String id = aggregateId.apply(result);
            long aggregateRevision = revision.applyAsLong(result);
            transaction.appendAudit(new AuditRecord(UUID.randomUUID(), command.commandId(), command.tenantId(),
                    command.actorId(), aggregateType, id, command.commandType(), 0, aggregateRevision,
                    command.occurredAt()));
            String payload = "{\\"participationId\\":\\"" + id + "\\",\\"opportunityId\\":\\"
                    + command.aggregateId() + "\\",\\"status\\":\\"" + status.apply(result) + "\\"}";
            transaction.appendOutbox(new OutboxMessage(command.commandId(), command.commandId(),
                    command.tenantId(), aggregateType, id, eventType, 1, payload,
                    command.correlationId(), command.causationId(), command.occurredAt()));
            return result;
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> Class<T> resultClass(String aggregateType) {
        return (Class<T>) switch (aggregateType) {
            case EXPRESSION -> ExpressionOfInterest.class;
            case APPLICATION -> OpportunityApplication.class;
            case INVITATION -> OpportunityInvitation.class;
            default -> throw new IllegalArgumentException("Unsupported participation aggregate type");
        };
    }
}
