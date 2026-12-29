package tech.kayys.numou.opportunity.postgres;

/** Explicit, versioned serialization boundary; implementations must use a stable wire format. */
public interface AggregateCodec<T> {
    int schemaVersion();
    String encode(T aggregate);
    T decode(String payload, int schemaVersion);
}
