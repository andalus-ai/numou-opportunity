package tech.kayys.numou.opportunity.domain;

import java.util.Objects;
import java.util.UUID;

/** Stable opportunity identifier; independent of any external person or organization ID. */
public record OpportunityId(UUID value) {
    public OpportunityId {
        Objects.requireNonNull(value, "value");
    }

    public static OpportunityId newId() {
        return new OpportunityId(UUID.randomUUID());
    }

    public static OpportunityId of(String value) {
        return new OpportunityId(UUID.fromString(value));
    }
}
