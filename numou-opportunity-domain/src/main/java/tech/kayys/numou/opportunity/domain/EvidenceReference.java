package tech.kayys.numou.opportunity.domain;

import java.util.Objects;

/** Opaque reference to evidence owned by a document or evidence capability; never stores file bytes. */
public record EvidenceReference(String source, String reference, String label) {
    public EvidenceReference {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(reference, "reference");
        source = source.strip();
        reference = reference.strip();
        label = label == null ? "" : label.strip();
        if (source.isBlank() || reference.isBlank()) throw new IllegalArgumentException("Evidence source and reference are required");
    }
}
