package tech.kayys.numou.opportunity.domain;

import java.util.Objects;
import java.util.UUID;

public record ExpressionOfInterestId(UUID value) {
    public ExpressionOfInterestId { Objects.requireNonNull(value, "value"); }
    public static ExpressionOfInterestId newId() { return new ExpressionOfInterestId(UUID.randomUUID()); }
}
