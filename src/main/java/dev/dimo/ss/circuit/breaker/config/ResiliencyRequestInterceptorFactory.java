package dev.dimo.ss.circuit.breaker.config;

import lombok.RequiredArgsConstructor;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;

import java.io.IOException;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class ResiliencyRequestInterceptorFactory {

  final CircuitBreakerFactory<Resilience4JConfigBuilder.Resilience4JCircuitBreakerConfiguration,
      Resilience4JConfigBuilder> circuitBreakerRegistry;

  final RetryRegistry retryRegistry;
  final RateLimiterRegistry rateLimiterRegistry;

  public ClientHttpRequestInterceptor decorate(String name) {
    return ((request, body, execution) -> {
      CircuitBreaker circuitBreaker = circuitBreakerRegistry.create(name);
      Retry retry = retryRegistry.retry(name);
      RateLimiter rateLimiter = rateLimiterRegistry.rateLimiter(name);

      return rateLimiter.executeSupplier(() ->
          retry.executeSupplier(() ->
          circuitBreaker.run(this.execute(request, body, execution))));
    });
  }

  private Supplier<ClientHttpResponse> execute(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) {
    return () -> {
      try {
        return execution.execute(request, body);
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    };
  }
}
