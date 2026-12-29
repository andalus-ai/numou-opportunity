package tech.kayys.numou.opportunity.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OpportunityTest {
    private static final Instant NOW = Instant.parse("2026-12-29T04:00:00Z");
    private final UUID tenant = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID reviewer = UUID.randomUUID();

    private Opportunity draft() {
        return Opportunity.draft(OpportunityId.newId(), tenant, owner, null,
                OpportunityType.of("capital-seeking"), "Find a business partner",
                "A structured business-formation opportunity", OpportunityVisibility.PUBLIC,
                NOW, NOW.plusSeconds(86_400),
                List.of(new OpportunityRequirement("experience", "Relevant operating experience", true)));
    }

    @Test void createsDraftWithVersionedRequirements() {
        Opportunity opportunity = draft();
        assertEquals(OpportunityStatus.DRAFT, opportunity.status());
        assertEquals(0, opportunity.revision());
        assertEquals(1, opportunity.requirementsVersion());
        assertTrue(opportunity.requirements().containsKey("experience"));
    }

    @Test void followsExplicitPublicationLifecycle() {
        Opportunity opportunity = draft();
        opportunity.transitionTo(OpportunityStatus.SUBMITTED_FOR_REVIEW, owner, NOW.plusSeconds(1), "", 0);
        opportunity.transitionTo(OpportunityStatus.APPROVED_FOR_PUBLICATION, reviewer, NOW.plusSeconds(2), "Approved", 1);
        opportunity.transitionTo(OpportunityStatus.PUBLISHED, reviewer, NOW.plusSeconds(3), "", 2);
        assertEquals(OpportunityStatus.PUBLISHED, opportunity.status());
        assertEquals(3, opportunity.revision());
        assertEquals(3, opportunity.transitions().size());
    }

    @Test void cannotPublishWithoutReviewApproval() {
        Opportunity opportunity = draft();
        assertThrows(IllegalStateException.class, () -> opportunity.transitionTo(
                OpportunityStatus.PUBLISHED, owner, NOW, "", 0));
    }

    @Test void requirementRevisionCreatesNewVersionAndRejectsDuplicates() {
        Opportunity opportunity = draft();
        opportunity.reviseRequirements(List.of(
                new OpportunityRequirement("capital", "State intended funding range", false)), NOW.plusSeconds(60), 0);
        assertEquals(2, opportunity.requirementsVersion());
        assertEquals(1, opportunity.revision());
        assertEquals(1, opportunity.requirementsAtVersion(1).requirements().size());
        assertEquals("experience", opportunity.requirementsAtVersion(1).requirements().getFirst().code());
        assertEquals(NOW.plusSeconds(60), opportunity.requirementsAtVersion(2).effectiveAt());
        assertThrows(IllegalArgumentException.class, () -> opportunity.reviseRequirements(List.of(
                new OpportunityRequirement("x", "First", true),
                new OpportunityRequirement("x", "Duplicate", false)), NOW.plusSeconds(120), 1));
        assertEquals(2, opportunity.requirementsVersion());
        assertTrue(opportunity.requirements().containsKey("capital"));
    }

    @Test void staleRevisionIsRejected() {
        Opportunity opportunity = draft();
        assertThrows(IllegalStateException.class, () -> opportunity.reviseContent(
                "Changed", "", OpportunityVisibility.NETWORK, null, 1));
    }

    @Test void terminalOpportunityCannotBeModified() {
        Opportunity opportunity = draft();
        opportunity.transitionTo(OpportunityStatus.WITHDRAWN, owner, NOW, "Owner withdrew", 0);
        assertTrue(opportunity.status().terminal());
        assertThrows(IllegalStateException.class, () -> opportunity.reviseContent(
                "Changed", "", OpportunityVisibility.PUBLIC, null, 1));
    }

    @Test void expiryMustBeAfterCreationAndCannotPublishAfterExpiry() {
        assertThrows(IllegalArgumentException.class, () -> Opportunity.draft(
                OpportunityId.newId(), tenant, owner, null, OpportunityType.of("collaboration"),
                "Title", "", OpportunityVisibility.PUBLIC, NOW, NOW, List.of()));
        Opportunity opportunity = Opportunity.draft(OpportunityId.newId(), tenant, owner, null,
                OpportunityType.of("collaboration"), "Title", "", OpportunityVisibility.PUBLIC,
                NOW, NOW.plusSeconds(10), List.of());
        opportunity.transitionTo(OpportunityStatus.SUBMITTED_FOR_REVIEW, owner, NOW.plusSeconds(1), "", 0);
        opportunity.transitionTo(OpportunityStatus.APPROVED_FOR_PUBLICATION, reviewer, NOW.plusSeconds(2), "", 1);
        assertThrows(IllegalStateException.class, () -> opportunity.transitionTo(
                OpportunityStatus.PUBLISHED, reviewer, NOW.plusSeconds(10), "", 2));
    }

    @Test void exposedCollectionsAreImmutable() {
        Opportunity opportunity = draft();
        assertThrows(UnsupportedOperationException.class, () -> opportunity.requirements().clear());
        assertThrows(UnsupportedOperationException.class, () -> opportunity.transitions().clear());
    }
}
