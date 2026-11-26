package com.termshift.hello;

import java.time.OffsetDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Walking-skeleton endpoint. It reads a row that Flyway inserted, so a
 * successful response proves the whole chain works: web -> API -> database.
 */
@RestController
@RequestMapping("/api")
public class HelloController {

    private final JdbcTemplate jdbc;

    public HelloController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/hello")
    public HelloResponse hello() {
        String message = jdbc.queryForObject("SELECT message FROM greeting WHERE id = 1", String.class);
        OffsetDateTime now = jdbc.queryForObject("SELECT now()", OffsetDateTime.class);
        return new HelloResponse(message, now);
    }

    public record HelloResponse(String message, OffsetDateTime databaseTime) {
    }
}
