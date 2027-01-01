package com.ai.ml.weka.fraud.support;

import com.ai.ml.weka.fraud.infrastructure.config.InitialAdminProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

/** Database of the integration tests: a disposable PostgreSQL that starts without users. */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {
    private static final String POSTGRES_IMAGE = "postgres:18-alpine";
    private static final List<String> INITIAL_ADMIN_FIELDS = List.of("name", "username", "password", "email");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(POSTGRES_IMAGE);
    }

    /** Blanks the initial administrator, overriding any value from .env. */
    @Bean
    DynamicPropertyRegistrar noInitialAdmin() {
        return registry -> INITIAL_ADMIN_FIELDS.forEach(field -> registry.add(
            InitialAdminProperties.PREFIX + "." + field,
            () -> ""));
    }
}
