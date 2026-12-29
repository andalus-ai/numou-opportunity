package tech.kayys.numou.opportunity.postgres;

/** Serialization boundary for durable idempotency receipts; implementations must be versioned. */
public interface CommandResultCodec {
    String encode(Object value);
    <T> T decode(String payload, Class<T> resultType);
}