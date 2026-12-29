package tech.kayys.numou.opportunity.domain;

import java.util.Locale;
import java.util.Objects;

/** Contextual capacity in one opportunity; not a global identity role or authorization grant. */
public record ParticipantCapacity(String code) {
    public ParticipantCapacity {
        Objects.requireNonNull(code, "code");
        code = code.strip().toLowerCase(Locale.ROOT);
        if (code.isBlank() || !code.matches("[a-z0-9][a-z0-9._-]{1,63}")) {
            throw new IllegalArgumentException("Participant capacity must be a stable 2-64 character key");
        }
    }

    public static ParticipantCapacity of(String code) {
        return new ParticipantCapacity(code);
    }
}
