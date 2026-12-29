package tech.kayys.numou.opportunity.postgres;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.opportunity.domain.*;

class JacksonOpportunityCodecTest {
    @Test void roundTripsOpportunityUsingExplicitVersionedState() {
        Instant now = Instant.parse("2026-12-29T04:00:00Z");
        UUID tenant = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        Opportunity original = Opportunity.draft(OpportunityId.newId(), tenant, owner, null,
                OpportunityType.of("capital-seeking"), "Find a partner", "Summary",
                OpportunityVisibility.PUBLIC, now, now.plusSeconds(3600),
                List.of(new OpportunityRequirement("experience", "Operating experience", true)));
        original.reviseRequirements(List.of(
                new OpportunityRequirement("capital", "Capital range", false)), now.plusSeconds(30), 0);
        original.transitionTo(OpportunityStatus.SUBMITTED_FOR_REVIEW, owner, now.plusSeconds(60), "Submitted", 1);

        JacksonOpportunityCodec codec = new JacksonOpportunityCodec();
        String payload = codec.encode(original);
        Opportunity restored = codec.decode(payload, codec.schemaVersion());

        assertEquals(original.snapshot(), restored.snapshot());
        assertEquals(1, codec.schemaVersion());
    }

    @Test void rejectsUnsupportedSchemaVersion() {
        JacksonOpportunityCodec codec = new JacksonOpportunityCodec();
        assertThrows(JdbcPersistenceException.class, () -> codec.decode("{}", 99));
    }

    @Test void rejectsMalformedOrInvariantBreakingPayload() {
        JacksonOpportunityCodec codec = new JacksonOpportunityCodec();
        assertThrows(JdbcPersistenceException.class, () -> codec.decode("{", 1));
    }
}
