package tech.kayys.numou.opportunity.application;

import java.util.Objects;
import java.util.UUID;

/** Result returned by the command boundary; replayed results have the original command identity. */
public record CommandResult<T>(UUID commandId, T value, boolean replayed) {
    public CommandResult {
        Objects.requireNonNull(commandId, "commandId");
        Objects.requireNonNull(value, "value");
    }
}
