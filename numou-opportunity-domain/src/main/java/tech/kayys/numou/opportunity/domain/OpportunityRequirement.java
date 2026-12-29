package tech.kayys.numou.opportunity.domain;

import java.util.Objects;

/** A criterion in a versioned opportunity requirement set; not proof that an applicant satisfies it. */
public record OpportunityRequirement(String code, String description, boolean mandatory) {
    public OpportunityRequirement {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(description, "description");
        code = code.strip();
        description = description.strip();
        if (code.isBlank()) throw new IllegalArgumentException("Requirement code is required");
        if (description.isBlank()) throw new IllegalArgumentException("Requirement description is required");
    }
}
