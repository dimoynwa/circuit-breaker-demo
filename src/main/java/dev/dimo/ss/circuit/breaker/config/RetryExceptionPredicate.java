package dev.dimo.ss.circuit.breaker.config;

import java.util.function.Predicate;

public class RetryExceptionPredicate implements Predicate<Throwable> {

  @Override
  public boolean test(Throwable throwable) {
    return false;
  }
}
