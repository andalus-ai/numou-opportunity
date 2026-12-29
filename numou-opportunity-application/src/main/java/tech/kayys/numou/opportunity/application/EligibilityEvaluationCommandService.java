package tech.kayys.numou.opportunity.application;

import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.opportunity.domain.CriterionAssessment;
import tech.kayys.numou.opportunity.domain.EligibilityEvaluation;
import tech.kayys.numou.opportunity.domain.OpportunityApplicationId;

/**
 * Idempotent command boundary for evaluation workflows. Persistence adapters used by the delegate
 * must enlist in the transaction opened by OpportunityCommandExecutor.
 */
public final class EligibilityEvaluationCommandService {
    private static final String APPLICATION = "opportunity-application";
    private static final String EVALUATION = "eligibility-evaluation";

    private final EligibilityEvaluationService delegate;
    private final OpportunityCommandExecutor commands;

    public EligibilityEvaluationCommandService(EligibilityEvaluationService delegate,
            OpportunityCommandExecutor commands) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.commands = Objects.requireNonNull(commands, "commands");
    }

    public CommandResult<EligibilityEvaluation> start(CommandEnvelope command,
            OpportunityApplicationId applicationId, int requiredVotes, int approvalsRequired) {
        command.requireTarget(APPLICATION, applicationId.value().toString(), "eligibility-evaluation.start");
        return execute(command, "eligibility_evaluation.started.v1", () -> {
            EligibilityEvaluation evaluation = delegate.start(command.tenantId(), command.actorId(),
                    applicationId, requiredVotes, approvalsRequired);
            return evaluation;
        }, evaluation -> evaluation.id().toString(), evaluation -> evaluation.revision());
    }

    public CommandResult<EligibilityEvaluation> assess(CommandEnvelope command, UUID evaluationId,
            CriterionAssessment assessment) {
        command.requireTarget(EVALUATION, evaluationId.toString(), "eligibility-evaluation.assess");
        if (!command.actorId().equals(assessment.reviewerSubjectId())) {
            throw new SecurityException("Assessment reviewer must match trusted command actor");
        }
        return execute(command, "eligibility_evaluation.assessment_recorded.v1", () ->
                delegate.assess(command.tenantId(), command.actorId(), evaluationId, assessment,
                        command.expectedAggregateRevision()),
                evaluation -> evaluation.id().toString(), evaluation -> evaluation.revision());
    }

    public CommandResult<EligibilityEvaluation> declareConflict(CommandEnvelope command, UUID evaluationId,
            String rationale) {
        command.requireTarget(EVALUATION, evaluationId.toString(), "eligibility-evaluation.declare-conflict");
        return execute(command, "eligibility_evaluation.conflict_declared.v1", () ->
                delegate.declareConflict(command.tenantId(), evaluationId, command.actorId(), rationale,
                        command.occurredAt(), command.expectedAggregateRevision()),
                evaluation -> evaluation.id().toString(), evaluation -> evaluation.revision());
    }

    public CommandResult<EligibilityEvaluation> clearConflict(CommandEnvelope command, UUID evaluationId,
            UUID reviewerId) {
        command.requireTarget(EVALUATION, evaluationId.toString(), "eligibility-evaluation.clear-conflict");
        return execute(command, "eligibility_evaluation.conflict_cleared.v1", () ->
                delegate.clearConflict(command.tenantId(), evaluationId, command.actorId(), reviewerId,
                        command.occurredAt(), command.expectedAggregateRevision()),
                evaluation -> evaluation.id().toString(), evaluation -> evaluation.revision());
    }

    public CommandResult<EligibilityEvaluation> vote(CommandEnvelope command, UUID evaluationId,
            EligibilityEvaluation.Vote vote, String rationale) {
        command.requireTarget(EVALUATION, evaluationId.toString(), "eligibility-evaluation.vote");
        return execute(command, "eligibility_evaluation.vote_cast.v1", () ->
                delegate.vote(command.tenantId(), evaluationId, command.actorId(), vote,
                        command.occurredAt(), rationale, command.expectedAggregateRevision()),
                evaluation -> evaluation.id().toString(), evaluation -> evaluation.revision());
    }

    public CommandResult<EligibilityEvaluation> finalizeEvaluation(CommandEnvelope command, UUID evaluationId) {
        command.requireTarget(EVALUATION, evaluationId.toString(), "eligibility-evaluation.finalize");
        return execute(command, "eligibility_evaluation.finalized.v1", () ->
                delegate.finalizeEvaluation(command.tenantId(), evaluationId, command.actorId(),
                        command.expectedAggregateRevision()),
                evaluation -> evaluation.id().toString(), evaluation -> evaluation.revision());
    }

    private CommandResult<EligibilityEvaluation> execute(CommandEnvelope command, String eventType,
            java.util.function.Supplier<EligibilityEvaluation> operation,
            java.util.function.Function<EligibilityEvaluation, String> aggregateId,
            java.util.function.ToLongFunction<EligibilityEvaluation> revision) {
        return commands.execute(command, EligibilityEvaluation.class, transaction -> {
            EligibilityEvaluation result = operation.get();
            long revisionBefore = command.aggregateType().equals(APPLICATION)
                    ? 0 : command.expectedAggregateRevision();
            transaction.appendAudit(new AuditRecord(UUID.randomUUID(), command.commandId(), command.tenantId(),
                    command.actorId(), EVALUATION, aggregateId.apply(result), command.commandType(),
                    revisionBefore, revision.applyAsLong(result), command.occurredAt()));
            String payload = "{\"evaluationId\":\"" + aggregateId.apply(result)
                    + "\",\"result\":\"" + result.result().name()
                    + "\",\"requirementsVersion\":" + result.requirementsVersion() + "}";
            transaction.appendOutbox(new OutboxMessage(command.commandId(), command.commandId(),
                    command.tenantId(), EVALUATION, aggregateId.apply(result), eventType, 1, payload,
                    command.correlationId(), command.causationId(), command.occurredAt()));
            return result;
        });
    }
}
