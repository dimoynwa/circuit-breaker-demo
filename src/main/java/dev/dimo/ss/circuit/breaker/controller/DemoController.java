package dev.dimo.ss.circuit.breaker.controller;

import dev.dimo.ss.circuit.breaker.model.Resource;
import dev.dimo.ss.circuit.breaker.service.ResourceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DemoController {

  private final ResourceService service;

  @GetMapping("/resource")
  public Resource getResource() {
    return service.getResource();
  }

  @GetMapping("/rate-limit")
  @RateLimiter(name = "demo", fallbackMethod = "rateLimitFallback")
  public Resource rateLimitedResource() {
    return new Resource();
  }

  private Resource rateLimitFallback(RequestNotPermitted rnp) {
    Resource resource = new Resource();
    resource.setId(1892);
    resource.setName("Dimo");
    return resource;
  }

  @GetMapping("/time-limit")
  public CompletableFuture<Resource> timeLimiterResource() {
    return service.slowResource();
  }
}
