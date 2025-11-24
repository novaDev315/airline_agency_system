package com.airline.booking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * JPA configuration
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.airline.booking.repository")
@EnableJpaAuditing
@EnableTransactionManagement
public class JpaConfig {
    // JPA auditing is enabled for @CreationTimestamp and @UpdateTimestamp
    // Transaction management is enabled for @Transactional
}
