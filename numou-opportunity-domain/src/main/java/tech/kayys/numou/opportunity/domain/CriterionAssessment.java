package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** A reviewer's assessment of one criterion in the application's pinned requirement snapshot. */
public record CriterionAssessment(
        String criterionCode, Outcome outcome, UUID reviewerSubjectId, Instant assessedAt,
        String rationale, List<EvidenceReference> evidence) {
    public enum Outcome { MET, NOT_MET, NEEDS_CLARIFICATION }

    public CriterionAssessment {
        Objects.requireNonNull(criterionCode, "criterionCode");
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(reviewerSubjectId, "reviewerSubjectId");
        Objects.requireNonNull(assessedAt, "assessedAt");
        criterionCode = criterionCode.strip();
        rationale = rationale == null ? "" : rationale.strip();
        evidence = List.copyOf(Objects.requireNonNull(evidence, "evidence"));
        if (criterionCode.isBlank()) throw new IllegalArgumentException("Criterion code is required");
    }
}
