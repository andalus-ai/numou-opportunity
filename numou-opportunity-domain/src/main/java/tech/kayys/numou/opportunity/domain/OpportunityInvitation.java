package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Owner-initiated invitation to participate; acceptance does not create a contract or partnership. */
public final class OpportunityInvitation {
    public enum Status { PENDING, ACCEPTED, DECLINED, REVOKED, EXPIRED }

    private final OpportunityInvitationId id;
    private final UUID tenantId;
    private final OpportunityId opportunityId;
    private final UUID inviteeSubjectId;
    private final UUID inviterSubjectId;
    private final ParticipantCapacity proposedCapacity;
    private final Instant invitedAt;
    private final Instant expiresAt;
    private final List<ParticipationDecision> history = new ArrayList<>();
    private Status status = Status.PENDING;
    private long revision;

    private OpportunityInvitation(OpportunityInvitationId id, UUID tenantId, OpportunityId opportunityId,
            UUID inviteeSubjectId, UUID inviterSubjectId, ParticipantCapacity proposedCapacity,
            Instant invitedAt, Instant expiresAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.opportunityId = Objects.requireNonNull(opportunityId, "opportunityId");
        this.inviteeSubjectId = Objects.requireNonNull(inviteeSubjectId, "inviteeSubjectId");
        this.inviterSubjectId = Objects.requireNonNull(inviterSubjectId, "inviterSubjectId");
        this.proposedCapacity = Objects.requireNonNull(proposedCapacity, "proposedCapacity");
        this.invitedAt = Objects.requireNonNull(invitedAt, "invitedAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        if (!expiresAt.isAfter(invitedAt)) throw new IllegalArgumentException("Invitation expiry must be after invitation");
    }

    public static OpportunityInvitation issue(OpportunityInvitationId id, UUID tenantId,
            OpportunityId opportunityId, UUID inviteeSubjectId, UUID inviterSubjectId,
            ParticipantCapacity proposedCapacity, Instant invitedAt, Instant expiresAt) {
        return new OpportunityInvitation(id, tenantId, opportunityId, inviteeSubjectId, inviterSubjectId,
                proposedCapacity, invitedAt, expiresAt);
    }

    public void respond(Status response, UUID actor, Instant at, String rationale, long expectedRevision) {
        if (revision != expectedRevision) throw new IllegalStateException("Stale invitation revision");
        if (status != Status.PENDING) throw new IllegalStateException("Invitation is no longer pending");
        Objects.requireNonNull(response, "response");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(at, "at");
        if (at.isBefore(invitedAt)) throw new IllegalArgumentException("Response cannot predate invitation");
        if (response != Status.ACCEPTED && response != Status.DECLINED
                && response != Status.REVOKED && response != Status.EXPIRED) {
            throw new IllegalArgumentException("Unsupported invitation response");
        }
        if (response != Status.REVOKED && !actor.equals(inviteeSubjectId)) {
            throw new IllegalArgumentException("Only invitee may respond");
        }
        if (response == Status.REVOKED && !actor.equals(inviterSubjectId)) {
            throw new IllegalArgumentException("Only inviter may revoke");
        }
        if (response == Status.ACCEPTED && !at.isBefore(expiresAt)) {
            throw new IllegalStateException("Expired invitation cannot be accepted");
        }
        if (response == Status.EXPIRED && at.isBefore(expiresAt)) {
            throw new IllegalStateException("Invitation has not expired");
        }
        Status previous = status;
        status = response;
        history.add(new ParticipationDecision(previous.name(), response.name(), actor, at, rationale, ++revision));
    }

    public static OpportunityInvitation reconstitute(OpportunityInvitationState state) {
        Objects.requireNonNull(state, "state");
        OpportunityInvitation value = issue(state.id(), state.tenantId(), state.opportunityId(), state.inviteeSubjectId(), state.inviterSubjectId(), state.proposedCapacity(), state.invitedAt(), state.expiresAt());
        for (ParticipationDecision decision : state.history()) {
            if (decision.revision() != value.revision() + 1 || !decision.from().equals(value.status().name()))
                throw new IllegalArgumentException("Invalid invitation decision history");
            value.respond(Status.valueOf(decision.to()), decision.actorSubjectId(), decision.occurredAt(), decision.rationale(), value.revision());
        }
        if (value.status() != state.status() || value.revision() != state.revision())
            throw new IllegalArgumentException("Invitation state does not match decision history");
        return value;
    }
    public OpportunityInvitationState snapshot() {
        return new OpportunityInvitationState(id, tenantId, opportunityId, inviteeSubjectId, inviterSubjectId, proposedCapacity, invitedAt, expiresAt, status, revision, history);
    }

    public OpportunityInvitationId id() { return id; }
    public UUID tenantId() { return tenantId; }
    public OpportunityId opportunityId() { return opportunityId; }
    public UUID inviteeSubjectId() { return inviteeSubjectId; }
    public UUID inviterSubjectId() { return inviterSubjectId; }
    public ParticipantCapacity proposedCapacity() { return proposedCapacity; }
    public Instant invitedAt() { return invitedAt; }
    public Instant expiresAt() { return expiresAt; }
    public Status status() { return status; }
    public long revision() { return revision; }
    public List<ParticipationDecision> history() { return List.copyOf(history); }
}
