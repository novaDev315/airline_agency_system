package com.airline.notification.service;

import com.airline.notification.config.TwilioConfig;
import com.airline.notification.exception.SmsSendFailedException;
import com.twilio.exception.TwilioException;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service for sending SMS notifications via Twilio.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SmsService {

    private final TwilioConfig twilioConfig;

    /**
     * Sends an SMS via Twilio with circuit breaker protection.
     *
     * @param to recipient phone number (E.164 format)
     * @param messageText SMS message text
     * @throws SmsSendFailedException if sending fails
     */
    @CircuitBreaker(name = "twilio", fallbackMethod = "sendSmsFallback")
    public void sendSms(String to, String messageText) {
        try {
            Message message = Message.creator(
                new PhoneNumber(to),
                new PhoneNumber(twilioConfig.getFromNumber()),
                messageText
            ).create();

            log.info("SMS sent successfully to: {}, SID: {}, status: {}",
                to, message.getSid(), message.getStatus());

            if (message.getErrorCode() != null) {
                log.error("SMS sent with error to: {}, error code: {}, error message: {}",
                    to, message.getErrorCode(), message.getErrorMessage());
                throw new SmsSendFailedException(
                    "Twilio error: " + message.getErrorMessage()
                );
            }
        } catch (TwilioException e) {
            log.error("TwilioException while sending SMS to: {}", to, e);
            throw new SmsSendFailedException("Failed to send SMS", e);
        }
    }

    /**
     * Fallback method when circuit breaker is open.
     */
    @SuppressWarnings("unused")
    private void sendSmsFallback(String to, String messageText, Exception e) {
        log.error("Circuit breaker open for Twilio. SMS to {} not sent", to, e);
        throw new SmsSendFailedException("Twilio service unavailable", e);
    }
}
