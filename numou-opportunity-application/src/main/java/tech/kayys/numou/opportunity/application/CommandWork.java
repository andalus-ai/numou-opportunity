package tech.kayys.numou.opportunity.application;

@FunctionalInterface
public interface CommandWork<T> {
    T execute(CommandTransaction transaction);
}
