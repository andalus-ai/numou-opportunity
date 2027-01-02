package tech.kayys.numou.opportunity.postgres;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.util.Objects;
import java.util.function.Function;

/** Generic typed JSON codec; aggregate-specific state and reconstitution remain domain-owned. */
public final class JacksonAggregateCodec<T, S> implements AggregateCodec<T> {
    private final int schemaVersion;
    private final Class<S> stateType;
    private final Function<T, S> snapshot;
    private final Function<S, T> reconstitute;
    private final ObjectMapper mapper;

    public JacksonAggregateCodec(int schemaVersion, Class<S> stateType,
            Function<T, S> snapshot, Function<S, T> reconstitute) {
        this(schemaVersion, stateType, snapshot, reconstitute, defaultMapper());
    }

    JacksonAggregateCodec(int schemaVersion, Class<S> stateType, Function<T, S> snapshot,
            Function<S, T> reconstitute, ObjectMapper mapper) {
        if (schemaVersion < 1) throw new IllegalArgumentException("Schema version must be positive");
        this.schemaVersion = schemaVersion;
        this.stateType = Objects.requireNonNull(stateType);
        this.snapshot = Objects.requireNonNull(snapshot);
        this.reconstitute = Objects.requireNonNull(reconstitute);
        this.mapper = Objects.requireNonNull(mapper).copy();
    }

    private static ObjectMapper defaultMapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    @Override public int schemaVersion() { return schemaVersion; }

    @Override public String encode(T aggregate) {
        try {
            return mapper.writeValueAsString(snapshot.apply(Objects.requireNonNull(aggregate)));
        } catch (JsonProcessingException exception) {
            throw new JdbcPersistenceException("Unable to encode aggregate state", exception);
        }
    }

    @Override public T decode(String payload, int requestedVersion) {
        if (requestedVersion != schemaVersion) {
            throw new JdbcPersistenceException("Unsupported aggregate schema version: " + requestedVersion);
        }
        try {
            return reconstitute.apply(mapper.readValue(payload, stateType));
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new JdbcPersistenceException("Unable to decode aggregate state", exception);
        }
    }
}
