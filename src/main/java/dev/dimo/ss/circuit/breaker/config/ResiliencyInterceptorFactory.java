package dev.dimo.ss.circuit.breaker.config;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;

@Component
@RequiredArgsConstructor
public class ResiliencyInterceptorFactory {

  final CircuitBreakerRegistry circuitBreakerRegistry;
  final TimeLimiterRegistry timeLimiterRegistry;
  final RetryRegistry retryRegistry;

  public ClientHttpRequestInterceptor decorate(String name) {
    CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(name);
    TimeLimiter timeLimiter = timeLimiterRegistry.timeLimiter(name);
    Retry retry = retryRegistry.retry(name);

    return ((request, body, execution) ->
      execution.execute(request, body));

  }

  public ClientHttpResponse execute(HttpRequest request, byte[] bytes, ClientHttpRequestExecution execution) {
    try {
      return execution.execute(request, bytes);
    } catch (Exception e) {
      throw new RuntimeException();
    }
  }
}
