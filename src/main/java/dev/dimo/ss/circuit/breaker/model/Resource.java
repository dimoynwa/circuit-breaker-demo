package dev.dimo.ss.circuit.breaker.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class Resource {
  int id;
  String name;
}
