package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Reviewer disclosure attached to one evaluation; conflict policy/recusal authority is external. */
public record ReviewerConflictDeclaration(
        UUID reviewerSubjectId, Status status, String rationale, Instant declaredAt) {
    public enum Status { DECLARED, CLEARED_BY_AUTHORIZED_REVIEW }

    public ReviewerConflictDeclaration {
        Objects.requireNonNull(reviewerSubjectId, "reviewerSubjectId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(declaredAt, "declaredAt");
        rationale = rationale == null ? "" : rationale.strip();
        if (status == Status.DECLARED && rationale.isBlank()) {
            throw new IllegalArgumentException("A declared conflict requires rationale");
        }
    }
}
