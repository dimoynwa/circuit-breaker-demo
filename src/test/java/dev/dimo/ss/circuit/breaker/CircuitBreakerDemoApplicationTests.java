package dev.dimo.ss.circuit.breaker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.http.Body;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.contract.wiremock.AutoConfigureWireMock;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

import io.restassured.RestAssured;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWireMock(port = 8888)
class CircuitBreakerDemoApplicationTests {

  private static final String SIMPLE_BODY = "{ \"id\": 1914, \"name\": \"Dimo\" }";

  @Autowired
  private WireMockServer wireMockServer;

  @LocalServerPort
  int port;

  @BeforeEach
  void setUp() {
    WireMock.configureFor(8888);
    RestAssured.port = port;
  }

  @Test
  void testRetry() {
    WireMock.stubFor(WireMock.get("/resource").willReturn(
        WireMock.aResponse().withStatus(408)
            .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .withResponseBody(Body.fromJsonBytes(SIMPLE_BODY.getBytes()))));

    RestAssured.given()
        .contentType(MediaType.APPLICATION_JSON_VALUE)
        .get("/api/resource")
        .prettyPeek()
        .then()
        .assertThat()
        .statusCode(500);
  }

  @Test
  void testTimeout() {
    WireMock.stubFor(WireMock.get("/resource").willReturn(
        WireMock.aResponse().withStatus(200)
            .withFixedDelay(11000)
            .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .withResponseBody(Body.fromJsonBytes(SIMPLE_BODY.getBytes()))));

    RestAssured.given()
        .contentType(MediaType.APPLICATION_JSON_VALUE)
        .get("/api/resource")
        .prettyPeek()
        .then()
        .assertThat()
        .statusCode(500);

  }

  @Test
  void testOk() {
    WireMock.stubFor(WireMock.get("/resource").willReturn(
        WireMock.aResponse().withStatus(200)
            .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .withResponseBody(Body.fromJsonBytes(SIMPLE_BODY.getBytes()))));

    RestAssured.given()
        .contentType(MediaType.APPLICATION_JSON_VALUE)
        .get("/api/resource")
        .prettyPeek()
        .then()
        .assertThat()
        .statusCode(200);
  }

  @Test
  void testCircuitBreakerFailureRate() {
    List<Boolean> responses = new LinkedList<>();
    responses.add(true);
    responses.add(true);
    responses.add(false);
    responses.add(false);

    Collections.shuffle(responses);
    responses.add(false);

    responses.forEach(response -> {
      if (!response) {
        wireMockServer.stop();
      } else {
        wireMockServer.start();
        WireMock.stubFor(WireMock.get("/resource").willReturn(
            WireMock.aResponse().withStatus(200)
                .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .withResponseBody(Body.fromJsonBytes(SIMPLE_BODY.getBytes()))));
      }

      RestAssured.given()
          .contentType(MediaType.APPLICATION_JSON_VALUE)
          .get("/api/resource")
          .prettyPeek()
          .then()
          .assertThat()
          .statusCode(response ? 200 : 500);
    });

    wireMockServer.start();
    RestAssured.given()
        .contentType(MediaType.APPLICATION_JSON_VALUE)
        .get("/api/resource")
        .prettyPeek()
        .then()
        .assertThat()
        .statusCode(500);
  }

  @Test
  void testCircuitBreakerSlowCallRate() {
    List<Boolean> responses = new LinkedList<>();
    responses.add(true);
    responses.add(true);
    responses.add(false);
    responses.add(false);

    Collections.shuffle(responses);
    responses.add(false);

    responses.forEach(response -> {
      WireMock.stubFor(WireMock.get("/resource").willReturn(
          WireMock.aResponse().withStatus(200)
              .withFixedDelay(response ? 10 : 2000)
              .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
              .withResponseBody(Body.fromJsonBytes(SIMPLE_BODY.getBytes()))));

      RestAssured.given()
          .contentType(MediaType.APPLICATION_JSON_VALUE)
          .get("/api/resource")
          .prettyPeek()
          .then()
          .assertThat()
          .statusCode(200);
    });

    RestAssured.given()
        .contentType(MediaType.APPLICATION_JSON_VALUE)
        .get("/api/resource")
        .prettyPeek()
        .then()
        .assertThat()
        .statusCode(500);
  }

  @Test
  void testBulkHead() {
    WireMock.stubFor(WireMock.get("/resource").willReturn(
        WireMock.aResponse().withStatus(200)
            .withFixedDelay(3000)
            .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .withResponseBody(Body.fromJsonBytes(SIMPLE_BODY.getBytes()))));

    try (ExecutorService executorService = Executors.newFixedThreadPool(10)) {
      List<Instant> statuses = new CopyOnWriteArrayList<>();
      CyclicBarrier cyclicBarrier = new CyclicBarrier(10);

      IntStream.range(0, 10).forEach(idx ->
          executorService.execute(() -> {
            try {
              int status = callServiceTask(cyclicBarrier);
              statuses.add(Instant.now());
            } catch (Exception e) {
              throw new RuntimeException(e);
            }
          }));

      executorService.awaitTermination(30, TimeUnit.SECONDS);
      System.out.println("Dates " + statuses);

    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }

  }

  @Test
  void testRateLimit() {
    WireMock.stubFor(WireMock.get("/resource").willReturn(
        WireMock.aResponse().withStatus(200)
            .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .withResponseBody(Body.fromJsonBytes(SIMPLE_BODY.getBytes()))));

    List<Integer> statuses = new ArrayList<>(20);

    for (int i = 0; i < 20; i++) {
      int statusCode = RestAssured.given()
          .contentType(MediaType.APPLICATION_JSON_VALUE)
          .get("/api/resource")
          .prettyPeek()
          .then()
          .extract().statusCode();
      statuses.add(statusCode);
    }

    assertEquals(5, statuses.stream().filter(s -> s.equals(200)).toList().size());
  }

  @Test
  void testRateLimitAnnotation() {
    List<Integer> statuses = new ArrayList<>(20);
    for (int i = 0; i < 20; i++) {
      int statusCode = RestAssured.given()
          .contentType(MediaType.APPLICATION_JSON_VALUE)
          .get("/api/rate-limit")
          .prettyPeek()
          .then()
          .extract().statusCode();
      statuses.add(statusCode);
    }

    assertEquals(5, statuses.stream().filter(s -> s.equals(200)).toList().size());
  }

  @Test
  void testTimeLimitAnnotation() {
    RestAssured.given()
        .contentType(MediaType.APPLICATION_JSON_VALUE)
        .get("/api/time-limit")
        .prettyPeek()
        .then()
        .statusCode(500);

    try {
      Thread.sleep(10000);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  private int callServiceTask(CyclicBarrier cyclicBarrier) throws BrokenBarrierException, InterruptedException {
    cyclicBarrier.await();
    return RestAssured.given()
        .contentType(MediaType.APPLICATION_JSON_VALUE)
        .get("/api/resource")
        .prettyPeek()
        .then()
        .extract()
        .statusCode();
  }

}
