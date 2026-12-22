package com.rubsaltech.smartdine;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base for tests that need a real Postgres (Hibernate's {@code @TenantId}
 * discriminator multitenancy and the jsonb/partial-index schema aren't
 * faithfully reproducible on H2).
 *
 * <p>By default a throw-away Postgres is started in Docker (Testcontainers; this is what CI does).
 * Without Docker, point the tests at an existing EMPTY database instead:
 * {@code SMARTDINE_TEST_DB_URL=jdbc:postgresql://localhost:5432/smartdine_it}
 * (+ {@code SMARTDINE_TEST_DB_USER}, {@code SMARTDINE_TEST_DB_PASSWORD}). Never use a real database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static final String EXTERNAL_URL = System.getenv("SMARTDINE_TEST_DB_URL");

    /** Started once for all integration test classes; Testcontainers' Ryuk removes it when the JVM exits. */
    static final PostgreSQLContainer<?> POSTGRES = EXTERNAL_URL == null || EXTERNAL_URL.isBlank()
            ? new PostgreSQLContainer<>("postgres:16-alpine")
            : null;

    static {
        if (POSTGRES != null) {
            POSTGRES.start();
        }
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        if (POSTGRES != null) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
        } else {
            registry.add("spring.datasource.url", () -> EXTERNAL_URL);
            registry.add("spring.datasource.username", () -> envOr("SMARTDINE_TEST_DB_USER", "postgres"));
            registry.add("spring.datasource.password", () -> envOr("SMARTDINE_TEST_DB_PASSWORD", ""));
        }
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null ? fallback : v;
    }
}
