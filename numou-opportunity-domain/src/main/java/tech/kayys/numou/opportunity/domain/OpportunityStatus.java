package tech.kayys.numou.opportunity.domain;

public enum OpportunityStatus {
    DRAFT,
    SUBMITTED_FOR_REVIEW,
    APPROVED_FOR_PUBLICATION,
    PUBLISHED,
    RECEIVING_INTEREST,
    SCREENING,
    SHORTLISTED,
    REFERRED_TO_DEAL,
    CONVERTED,
    FULFILLED,
    WITHDRAWN,
    REJECTED,
    EXPIRED,
    CLOSED;

    public boolean terminal() {
        return switch (this) {
            case REFERRED_TO_DEAL, CONVERTED, FULFILLED, WITHDRAWN, REJECTED, EXPIRED, CLOSED -> true;
            default -> false;
        };
    }
}
