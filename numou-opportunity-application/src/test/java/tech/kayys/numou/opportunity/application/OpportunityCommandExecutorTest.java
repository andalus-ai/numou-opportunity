package tech.kayys.numou.opportunity.application;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class OpportunityCommandExecutorTest {
    private CommandEnvelope command(String key, String fingerprint) {
        return new CommandEnvelope(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "eligibility-evaluation.vote", "eligibility-evaluation", UUID.randomUUID().toString(),
                key, fingerprint, 2, Instant.parse("2026-12-29T07:00:00Z"), null, null);
    }

    @Test void sameTenantKeyAndFingerprintReplaysWithoutExecutingWork() {
        var executor = new InMemoryExecutor();
        var command = command("vote-1", "sha256:payload-a");
        var calls = new AtomicInteger();

        var first = executor.execute(command, String.class, tx -> {
            calls.incrementAndGet();
            tx.appendAudit(audit(command));
            tx.appendOutbox(event(command));
            return "stored-result";
        });
        var retryCommand = new CommandEnvelope(UUID.randomUUID(), command.tenantId(), command.actorId(),
                command.commandType(), command.aggregateType(), command.aggregateId(), command.idempotencyKey(),
                command.payloadFingerprint(), command.expectedAggregateRevision(), command.occurredAt(), null, null);
        var retry = executor.execute(retryCommand, String.class, tx -> {
            calls.incrementAndGet();
            return "should-not-run";
        });

        assertEquals("stored-result", first.value());
        assertFalse(first.replayed());
        assertTrue(retry.replayed());
        assertEquals(first.commandId(), retry.commandId());
        assertEquals(first.value(), retry.value());
        assertEquals(1, calls.get());
        assertEquals(1, executor.auditCount);
        assertEquals(1, executor.outboxCount);
    }

    @Test void reusingKeyWithDifferentPayloadIsRejected() {
        var executor = new InMemoryExecutor();
        var first = command("same-key", "sha256:first");
        executor.execute(first, String.class, tx -> "ok");

        var changed = new CommandEnvelope(UUID.randomUUID(), first.tenantId(), first.actorId(),
                first.commandType(), first.aggregateType(), first.aggregateId(), first.idempotencyKey(),
                "sha256:changed", first.expectedAggregateRevision(), first.occurredAt(), null, null);
        assertThrows(IdempotencyConflictException.class,
                () -> executor.execute(changed, String.class, tx -> "must-not-run"));
    }

    @Test void failedWorkCommitsNeitherReceiptNorAuditNorOutbox() {
        var executor = new InMemoryExecutor();
        var command = command("retry-after-failure", "sha256:payload");
        assertThrows(IllegalStateException.class, () -> executor.execute(command, String.class, tx -> {
            tx.appendAudit(audit(command));
            tx.appendOutbox(event(command));
            throw new IllegalStateException("simulated persistence failure");
        }));
        assertEquals(0, executor.auditCount);
        assertEquals(0, executor.outboxCount);

        var retry = executor.execute(command, String.class, tx -> "recovered");
        assertEquals("recovered", retry.value());
        assertFalse(retry.replayed());
    }

    private static AuditRecord audit(CommandEnvelope c) {
        return new AuditRecord(UUID.randomUUID(), c.commandId(), c.tenantId(), c.actorId(),
                c.aggregateType(), c.aggregateId(), c.commandType(), c.expectedAggregateRevision(),
                c.expectedAggregateRevision() + 1, c.occurredAt());
    }

    private static OutboxMessage event(CommandEnvelope c) {
        return new OutboxMessage(c.commandId(), c.commandId(), c.tenantId(), c.aggregateType(),
                c.aggregateId(), "eligibility_evaluation.vote_cast.v1", 1, "{\"minimal\":true}",
                c.correlationId(), c.causationId(), c.occurredAt());
    }

    private static final class InMemoryExecutor implements OpportunityCommandExecutor {
        private record Stored(UUID commandId, String commandType, String aggregateType, String aggregateId,
                              String fingerprint, Class<?> resultType, Object result) { }
        private final Map<String, Stored> receipts = new HashMap<>();
        int auditCount;
        int outboxCount;

        @Override @SuppressWarnings("unchecked")
        public <T> CommandResult<T> execute(CommandEnvelope envelope, Class<T> resultType, CommandWork<T> work) {
            String key = envelope.tenantId() + ":" + envelope.idempotencyKey();
            Stored existing = receipts.get(key);
            if (existing != null) {
                if (!existing.commandType().equals(envelope.commandType())
                        || !existing.aggregateType().equals(envelope.aggregateType())
                        || !existing.aggregateId().equals(envelope.aggregateId())
                        || !existing.fingerprint().equals(envelope.payloadFingerprint())
                        || !existing.resultType().equals(resultType)) {
                    throw new IdempotencyConflictException("Idempotency key was reused with different command content");
                }
                return new CommandResult<>(existing.commandId(), (T) existing.result(), true);
            }

            var pendingAudit = new java.util.ArrayList<AuditRecord>();
            var pendingOutbox = new java.util.ArrayList<OutboxMessage>();
            CommandTransaction tx = new CommandTransaction() {
                @Override public void appendAudit(AuditRecord record) { pendingAudit.add(record); }
                @Override public void appendOutbox(OutboxMessage message) { pendingOutbox.add(message); }
            };
            T result = work.execute(tx);
            receipts.put(key, new Stored(envelope.commandId(), envelope.commandType(), envelope.aggregateType(), envelope.aggregateId(),
                    envelope.payloadFingerprint(), resultType, result));
            auditCount += pendingAudit.size();
            outboxCount += pendingOutbox.size();
            return new CommandResult<>(envelope.commandId(), result, false);
        }
    }
}
