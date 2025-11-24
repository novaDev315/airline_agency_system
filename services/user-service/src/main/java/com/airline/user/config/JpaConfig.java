package com.airline.user.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * JPA configuration for the user service.
 * Enables JPA auditing for automatic timestamp management
 * and transaction management for data integrity.
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.airline.user.repository")
@EnableJpaAuditing
@EnableTransactionManagement
public class JpaConfig {
    // Configuration is done via annotations
    // Additional JPA settings can be added here if needed
}
