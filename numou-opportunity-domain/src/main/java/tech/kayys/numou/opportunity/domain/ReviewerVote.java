package tech.kayys.numou.opportunity.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable, auditable reviewer vote on an eligibility evaluation. */
public record ReviewerVote(UUID reviewerSubjectId, EligibilityEvaluation.Vote vote,
                           Instant castAt, String rationale) {
    public ReviewerVote {
        Objects.requireNonNull(reviewerSubjectId, "reviewerSubjectId");
        Objects.requireNonNull(vote, "vote");
        Objects.requireNonNull(castAt, "castAt");
        rationale = rationale == null ? "" : rationale.strip();
    }
}
