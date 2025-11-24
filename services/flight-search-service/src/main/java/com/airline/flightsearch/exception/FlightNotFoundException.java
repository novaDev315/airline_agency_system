package com.airline.flightsearch.exception;

import lombok.Getter;

/**
 * Exception thrown when a requested flight offer cannot be found.
 * This typically occurs when trying to retrieve details of an expired or invalid offer.
 */
@Getter
public class FlightNotFoundException extends RuntimeException {

    private final String offerId;
    private final String searchId;

    /**
     * Creates a new flight not found exception.
     *
     * @param offerId The flight offer ID that was not found
     */
    public FlightNotFoundException(String offerId) {
        super(String.format("Flight offer with ID '%s' not found", offerId));
        this.offerId = offerId;
        this.searchId = null;
    }

    /**
     * Creates a new flight not found exception with search context.
     *
     * @param offerId  The flight offer ID that was not found
     * @param searchId The search ID associated with the request
     */
    public FlightNotFoundException(String offerId, String searchId) {
        super(String.format("Flight offer with ID '%s' not found in search '%s'", offerId, searchId));
        this.offerId = offerId;
        this.searchId = searchId;
    }

    /**
     * Creates a new flight not found exception with custom message.
     *
     * @param message  Custom error message
     * @param offerId  The flight offer ID that was not found
     * @param searchId The search ID associated with the request
     */
    public FlightNotFoundException(String message, String offerId, String searchId) {
        super(message);
        this.offerId = offerId;
        this.searchId = searchId;
    }

    @Override
    public String toString() {
        return String.format("FlightNotFoundException{offerId='%s', searchId='%s', message='%s'}",
                offerId, searchId, getMessage());
    }
}
