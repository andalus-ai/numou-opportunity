package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Lightweight, non-binding signal of interest in an opportunity. */
public final class ExpressionOfInterest {
    public enum Status { ACTIVE, WITHDRAWN, PROMOTED_TO_APPLICATION, DECLINED_BY_OWNER }

    private final ExpressionOfInterestId id;
    private final UUID tenantId;
    private final OpportunityId opportunityId;
    private final UUID subjectId;
    private final ParticipantCapacity capacity;
    private final Instant expressedAt;
    private final List<ParticipationDecision> history = new ArrayList<>();
    private Status status = Status.ACTIVE;
    private long revision;

    private ExpressionOfInterest(ExpressionOfInterestId id, UUID tenantId, OpportunityId opportunityId,
            UUID subjectId, ParticipantCapacity capacity, Instant expressedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.opportunityId = Objects.requireNonNull(opportunityId, "opportunityId");
        this.subjectId = Objects.requireNonNull(subjectId, "subjectId");
        this.capacity = Objects.requireNonNull(capacity, "capacity");
        this.expressedAt = Objects.requireNonNull(expressedAt, "expressedAt");
    }

    public static ExpressionOfInterest create(ExpressionOfInterestId id, UUID tenantId,
            OpportunityId opportunityId, UUID subjectId, ParticipantCapacity capacity, Instant at) {
        return new ExpressionOfInterest(id, tenantId, opportunityId, subjectId, capacity, at);
    }

    public void transitionTo(Status next, UUID actor, Instant at, String rationale, long expectedRevision) {
        if (revision != expectedRevision) throw new IllegalStateException("Stale expression-of-interest revision");
        if (status != Status.ACTIVE || next == null || next == Status.ACTIVE) {
            throw new IllegalStateException("Expression of interest is not transitionable");
        }
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(at, "at");
        if (at.isBefore(expressedAt)) throw new IllegalArgumentException("Decision cannot predate expression");
        Status previous = status;
        status = next;
        history.add(new ParticipationDecision(previous.name(), next.name(), actor, at, rationale, ++revision));
    }

    public ExpressionOfInterestId id() { return id; }
    public UUID tenantId() { return tenantId; }
    public OpportunityId opportunityId() { return opportunityId; }
    public UUID subjectId() { return subjectId; }
    public ParticipantCapacity capacity() { return capacity; }
    public Instant expressedAt() { return expressedAt; }
    public Status status() { return status; }
    public long revision() { return revision; }
    public List<ParticipationDecision> history() { return List.copyOf(history); }
}
