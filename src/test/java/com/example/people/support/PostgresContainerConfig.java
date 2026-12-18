package com.example.people.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Integration tests run against the same database engine as production (PostgreSQL 17), not an in-memory substitute.
 * The container is started once and shared by every test class that uses the same Spring context.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresContainerConfig {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
        return new PostgreSQLContainer<>("postgres:17")
                // same driver setting as the "postgres" profile: JDBC batches become multi-row INSERTs
                .withUrlParam("reWriteBatchedInserts", "true");
    }
}
