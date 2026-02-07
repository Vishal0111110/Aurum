package com.example.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * DatabaseConfiguration - JPA and Transaction Management Configuration
 * 
 * Configuration includes:
 * - JPA repositories enabled with base package scanning
 * - Transaction management enabled for @Transactional support
 * - ACID guarantees for all transactional operations
 * 
 * SOLID: Dependency Injection - repositories provided by Spring
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.example.domain.repository")
@EnableTransactionManagement
public class DatabaseConfiguration {
    // Configuration class for database and JPA
    // Actual configuration is handled by Spring Boot auto-configuration
    // with overrides from application.properties
}
