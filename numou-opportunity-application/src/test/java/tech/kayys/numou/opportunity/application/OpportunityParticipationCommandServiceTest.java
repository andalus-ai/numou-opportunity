package tech.kayys.numou.opportunity.application;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.opportunity.domain.*;

class OpportunityParticipationCommandServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-29T05:00:00Z");
    private final UUID tenant = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID participant = UUID.randomUUID();

    @Test void expressionOfInterestCommandReplaysWithoutDuplicatingParticipationOrEvents() {
        Opportunity opportunity = openOpportunity();
        var store = new CountingStore();
        var executor = new InMemoryExecutor();
        var service = commandService(opportunity, store, executor);
        var firstCommand = command(opportunity, "interest-1", "sha256:interest");
        var first = service.expressInterest(firstCommand, opportunity.id(), ParticipantCapacity.of("investor"));
        var retry = service.expressInterest(retryOf(firstCommand), opportunity.id(),
                ParticipantCapacity.of("investor"));

        assertFalse(first.replayed());
        assertTrue(retry.replayed());
        assertEquals(first.value().id(), retry.value().id());
        assertEquals(1, store.expressions);
        assertEquals(1, executor.receipts.size());
        assertEquals(1, executor.audit.size());
        assertEquals(1, executor.outbox.size());
        assertTrue(executor.outbox.getFirst().payload().contains("\"status\":\"ACTIVE\""));
    }

    @Test void applicationCommandPersistsVersionPinnedApplicationAndEvent() {
        Opportunity opportunity = openOpportunity();
        var store = new CountingStore();
        var executor = new InMemoryExecutor();
        var service = commandService(opportunity, store, executor);
        var result = service.submitApplication(command(opportunity, "application-1", "sha256:application", "opportunity.submit-application"),
                opportunity.id(), null, ParticipantCapacity.of("founder"), 1, "I will lead operations.");

        assertEquals(1, result.value().requirementsVersion());
        assertEquals(OpportunityApplication.Status.SUBMITTED, result.value().status());
        assertEquals(1, store.applications);
        assertEquals("opportunity.application.submitted.v1", executor.outbox.getFirst().eventType());
    }

    @Test void invitationCommandUsesInviterFromTrustedCommandActor() {
        Opportunity opportunity = openOpportunity();
        var store = new CountingStore();
        var executor = new InMemoryExecutor();
        var service = commandService(opportunity, store, executor);
        var result = service.invite(command(opportunity, "invite-1", "sha256:invite", "opportunity.invite"),
                opportunity.id(), participant, ParticipantCapacity.of("advisor"), NOW.plusSeconds(3600));

        assertEquals(owner, result.value().inviterSubjectId());
        assertEquals(participant, result.value().inviteeSubjectId());
        assertEquals("opportunity.invitation.issued.v1", executor.outbox.getFirst().eventType());
    }

    private OpportunityParticipationCommandService commandService(Opportunity opportunity,
            CountingStore store, OpportunityCommandExecutor executor) {
        var participation = new OpportunityParticipationService((t, id) ->
                t.equals(tenant) && id.equals(opportunity.id()) ? Optional.of(opportunity) : Optional.empty(),
                store, new AllowAll());
        return new OpportunityParticipationCommandService(participation, executor);
    }

    private Opportunity openOpportunity() {
        Opportunity opportunity = Opportunity.draft(OpportunityId.newId(), tenant, owner, null,
                OpportunityType.of("business-formation"), "Seeking a collaborator", "",
                OpportunityVisibility.PUBLIC, NOW, NOW.plusSeconds(86_400), List.of());
        opportunity.transitionTo(OpportunityStatus.SUBMITTED_FOR_REVIEW, owner, NOW.plusSeconds(1), "", 0);
        opportunity.transitionTo(OpportunityStatus.APPROVED_FOR_PUBLICATION, owner, NOW.plusSeconds(2), "", 1);
        opportunity.transitionTo(OpportunityStatus.PUBLISHED, owner, NOW.plusSeconds(3), "", 2);
        opportunity.transitionTo(OpportunityStatus.RECEIVING_INTEREST, owner, NOW.plusSeconds(4), "", 3);
        return opportunity;
    }

    private CommandEnvelope command(Opportunity opportunity, String key, String fingerprint) {
        return command(opportunity, key, fingerprint, "opportunity.express-interest");
    }

    private CommandEnvelope command(Opportunity opportunity, String key, String fingerprint, String commandType) {
        return new CommandEnvelope(UUID.randomUUID(), tenant, owner, commandType,
                "opportunity", opportunity.id().value().toString(), key, fingerprint, opportunity.revision(),
                NOW.plusSeconds(5), null, null);
    }

    private CommandEnvelope retryOf(CommandEnvelope command) {
        return new CommandEnvelope(UUID.randomUUID(), command.tenantId(), command.actorId(),
                command.commandType(), command.aggregateType(), command.aggregateId(), command.idempotencyKey(),
                command.payloadFingerprint(), command.expectedAggregateRevision(), command.occurredAt(),
                command.correlationId(), command.causationId());
    }

    private static final class CountingStore implements ParticipationStore {
        int expressions;
        int applications;
        int invitations;
        @Override public ExpressionOfInterest save(ExpressionOfInterest value) { expressions++; return value; }
        @Override public OpportunityApplication save(OpportunityApplication value) { applications++; return value; }
        @Override public OpportunityInvitation save(OpportunityInvitation value) { invitations++; return value; }
    }

    private static final class AllowAll implements ParticipationAuthorization {
        @Override public boolean mayExpressInterest(UUID subject, Opportunity opportunity) { return true; }
        @Override public boolean mayApply(UUID subject, Opportunity opportunity) { return true; }
        @Override public boolean mayInvite(UUID subject, Opportunity opportunity) { return true; }
    }

    private static final class InMemoryExecutor implements OpportunityCommandExecutor {
        private record Receipt(UUID commandId, String commandType, String aggregateType, String aggregateId,
                               String fingerprint, Class<?> resultType, Object value) { }
        final Map<String, Receipt> receipts = new HashMap<>();
        final List<AuditRecord> audit = new java.util.ArrayList<>();
        final List<OutboxMessage> outbox = new java.util.ArrayList<>();

        @Override @SuppressWarnings("unchecked")
        public <T> CommandResult<T> execute(CommandEnvelope command, Class<T> resultType, CommandWork<T> work) {
            String key = command.tenantId() + ":" + command.idempotencyKey();
            Receipt existing = receipts.get(key);
            if (existing != null) {
                if (!existing.commandType().equals(command.commandType())
                        || !existing.aggregateType().equals(command.aggregateType())
                        || !existing.aggregateId().equals(command.aggregateId())
                        || !existing.fingerprint().equals(command.payloadFingerprint())
                        || !existing.resultType().equals(resultType)) {
                    throw new IdempotencyConflictException("Idempotency key conflict");
                }
                return new CommandResult<>(existing.commandId(), (T) existing.value(), true);
            }
            var pendingAudit = new java.util.ArrayList<AuditRecord>();
            var pendingOutbox = new java.util.ArrayList<OutboxMessage>();
            CommandTransaction transaction = new CommandTransaction() {
                @Override public void appendAudit(AuditRecord record) { pendingAudit.add(record); }
                @Override public void appendOutbox(OutboxMessage message) { pendingOutbox.add(message); }
            };
            T value = work.execute(transaction);
            receipts.put(key, new Receipt(command.commandId(), command.commandType(), command.aggregateType(),
                    command.aggregateId(), command.payloadFingerprint(), resultType, value));
            audit.addAll(pendingAudit);
            outbox.addAll(pendingOutbox);
            return new CommandResult<>(command.commandId(), value, false);
        }
    }
}