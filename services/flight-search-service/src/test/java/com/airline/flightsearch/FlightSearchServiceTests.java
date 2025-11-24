package com.airline.flightsearch;

import com.airline.flightsearch.client.MockGdsClient;
import com.airline.flightsearch.dto.FlightOffer;
import com.airline.flightsearch.dto.FlightSearchRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Flight Search Service components.
 */
class FlightSearchServiceTests {

    private MockGdsClient mockGdsClient;

    @BeforeEach
    void setUp() {
        mockGdsClient = new MockGdsClient();
    }

    @Test
    @DisplayName("MockGdsClient returns flight offers for valid search request")
    void searchFlights_validRequest_returnsOffers() throws Exception {
        // Given
        FlightSearchRequest request = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.now().plusDays(7))
                .adults(1)
                .travelClass("ECONOMY")
                .currencyCode("USD")
                .maxResults(20)
                .build();

        // When
        CompletableFuture<List<FlightOffer>> future = mockGdsClient.searchFlights(request);
        List<FlightOffer> offers = future.get();

        // Then
        assertNotNull(offers);
        assertFalse(offers.isEmpty());
        assertTrue(offers.size() >= 10 && offers.size() <= 20);
    }

    @Test
    @DisplayName("Flight offers have valid structure")
    void searchFlights_validRequest_offersHaveValidStructure() throws Exception {
        // Given
        FlightSearchRequest request = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.now().plusDays(7))
                .adults(1)
                .travelClass("ECONOMY")
                .currencyCode("USD")
                .maxResults(10)
                .build();

        // When
        List<FlightOffer> offers = mockGdsClient.searchFlights(request).get();

        // Then
        for (FlightOffer offer : offers) {
            assertNotNull(offer.getId(), "Offer ID should not be null");
            assertNotNull(offer.getPrice(), "Price should not be null");
            assertNotNull(offer.getPrice().getTotal(), "Total price should not be null");
            assertEquals("USD", offer.getPrice().getCurrency());
            assertNotNull(offer.getOutboundSegments(), "Segments should not be null");
            assertFalse(offer.getOutboundSegments().isEmpty(), "Should have at least one segment");
            assertTrue(offer.getAvailableSeats() > 0, "Should have available seats");
        }
    }

    @Test
    @DisplayName("Non-stop filter returns direct flights only")
    void searchFlights_nonStopFilter_returnsDirectFlightsOnly() throws Exception {
        // Given
        FlightSearchRequest request = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.now().plusDays(7))
                .adults(1)
                .travelClass("ECONOMY")
                .nonStop(true)
                .currencyCode("USD")
                .maxResults(20)
                .build();

        // When
        List<FlightOffer> offers = mockGdsClient.searchFlights(request).get();

        // Then
        for (FlightOffer offer : offers) {
            assertEquals(0, offer.getNumberOfStops(),
                    "Non-stop filter should return only direct flights");
        }
    }

    @Test
    @DisplayName("Round trip request returns offers")
    void searchFlights_roundTrip_returnsOffers() throws Exception {
        // Given
        FlightSearchRequest request = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.now().plusDays(7))
                .returnDate(LocalDate.now().plusDays(14))
                .adults(2)
                .travelClass("ECONOMY")
                .currencyCode("USD")
                .maxResults(10)
                .build();

        // When
        List<FlightOffer> offers = mockGdsClient.searchFlights(request).get();

        // Then
        assertNotNull(offers);
        assertFalse(offers.isEmpty());
        for (FlightOffer offer : offers) {
            assertFalse(offer.isOneWay(), "Should be round-trip offers");
            assertNotNull(offer.getReturnSegments(), "Should have return segments");
        }
    }

    @Test
    @DisplayName("Business class pricing is higher than economy")
    void searchFlights_businessClass_higherPrices() throws Exception {
        // Given
        FlightSearchRequest economyRequest = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.now().plusDays(7))
                .adults(1)
                .travelClass("ECONOMY")
                .currencyCode("USD")
                .maxResults(5)
                .build();

        FlightSearchRequest businessRequest = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.now().plusDays(7))
                .adults(1)
                .travelClass("BUSINESS")
                .currencyCode("USD")
                .maxResults(5)
                .build();

        // When
        List<FlightOffer> economyOffers = mockGdsClient.searchFlights(economyRequest).get();
        List<FlightOffer> businessOffers = mockGdsClient.searchFlights(businessRequest).get();

        // Then
        double avgEconomyPrice = economyOffers.stream()
                .mapToDouble(o -> o.getPrice().getTotal().doubleValue())
                .average()
                .orElse(0);

        double avgBusinessPrice = businessOffers.stream()
                .mapToDouble(o -> o.getPrice().getTotal().doubleValue())
                .average()
                .orElse(0);

        assertTrue(avgBusinessPrice > avgEconomyPrice,
                "Business class should be more expensive than economy");
    }

    @Test
    @DisplayName("MockGdsClient returns correct provider name")
    void getProviderName_returnsMock() {
        assertEquals("MOCK", mockGdsClient.getProviderName());
    }

    @Test
    @DisplayName("MockGdsClient is always healthy")
    void isHealthy_returnsTrue() {
        assertTrue(mockGdsClient.isHealthy());
    }

    @Test
    @DisplayName("MockGdsClient provides airport data")
    void getAllAirports_returnsAirports() {
        var airports = mockGdsClient.getAllAirports();

        assertNotNull(airports);
        assertFalse(airports.isEmpty());
        assertTrue(airports.stream().anyMatch(a -> a.getIataCode().equals("JFK")));
        assertTrue(airports.stream().anyMatch(a -> a.getIataCode().equals("LAX")));
    }

    @Test
    @DisplayName("MockGdsClient provides airline data")
    void getAllAirlines_returnsAirlines() {
        var airlines = mockGdsClient.getAllAirlines();

        assertNotNull(airlines);
        assertFalse(airlines.isEmpty());
        assertTrue(airlines.stream().anyMatch(a -> a.getCode().equals("AA")));
    }

    @Test
    @DisplayName("FlightSearchRequest generates consistent cache key")
    void toCacheKey_sameRequest_sameKey() {
        FlightSearchRequest request1 = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.of(2025, 1, 15))
                .adults(1)
                .travelClass("ECONOMY")
                .currencyCode("USD")
                .build();

        FlightSearchRequest request2 = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.of(2025, 1, 15))
                .adults(1)
                .travelClass("ECONOMY")
                .currencyCode("USD")
                .build();

        assertEquals(request1.toCacheKey(), request2.toCacheKey());
    }

    @Test
    @DisplayName("FlightSearchRequest generates different cache keys for different requests")
    void toCacheKey_differentRequests_differentKeys() {
        FlightSearchRequest request1 = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("LAX")
                .departureDate(LocalDate.of(2025, 1, 15))
                .adults(1)
                .build();

        FlightSearchRequest request2 = FlightSearchRequest.builder()
                .originLocationCode("JFK")
                .destinationLocationCode("SFO")
                .departureDate(LocalDate.of(2025, 1, 15))
                .adults(1)
                .build();

        assertNotEquals(request1.toCacheKey(), request2.toCacheKey());
    }
}
