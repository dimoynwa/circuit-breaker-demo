package dev.dimo.ss.circuit.breaker.rest;

import dev.dimo.ss.circuit.breaker.model.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange(accept = MediaType.APPLICATION_JSON_VALUE, contentType = MediaType.APPLICATION_JSON_VALUE)
public interface ResourceClient {

  @GetExchange(value = "/resource", accept = MediaType.APPLICATION_JSON_VALUE)
  Resource getResource();

}
