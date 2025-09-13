package dev.dimo.ss.circuit.breaker.config;

import dev.dimo.ss.circuit.breaker.rest.ResourceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4jBulkheadProvider;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class RestConfig {

  @Bean
  RestClient.Builder restClientBuilder() {
    return RestClient.builder();
  }

  @Bean
  ResourceClient resourceClient(@Value("${resource.url}") String url,
      RestClient.Builder restClientBuilder,
      ResiliencyRequestInterceptorFactory requestInterceptorFactory) {
    RestClient restClient = restClientBuilder.baseUrl(url)
        .requestInterceptor(requestInterceptorFactory.decorate("resource-client"))
        .requestFactory(new HttpComponentsClientHttpRequestFactory())
        .build();

    RestClientAdapter adapter = RestClientAdapter.create(restClient);
    HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();
    return factory.createClient(ResourceClient.class);
  }

}
