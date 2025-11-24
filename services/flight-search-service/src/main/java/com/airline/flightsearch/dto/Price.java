package com.airline.flightsearch.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Represents pricing information for a flight offer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Flight pricing information")
public class Price implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "Total price including taxes and fees", example = "549.99")
    private BigDecimal total;

    @Schema(description = "Base fare before taxes", example = "450.00")
    private BigDecimal base;

    @Schema(description = "Total taxes amount", example = "99.99")
    private BigDecimal taxes;

    @Schema(description = "Currency code (ISO 4217)", example = "USD")
    private String currency;

    @Schema(description = "Price per adult passenger", example = "549.99")
    private BigDecimal grandTotal;

    @Schema(description = "Billing currency if different from display currency")
    private String billingCurrency;

    @Schema(description = "Detailed fee breakdown")
    private List<Fee> fees;

    @Schema(description = "Price breakdown per traveler type")
    private List<TravelerPrice> travelerPrices;

    /**
     * Represents individual fees in the price breakdown.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Individual fee information")
    public static class Fee implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "Fee amount", example = "35.00")
        private BigDecimal amount;

        @Schema(description = "Fee type", example = "SUPPLIER")
        private String type;

        @Schema(description = "Fee description", example = "Carrier-imposed fee")
        private String description;
    }

    /**
     * Represents price breakdown per traveler type.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Price per traveler type")
    public static class TravelerPrice implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "Traveler type", example = "ADULT")
        private String travelerType;

        @Schema(description = "Number of travelers of this type", example = "1")
        private int travelerCount;

        @Schema(description = "Price per traveler of this type")
        private Price price;
    }

    /**
     * Returns formatted price string with currency symbol.
     */
    public String getFormattedTotal() {
        if (total == null || currency == null) {
            return "N/A";
        }
        String symbol = getCurrencySymbol(currency);
        return String.format("%s%s", symbol, total.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Returns formatted base fare string.
     */
    public String getFormattedBase() {
        if (base == null || currency == null) {
            return "N/A";
        }
        String symbol = getCurrencySymbol(currency);
        return String.format("%s%s", symbol, base.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Returns formatted taxes string.
     */
    public String getFormattedTaxes() {
        if (taxes == null || currency == null) {
            return "N/A";
        }
        String symbol = getCurrencySymbol(currency);
        return String.format("%s%s", symbol, taxes.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Gets currency symbol for common currencies.
     */
    private String getCurrencySymbol(String currencyCode) {
        return switch (currencyCode) {
            case "USD" -> "$";
            case "EUR" -> "\u20AC";
            case "GBP" -> "\u00A3";
            case "JPY" -> "\u00A5";
            case "CAD" -> "CA$";
            case "AUD" -> "A$";
            default -> currencyCode + " ";
        };
    }

    /**
     * Calculates price per person when given passenger count.
     */
    public BigDecimal getPricePerPerson(int passengerCount) {
        if (total == null || passengerCount <= 0) {
            return BigDecimal.ZERO;
        }
        return total.divide(BigDecimal.valueOf(passengerCount), 2, RoundingMode.HALF_UP);
    }
}
