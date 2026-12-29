package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Business-formation opportunity aggregate.
 *
 * <p>Tenant and owner identifiers are trusted references supplied by the application boundary.
 * This class does not authenticate actors or authorize commands.</p>
 */
public final class Opportunity {
    private final OpportunityId id;
    private final UUID tenantId;
    private final UUID ownerSubjectId;
    private final UUID owningOrganizationId;
    private final OpportunityType type;
    private final Instant createdAt;
    private final Map<String, OpportunityRequirement> requirements = new LinkedHashMap<>();
    private final List<OpportunityTransition> transitions = new ArrayList<>();
    private final List<OpportunityRequirementSet> requirementHistory = new ArrayList<>();

    private String title;
    private String summary;
    private OpportunityVisibility visibility;
    private OpportunityStatus status = OpportunityStatus.DRAFT;
    private Instant expiresAt;
    private long revision;
    private long requirementsVersion = 1;

    private Opportunity(
            OpportunityId id, UUID tenantId, UUID ownerSubjectId, UUID owningOrganizationId,
            OpportunityType type, String title, String summary, OpportunityVisibility visibility,
            Instant createdAt, Instant expiresAt, List<OpportunityRequirement> initialRequirements) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.ownerSubjectId = Objects.requireNonNull(ownerSubjectId, "ownerSubjectId");
        this.owningOrganizationId = owningOrganizationId;
        this.type = Objects.requireNonNull(type, "type");
        this.title = requireText(title, "title");
        this.summary = summary == null ? "" : summary.strip();
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        if (expiresAt != null && !expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("Expiry must be after creation");
        }
        this.expiresAt = expiresAt;
        replaceRequirementSet(initialRequirements);
        requirementHistory.add(new OpportunityRequirementSet(1, createdAt, List.copyOf(this.requirements.values())));
    }

    public static Opportunity draft(
            OpportunityId id, UUID tenantId, UUID ownerSubjectId, UUID owningOrganizationId,
            OpportunityType type, String title, String summary, OpportunityVisibility visibility,
            Instant createdAt, Instant expiresAt, List<OpportunityRequirement> requirements) {
        return new Opportunity(id, tenantId, ownerSubjectId, owningOrganizationId, type, title,
                summary, visibility, createdAt, expiresAt, requirements);
    }

    public void reviseContent(String title, String summary, OpportunityVisibility visibility,
                              Instant expiresAt, long expectedRevision) {
        assertRevision(expectedRevision);
        requireActive();
        if (expiresAt != null && !expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("Expiry must be after creation");
        }
        this.title = requireText(title, "title");
        this.summary = summary == null ? "" : summary.strip();
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.expiresAt = expiresAt;
        revision++;
    }

    /**
     * Replaces the criteria set atomically. Applications must retain the requirementsVersion
     * they applied against; application re-consent/re-evaluation is handled by the application layer.
     */
    public void reviseRequirements(List<OpportunityRequirement> next, Instant effectiveAt, long expectedRevision) {
        assertRevision(expectedRevision);
        requireActive();
        Objects.requireNonNull(effectiveAt, "effectiveAt");
        if (effectiveAt.isBefore(createdAt)) throw new IllegalArgumentException("Effective date cannot predate creation");
        replaceRequirementSet(next);
        requirementsVersion++;
        requirementHistory.add(new OpportunityRequirementSet(requirementsVersion, effectiveAt,
                List.copyOf(requirements.values())));
        revision++;
    }

    public void transitionTo(OpportunityStatus next, UUID actorSubjectId, Instant at,
                             String reason, long expectedRevision) {
        assertRevision(expectedRevision);
        requireActive();
        Objects.requireNonNull(next, "next");
        Objects.requireNonNull(actorSubjectId, "actorSubjectId");
        Objects.requireNonNull(at, "at");
        if (at.isBefore(createdAt)) throw new IllegalArgumentException("Transition cannot predate creation");
        if (!allowed(status, next)) {
            throw new IllegalStateException("Invalid opportunity transition: " + status + " -> " + next);
        }
        if (next == OpportunityStatus.PUBLISHED && expiresAt != null && !expiresAt.isAfter(at)) {
            throw new IllegalStateException("Expired opportunity cannot be published");
        }
        OpportunityStatus previous = status;
        status = next;
        revision++;
        transitions.add(new OpportunityTransition(previous, next, actorSubjectId, at, reason, revision));
    }

    private static boolean allowed(OpportunityStatus from, OpportunityStatus to) {
        if (to == OpportunityStatus.WITHDRAWN || to == OpportunityStatus.REJECTED
                || to == OpportunityStatus.EXPIRED || to == OpportunityStatus.CLOSED) {
            return from != OpportunityStatus.DRAFT || to == OpportunityStatus.WITHDRAWN;
        }
        return switch (from) {
            case DRAFT -> to == OpportunityStatus.SUBMITTED_FOR_REVIEW;
            case SUBMITTED_FOR_REVIEW -> to == OpportunityStatus.APPROVED_FOR_PUBLICATION;
            case APPROVED_FOR_PUBLICATION -> to == OpportunityStatus.PUBLISHED;
            case PUBLISHED -> to == OpportunityStatus.RECEIVING_INTEREST;
            case RECEIVING_INTEREST -> to == OpportunityStatus.SCREENING;
            case SCREENING -> to == OpportunityStatus.SHORTLISTED || to == OpportunityStatus.RECEIVING_INTEREST;
            case SHORTLISTED -> to == OpportunityStatus.REFERRED_TO_DEAL
                    || to == OpportunityStatus.CONVERTED || to == OpportunityStatus.FULFILLED
                    || to == OpportunityStatus.RECEIVING_INTEREST;
            default -> false;
        };
    }

    private void replaceRequirementSet(List<OpportunityRequirement> values) {
        Objects.requireNonNull(values, "requirements");
        Map<String, OpportunityRequirement> replacement = new LinkedHashMap<>();
        for (OpportunityRequirement requirement : values) {
            Objects.requireNonNull(requirement, "requirement");
            if (replacement.putIfAbsent(requirement.code(), requirement) != null) {
                throw new IllegalArgumentException("Duplicate requirement code: " + requirement.code());
            }
        }
        requirements.clear();
        requirements.putAll(replacement);
    }

    private void assertRevision(long expectedRevision) {
        if (revision != expectedRevision) {
            throw new IllegalStateException("Stale opportunity revision: expected "
                    + expectedRevision + " but was " + revision);
        }
    }

    private void requireActive() {
        if (status.terminal()) throw new IllegalStateException("Terminal opportunity cannot be modified");
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.strip();
    }


    /** Reconstitutes persisted state while re-validating aggregate invariants. */
    public static Opportunity reconstitute(OpportunityState state) {
        Objects.requireNonNull(state, "state");
        if (state.requirementHistory().isEmpty()) {
            throw new IllegalArgumentException("Opportunity requirement history is required");
        }
        OpportunityRequirementSet first = state.requirementHistory().get(0);
        if (first.version() != 1 || !first.effectiveAt().equals(state.createdAt())) {
            throw new IllegalArgumentException("Invalid initial requirement snapshot");
        }
        long expectedVersion = 1;
        Instant previousEffectiveAt = first.effectiveAt();
        for (OpportunityRequirementSet snapshot : state.requirementHistory()) {
            if (snapshot.version() != expectedVersion++ || snapshot.effectiveAt().isBefore(previousEffectiveAt)) {
                throw new IllegalArgumentException("Non-contiguous or unordered requirement history");
            }
            previousEffectiveAt = snapshot.effectiveAt();
        }
        if (state.requirementHistory().size() != state.requirementsVersion()
                || state.requirementHistory().get(state.requirementHistory().size() - 1).version()
                    != state.requirementsVersion()) {
            throw new IllegalArgumentException("Current requirements version does not match history");
        }
        OpportunityRequirementSet current = state.requirementHistory().get(state.requirementHistory().size() - 1);
        if (!current.requirements().equals(state.requirements())) {
            throw new IllegalArgumentException("Current requirements differ from latest snapshot");
        }
        long previousTransitionRevision = 0;
        OpportunityStatus lastStatus = OpportunityStatus.DRAFT;
        for (OpportunityTransition transition : state.transitions()) {
            if (transition.revision() <= previousTransitionRevision
                    || transition.revision() > state.revision()
                    || transition.from() != lastStatus) {
                throw new IllegalArgumentException("Invalid opportunity transition history");
            }
            previousTransitionRevision = transition.revision();
            lastStatus = transition.to();
        }
        if (lastStatus != state.status()) {
            throw new IllegalArgumentException("Current status differs from transition history");
        }
        if (state.expiresAt() != null && !state.expiresAt().isAfter(state.createdAt())) {
            throw new IllegalArgumentException("Invalid persisted expiry");
        }
        Opportunity value = new Opportunity(state.id(), state.tenantId(), state.ownerSubjectId(),
                state.owningOrganizationId(), state.type(), state.title(), state.summary(),
                state.visibility(), state.createdAt(), state.expiresAt(), first.requirements());
        value.requirements.clear();
        for (OpportunityRequirement requirement : state.requirements()) {
            if (value.requirements.putIfAbsent(requirement.code(), requirement) != null) {
                throw new IllegalArgumentException("Duplicate persisted requirement code");
            }
        }
        value.status = state.status();
        value.revision = state.revision();
        value.requirementsVersion = state.requirementsVersion();
        value.transitions.clear();
        value.transitions.addAll(state.transitions());
        value.requirementHistory.clear();
        value.requirementHistory.addAll(state.requirementHistory());
        return value;
    }

    public OpportunityState snapshot() {
        return new OpportunityState(id, tenantId, ownerSubjectId, owningOrganizationId, type,
                title, summary, visibility, status, createdAt, expiresAt, revision,
                requirementsVersion, List.copyOf(requirements.values()), transitions, requirementHistory);
    }

    public OpportunityId id() { return id; }
    public UUID tenantId() { return tenantId; }
    public UUID ownerSubjectId() { return ownerSubjectId; }
    public UUID owningOrganizationId() { return owningOrganizationId; }
    public OpportunityType type() { return type; }
    public String title() { return title; }
    public String summary() { return summary; }
    public OpportunityVisibility visibility() { return visibility; }
    public OpportunityStatus status() { return status; }
    public Instant createdAt() { return createdAt; }
    public Instant expiresAt() { return expiresAt; }
    public long revision() { return revision; }
    public long requirementsVersion() { return requirementsVersion; }
    public Map<String, OpportunityRequirement> requirements() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(requirements));
    }
    public List<OpportunityTransition> transitions() { return List.copyOf(transitions); }
    public List<OpportunityRequirementSet> requirementHistory() { return List.copyOf(requirementHistory); }
    public OpportunityRequirementSet requirementsAtVersion(long version) {
        return requirementHistory.stream().filter(snapshot -> snapshot.version() == version).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown requirements version: " + version));
    }
}
