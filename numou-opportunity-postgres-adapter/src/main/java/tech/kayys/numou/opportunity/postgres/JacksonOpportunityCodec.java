package tech.kayys.numou.opportunity.postgres;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import tech.kayys.numou.opportunity.domain.Opportunity;
import tech.kayys.numou.opportunity.domain.OpportunityState;

/** Stable JSON codec for Opportunity aggregate state; unknown fields are rejected deliberately. */
public final class JacksonOpportunityCodec implements AggregateCodec<Opportunity> {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    private final ObjectMapper mapper;

    public JacksonOpportunityCodec() {
        this(new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
    }

    JacksonOpportunityCodec(ObjectMapper mapper) {
        this.mapper = mapper.copy();
    }

    @Override public int schemaVersion() { return CURRENT_SCHEMA_VERSION; }

    @Override
    public String encode(Opportunity aggregate) {
        try {
            return mapper.writeValueAsString(aggregate.snapshot());
        } catch (JsonProcessingException exception) {
            throw new JdbcPersistenceException("Unable to encode Opportunity aggregate", exception);
        }
    }

    @Override
    public Opportunity decode(String payload, int schemaVersion) {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new JdbcPersistenceException("Unsupported Opportunity schema version: " + schemaVersion);
        }
        try {
            return Opportunity.reconstitute(mapper.readValue(payload, OpportunityState.class));
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new JdbcPersistenceException("Unable to decode Opportunity aggregate", exception);
        }
    }
}
