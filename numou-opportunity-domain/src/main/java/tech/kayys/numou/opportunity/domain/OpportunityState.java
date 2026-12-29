package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Explicit persistence state for the Opportunity aggregate.
 * This is a domain-owned reconstitution contract, not a Java-serialization snapshot.
 */
public record OpportunityState(
        OpportunityId id,
        UUID tenantId,
        UUID ownerSubjectId,
        UUID owningOrganizationId,
        OpportunityType type,
        String title,
        String summary,
        OpportunityVisibility visibility,
        OpportunityStatus status,
        Instant createdAt,
        Instant expiresAt,
        long revision,
        long requirementsVersion,
        List<OpportunityRequirement> requirements,
        List<OpportunityTransition> transitions,
        List<OpportunityRequirementSet> requirementHistory) {
    public OpportunityState {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(ownerSubjectId, "ownerSubjectId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        transitions = List.copyOf(Objects.requireNonNull(transitions, "transitions"));
        requirementHistory = List.copyOf(Objects.requireNonNull(requirementHistory, "requirementHistory"));
        if (revision < 0 || requirementsVersion < 1) {
            throw new IllegalArgumentException("Invalid opportunity revision metadata");
        }
    }
}
