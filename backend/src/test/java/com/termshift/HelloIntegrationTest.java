package com.termshift;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.termshift.hello.HelloController.HelloResponse;

/**
 * Boots the whole app against a real PostgreSQL started by Testcontainers.
 * Flyway runs the migrations, then we call the endpoints over HTTP.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HelloIntegrationTest {

    @Container
    @ServiceConnection // points spring.datasource.* at this container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    TestRestTemplate http;

    @Test
    void helloReadsGreetingFromDatabase() {
        ResponseEntity<HelloResponse> res = http.getForEntity("/api/hello", HelloResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().message()).isEqualTo("Hello from TermShift");
        assertThat(res.getBody().databaseTime()).isNotNull();
    }

    @Test
    void healthIsUp() {
        ResponseEntity<String> res = http.getForEntity("/actuator/health", String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).contains("\"status\":\"UP\"");
    }
}
