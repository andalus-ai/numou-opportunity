package tech.kayys.numou.opportunity.domain;

import java.util.Locale;
import java.util.Objects;

/** Extensible registry key; industry-specific and akad-specific values are not hardcoded here. */
public record OpportunityType(String code) {
    public OpportunityType {
        Objects.requireNonNull(code, "code");
        code = code.strip().toLowerCase(Locale.ROOT);
        if (code.isBlank() || !code.matches("[a-z0-9][a-z0-9._-]{1,63}")) {
            throw new IllegalArgumentException("Opportunity type code must be a stable 2-64 character key");
        }
    }

    public static OpportunityType of(String code) {
        return new OpportunityType(code);
    }
}
