package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Formal participant submission pinned to the requirements version applied against. */
public final class OpportunityApplication {
    public enum Status { SUBMITTED, UNDER_REVIEW, SHORTLISTED, ACCEPTED, REJECTED, WITHDRAWN }

    private final OpportunityApplicationId id;
    private final UUID tenantId;
    private final OpportunityId opportunityId;
    private final UUID applicantSubjectId;
    private final UUID representedOrganizationId;
    private final ParticipantCapacity capacity;
    private final long requirementsVersion;
    private final String statement;
    private final Instant submittedAt;
    private final List<ParticipationDecision> history = new ArrayList<>();
    private Status status = Status.SUBMITTED;
    private long revision;

    private OpportunityApplication(OpportunityApplicationId id, UUID tenantId, OpportunityId opportunityId,
            UUID applicantSubjectId, UUID representedOrganizationId, ParticipantCapacity capacity,
            long requirementsVersion, String statement, Instant submittedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.opportunityId = Objects.requireNonNull(opportunityId, "opportunityId");
        this.applicantSubjectId = Objects.requireNonNull(applicantSubjectId, "applicantSubjectId");
        this.representedOrganizationId = representedOrganizationId;
        this.capacity = Objects.requireNonNull(capacity, "capacity");
        if (requirementsVersion < 1) throw new IllegalArgumentException("Requirements version must be positive");
        this.requirementsVersion = requirementsVersion;
        if (statement == null || statement.isBlank()) throw new IllegalArgumentException("Application statement is required");
        this.statement = statement.strip();
        this.submittedAt = Objects.requireNonNull(submittedAt, "submittedAt");
    }

    public static OpportunityApplication submit(OpportunityApplicationId id, UUID tenantId,
            OpportunityId opportunityId, UUID applicantSubjectId, UUID representedOrganizationId,
            ParticipantCapacity capacity, long requirementsVersion, String statement, Instant at) {
        return new OpportunityApplication(id, tenantId, opportunityId, applicantSubjectId,
                representedOrganizationId, capacity, requirementsVersion, statement, at);
    }

    public void transitionTo(Status next, UUID actor, Instant at, String rationale, long expectedRevision) {
        if (revision != expectedRevision) throw new IllegalStateException("Stale application revision");
        if (status == Status.ACCEPTED || status == Status.REJECTED || status == Status.WITHDRAWN) {
            throw new IllegalStateException("Application is terminal");
        }
        Objects.requireNonNull(next, "next");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(at, "at");
        if (at.isBefore(submittedAt)) throw new IllegalArgumentException("Decision cannot predate submission");
        boolean allowed = switch (status) {
            case SUBMITTED -> next == Status.UNDER_REVIEW || next == Status.SHORTLISTED
                    || next == Status.ACCEPTED || next == Status.REJECTED || next == Status.WITHDRAWN;
            case UNDER_REVIEW -> next == Status.SHORTLISTED || next == Status.ACCEPTED
                    || next == Status.REJECTED || next == Status.WITHDRAWN;
            case SHORTLISTED -> next == Status.UNDER_REVIEW || next == Status.ACCEPTED
                    || next == Status.REJECTED || next == Status.WITHDRAWN;
            default -> false;
        };
        if (!allowed) throw new IllegalStateException("Invalid application transition: " + status + " -> " + next);
        Status previous = status;
        status = next;
        history.add(new ParticipationDecision(previous.name(), next.name(), actor, at, rationale, ++revision));
    }

    public static OpportunityApplication reconstitute(OpportunityApplicationState state) {
        Objects.requireNonNull(state, "state");
        OpportunityApplication value = submit(state.id(), state.tenantId(), state.opportunityId(), state.applicantSubjectId(), state.representedOrganizationId(), state.capacity(), state.requirementsVersion(), state.statement(), state.submittedAt());
        for (ParticipationDecision decision : state.history()) {
            if (decision.revision() != value.revision() + 1 || !decision.from().equals(value.status().name()))
                throw new IllegalArgumentException("Invalid application decision history");
            value.transitionTo(Status.valueOf(decision.to()), decision.actorSubjectId(), decision.occurredAt(), decision.rationale(), value.revision());
        }
        if (value.status() != state.status() || value.revision() != state.revision())
            throw new IllegalArgumentException("Application state does not match decision history");
        return value;
    }
    public OpportunityApplicationState snapshot() {
        return new OpportunityApplicationState(id, tenantId, opportunityId, applicantSubjectId, representedOrganizationId, capacity, requirementsVersion, statement, submittedAt, status, revision, history);
    }

    public OpportunityApplicationId id() { return id; }
    public UUID tenantId() { return tenantId; }
    public OpportunityId opportunityId() { return opportunityId; }
    public UUID applicantSubjectId() { return applicantSubjectId; }
    public UUID representedOrganizationId() { return representedOrganizationId; }
    public ParticipantCapacity capacity() { return capacity; }
    public long requirementsVersion() { return requirementsVersion; }
    public String statement() { return statement; }
    public Instant submittedAt() { return submittedAt; }
    public Status status() { return status; }
    public long revision() { return revision; }
    public List<ParticipationDecision> history() { return List.copyOf(history); }
}
