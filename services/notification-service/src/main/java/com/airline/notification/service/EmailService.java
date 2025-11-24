package com.airline.notification.service;

import com.airline.notification.config.SendGridConfig;
import com.airline.notification.exception.EmailSendFailedException;
import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * Service for sending email notifications via SendGrid.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final SendGrid sendGrid;
    private final SendGridConfig sendGridConfig;

    /**
     * Sends an email via SendGrid with circuit breaker protection.
     *
     * @param to recipient email address
     * @param subject email subject
     * @param htmlContent email HTML content
     * @throws EmailSendFailedException if sending fails
     */
    @CircuitBreaker(name = "sendgrid", fallbackMethod = "sendEmailFallback")
    public void sendEmail(String to, String subject, String htmlContent) {
        try {
            Email from = new Email(sendGridConfig.getFromEmail(), sendGridConfig.getFromName());
            Email toEmail = new Email(to);
            Content content = new Content("text/html", htmlContent);
            Mail mail = new Mail(from, subject, toEmail, content);

            Request request = new Request();
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());

            Response response = sendGrid.api(request);

            if (response.getStatusCode() >= 200 && response.getStatusCode() < 300) {
                log.info("Email sent successfully to: {}, status: {}", to, response.getStatusCode());
            } else {
                log.error("Failed to send email to: {}, status: {}, body: {}",
                    to, response.getStatusCode(), response.getBody());
                throw new EmailSendFailedException(
                    "SendGrid returned status: " + response.getStatusCode()
                );
            }
        } catch (IOException e) {
            log.error("IOException while sending email to: {}", to, e);
            throw new EmailSendFailedException("Failed to send email", e);
        }
    }

    /**
     * Fallback method when circuit breaker is open.
     */
    @SuppressWarnings("unused")
    private void sendEmailFallback(String to, String subject, String htmlContent, Exception e) {
        log.error("Circuit breaker open for SendGrid. Email to {} not sent", to, e);
        throw new EmailSendFailedException("SendGrid service unavailable", e);
    }
}
