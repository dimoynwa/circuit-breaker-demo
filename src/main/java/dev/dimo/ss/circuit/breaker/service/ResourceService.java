package dev.dimo.ss.circuit.breaker.service;

import dev.dimo.ss.circuit.breaker.model.Resource;
import dev.dimo.ss.circuit.breaker.rest.ResourceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import io.github.resilience4j.timelimiter.annotation.TimeLimiter;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class ResourceService {

  private final ResourceClient resourceClient;

  public Resource getResource() {
    return resourceClient.getResource();
  }

  @TimeLimiter(name = "demo")
  public CompletableFuture<Resource> slowResource() {
    return CompletableFuture.supplyAsync(() -> {
      try {
        Thread.sleep(5000); // Simulate a 5-second delay
        Resource resource = new Resource();
        resource.setId(1914);
        resource.setName("Slow Resource");
        System.out.println("Task finished");
        return resource;
      } catch (InterruptedException e) {
        throw new RuntimeException("Task Interrupted", e);
      }
    });
  }
}
