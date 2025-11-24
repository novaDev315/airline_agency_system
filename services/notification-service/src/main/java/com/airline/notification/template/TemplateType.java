package com.airline.notification.template;

/**
 * Enum representing available notification templates.
 */
public enum TemplateType {
    BOOKING_CONFIRMATION("booking-confirmation.html", "Booking Confirmation"),
    BOOKING_CANCELLED("booking-cancelled.html", "Booking Cancelled"),
    PAYMENT_RECEIPT("payment-receipt.html", "Payment Receipt"),
    PASSWORD_RESET("password-reset.html", "Password Reset"),
    TICKET_ISSUED("ticket-issued.html", "E-Ticket"),
    REFUND_CONFIRMATION("refund-confirmation.html", "Refund Confirmation");

    private final String templateFile;
    private final String defaultSubject;

    TemplateType(String templateFile, String defaultSubject) {
        this.templateFile = templateFile;
        this.defaultSubject = defaultSubject;
    }

    public String getTemplateFile() {
        return templateFile;
    }

    public String getDefaultSubject() {
        return defaultSubject;
    }
}
