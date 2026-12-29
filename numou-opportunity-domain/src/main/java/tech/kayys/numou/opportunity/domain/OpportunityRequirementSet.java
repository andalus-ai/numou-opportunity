package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** Immutable, revision-pinned criteria snapshot used by applications and evaluations. */
public record OpportunityRequirementSet(
        long version, Instant effectiveAt, List<OpportunityRequirement> requirements) {
    public OpportunityRequirementSet {
        if (version < 1) throw new IllegalArgumentException("Requirement version must be positive");
        Objects.requireNonNull(effectiveAt, "effectiveAt");
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        var codes = new HashSet<String>();
        for (OpportunityRequirement requirement : requirements) {
            Objects.requireNonNull(requirement, "requirement");
            if (!codes.add(requirement.code())) {
                throw new IllegalArgumentException("Duplicate requirement code: " + requirement.code());
            }
        }
    }
}
