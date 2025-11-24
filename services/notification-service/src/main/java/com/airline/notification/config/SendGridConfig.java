package com.airline.notification.config;

import com.sendgrid.SendGrid;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for SendGrid email service.
 */
@Configuration
@ConfigurationProperties(prefix = "sendgrid")
@Data
public class SendGridConfig {

    private String apiKey;
    private String fromEmail;
    private String fromName;

    @Bean
    public SendGrid sendGrid() {
        return new SendGrid(apiKey);
    }
}
