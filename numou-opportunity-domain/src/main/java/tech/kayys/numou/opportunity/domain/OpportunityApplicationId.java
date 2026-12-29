package tech.kayys.numou.opportunity.domain;

import java.util.Objects;
import java.util.UUID;

public record OpportunityApplicationId(UUID value) {
    public OpportunityApplicationId { Objects.requireNonNull(value, "value"); }
    public static OpportunityApplicationId newId() { return new OpportunityApplicationId(UUID.randomUUID()); }
}
