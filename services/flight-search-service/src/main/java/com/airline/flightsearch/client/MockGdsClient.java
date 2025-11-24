package com.airline.flightsearch.client;

import com.airline.flightsearch.dto.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mock GDS client for development and testing.
 * Generates realistic flight data without external API dependencies.
 */
@Slf4j
@Component
public class MockGdsClient implements GdsClient {

    private static final String PROVIDER_NAME = "MOCK";
    private static final Random RANDOM = new Random();

    private final Map<String, FlightOffer> offerCache = new ConcurrentHashMap<>();
    private final Map<String, Airport> airportDatabase = new HashMap<>();
    private final List<AirlineData> airlines = new ArrayList<>();

    public MockGdsClient() {
        initializeAirports();
        initializeAirlines();
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public CompletableFuture<List<FlightOffer>> searchFlights(FlightSearchRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            log.info("Mock GDS searching flights: {} -> {} on {}",
                    request.getOriginLocationCode(),
                    request.getDestinationLocationCode(),
                    request.getDepartureDate());

            // Simulate network latency (100-500ms)
            simulateLatency(100, 500);

            List<FlightOffer> offers = generateFlightOffers(request);

            // Cache offers for later retrieval
            offers.forEach(offer -> offerCache.put(offer.getId(), offer));

            log.info("Mock GDS returning {} flight offers", offers.size());
            return offers;
        });
    }

    @Override
    public Optional<FlightOffer> getFlightOffer(String offerId) {
        return Optional.ofNullable(offerCache.get(offerId));
    }

    @Override
    public Optional<Airport> getAirport(String iataCode) {
        return Optional.ofNullable(airportDatabase.get(iataCode));
    }

    @Override
    public List<Airport> getAllAirports() {
        return new ArrayList<>(airportDatabase.values());
    }

    @Override
    public List<FlightSearchResponse.AirlineInfo> getAllAirlines() {
        return airlines.stream()
                .map(a -> FlightSearchResponse.AirlineInfo.builder()
                        .code(a.code)
                        .name(a.name)
                        .build())
                .toList();
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    @Override
    public int getPriority() {
        return 100; // Lower priority than real GDS
    }

    /**
     * Generates realistic flight offers based on the search request.
     */
    private List<FlightOffer> generateFlightOffers(FlightSearchRequest request) {
        int numOffers = Math.min(request.getMaxResults(),
                10 + RANDOM.nextInt(11)); // 10-20 offers

        List<FlightOffer> offers = new ArrayList<>();
        Airport origin = airportDatabase.getOrDefault(request.getOriginLocationCode(),
                createUnknownAirport(request.getOriginLocationCode()));
        Airport destination = airportDatabase.getOrDefault(request.getDestinationLocationCode(),
                createUnknownAirport(request.getDestinationLocationCode()));

        for (int i = 0; i < numOffers; i++) {
            FlightOffer offer = generateSingleOffer(request, origin, destination, i + 1);
            offers.add(offer);
        }

        // Sort by price
        offers.sort(Comparator.comparing(o -> o.getPrice().getTotal()));

        return offers;
    }

    /**
     * Generates a single flight offer.
     */
    private FlightOffer generateSingleOffer(FlightSearchRequest request,
                                            Airport origin, Airport destination,
                                            int index) {
        String offerId = UUID.randomUUID().toString().substring(0, 8);
        AirlineData airline = airlines.get(RANDOM.nextInt(airlines.size()));

        boolean isDirect = request.isNonStop() || RANDOM.nextBoolean();
        int stops = isDirect ? 0 : 1 + RANDOM.nextInt(2);

        List<FlightSegment> outboundSegments = generateSegments(
                origin, destination, request.getDepartureDate().atTime(
                        6 + RANDOM.nextInt(14), RANDOM.nextInt(60)),
                stops, airline, request.getTravelClass());

        List<FlightSegment> returnSegments = null;
        Duration returnDuration = null;

        if (request.isRoundTrip()) {
            returnSegments = generateSegments(
                    destination, origin, request.getReturnDate().atTime(
                            6 + RANDOM.nextInt(14), RANDOM.nextInt(60)),
                    stops, airline, request.getTravelClass());
            returnDuration = calculateTotalDuration(returnSegments);
        }

        Duration totalDuration = calculateTotalDuration(outboundSegments);
        BigDecimal basePrice = generatePrice(request, totalDuration, stops);

        Price price = Price.builder()
                .base(basePrice)
                .taxes(basePrice.multiply(BigDecimal.valueOf(0.15))
                        .setScale(2, RoundingMode.HALF_UP))
                .total(basePrice.multiply(BigDecimal.valueOf(1.15))
                        .setScale(2, RoundingMode.HALF_UP))
                .grandTotal(basePrice.multiply(BigDecimal.valueOf(1.15))
                        .multiply(BigDecimal.valueOf(request.getTotalPassengers()))
                        .setScale(2, RoundingMode.HALF_UP))
                .currency(request.getCurrencyCode())
                .build();

        return FlightOffer.builder()
                .id(offerId)
                .source(PROVIDER_NAME)
                .instantTicketingRequired(RANDOM.nextDouble() < 0.1)
                .oneWay(!request.isRoundTrip())
                .lastTicketingDate(LocalDateTime.now().plusDays(1 + RANDOM.nextInt(3)))
                .availableSeats(1 + RANDOM.nextInt(9))
                .outboundSegments(outboundSegments)
                .returnSegments(returnSegments)
                .segments(outboundSegments)
                .price(price)
                .numberOfStops(stops)
                .totalDuration(totalDuration)
                .returnDuration(returnDuration)
                .validatingAirlineCode(airline.code)
                .validatingAirlineName(airline.name)
                .operatingCarriers(List.of(airline.code))
                .fareType("PUBLISHED")
                .refundable(RANDOM.nextDouble() < 0.3)
                .changeable(true)
                .baggageAllowance(generateBaggageAllowance(request.getTravelClass()))
                .build();
    }

    /**
     * Generates flight segments for a journey.
     */
    private List<FlightSegment> generateSegments(Airport origin, Airport destination,
                                                  LocalDateTime departureTime,
                                                  int stops, AirlineData airline,
                                                  String travelClass) {
        List<FlightSegment> segments = new ArrayList<>();

        if (stops == 0) {
            // Direct flight
            Duration flightDuration = Duration.ofMinutes(120 + RANDOM.nextInt(360));
            segments.add(createSegment(
                    "1", airline, origin, destination,
                    departureTime, flightDuration, travelClass));
        } else {
            // Connecting flights
            Airport hub = getRandomHub(origin, destination);
            LocalDateTime currentTime = departureTime;

            // First segment to hub
            Duration leg1Duration = Duration.ofMinutes(60 + RANDOM.nextInt(180));
            segments.add(createSegment(
                    "1", airline, origin, hub,
                    currentTime, leg1Duration, travelClass));

            currentTime = currentTime.plus(leg1Duration)
                    .plusMinutes(45 + RANDOM.nextInt(90)); // Layover

            // Second segment from hub
            Duration leg2Duration = Duration.ofMinutes(60 + RANDOM.nextInt(180));
            segments.add(createSegment(
                    "2", airline, hub, destination,
                    currentTime, leg2Duration, travelClass));

            // Add third segment for 2-stop flights
            if (stops == 2) {
                Airport hub2 = getRandomHub(hub, destination);
                currentTime = currentTime.plus(leg2Duration)
                        .plusMinutes(45 + RANDOM.nextInt(90));

                Duration leg3Duration = Duration.ofMinutes(60 + RANDOM.nextInt(180));
                FlightSegment seg2 = segments.remove(1);
                segments.add(createSegment(
                        "2", airline, hub, hub2,
                        seg2.getDepartureTime(), leg2Duration, travelClass));

                currentTime = seg2.getDepartureTime().plus(leg2Duration)
                        .plusMinutes(45 + RANDOM.nextInt(90));

                segments.add(createSegment(
                        "3", airline, hub2, destination,
                        currentTime, leg3Duration, travelClass));
            }
        }

        return segments;
    }

    /**
     * Creates a single flight segment.
     */
    private FlightSegment createSegment(String id, AirlineData airline,
                                        Airport departure, Airport arrival,
                                        LocalDateTime departureTime,
                                        Duration duration, String travelClass) {
        String flightNumber = String.valueOf(100 + RANDOM.nextInt(9000));
        String[] aircraft = {"738", "320", "321", "77W", "789", "359"};
        String[] aircraftNames = {"Boeing 737-800", "Airbus A320", "Airbus A321",
                "Boeing 777-300ER", "Boeing 787-9", "Airbus A350-900"};
        int aircraftIdx = RANDOM.nextInt(aircraft.length);

        return FlightSegment.builder()
                .id(id)
                .carrierCode(airline.code)
                .carrierName(airline.name)
                .flightNumber(flightNumber)
                .aircraftCode(aircraft[aircraftIdx])
                .aircraftDescription(aircraftNames[aircraftIdx])
                .departure(Airport.builder()
                        .iataCode(departure.getIataCode())
                        .name(departure.getName())
                        .city(departure.getCity())
                        .terminal("T" + (1 + RANDOM.nextInt(4)))
                        .build())
                .arrival(Airport.builder()
                        .iataCode(arrival.getIataCode())
                        .name(arrival.getName())
                        .city(arrival.getCity())
                        .terminal("T" + (1 + RANDOM.nextInt(4)))
                        .build())
                .departureTime(departureTime)
                .arrivalTime(departureTime.plus(duration))
                .duration(duration)
                .cabin(travelClass)
                .bookingClass(travelClass.equals("ECONOMY") ? "Y" :
                        travelClass.equals("BUSINESS") ? "J" : "F")
                .build();
    }

    /**
     * Generates realistic price based on search parameters.
     */
    private BigDecimal generatePrice(FlightSearchRequest request,
                                     Duration duration, int stops) {
        // Base price varies by distance (approximated by duration)
        double basePrice = 200 + (duration.toMinutes() * 0.5);

        // Apply class multiplier
        double classMultiplier = switch (request.getTravelClass()) {
            case "PREMIUM_ECONOMY" -> 1.5;
            case "BUSINESS" -> 3.0;
            case "FIRST" -> 5.0;
            default -> 1.0;
        };

        // Direct flights cost more
        if (stops == 0) {
            classMultiplier *= 1.2;
        }

        // Add some randomness (+/- 30%)
        double randomFactor = 0.7 + (RANDOM.nextDouble() * 0.6);

        double finalPrice = basePrice * classMultiplier * randomFactor;

        // Ensure price is within reasonable bounds ($200 - $2000 for economy)
        finalPrice = Math.max(200, Math.min(2000 * classMultiplier, finalPrice));

        return BigDecimal.valueOf(finalPrice).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculates total duration from segments.
     */
    private Duration calculateTotalDuration(List<FlightSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            return Duration.ZERO;
        }
        LocalDateTime start = segments.get(0).getDepartureTime();
        LocalDateTime end = segments.get(segments.size() - 1).getArrivalTime();
        return Duration.between(start, end);
    }

    /**
     * Gets a random hub airport for connections.
     */
    private Airport getRandomHub(Airport origin, Airport destination) {
        List<String> hubs = List.of("ORD", "DFW", "DEN", "ATL", "LAX", "JFK",
                "LHR", "FRA", "AMS", "CDG", "DXB", "SIN", "HKG");

        String hubCode;
        do {
            hubCode = hubs.get(RANDOM.nextInt(hubs.size()));
        } while (hubCode.equals(origin.getIataCode()) ||
                hubCode.equals(destination.getIataCode()));

        return airportDatabase.getOrDefault(hubCode, createUnknownAirport(hubCode));
    }

    /**
     * Generates baggage allowance description.
     */
    private String generateBaggageAllowance(String travelClass) {
        return switch (travelClass) {
            case "BUSINESS" -> "2 checked bags (32kg each) + 2 carry-on bags";
            case "FIRST" -> "3 checked bags (32kg each) + 2 carry-on bags";
            case "PREMIUM_ECONOMY" -> "2 checked bags (23kg each) + 1 carry-on bag";
            default -> "1 checked bag (23kg) + 1 carry-on bag";
        };
    }

    /**
     * Creates an airport for unknown IATA codes.
     */
    private Airport createUnknownAirport(String iataCode) {
        return Airport.builder()
                .iataCode(iataCode)
                .name(iataCode + " Airport")
                .city(iataCode)
                .countryCode("XX")
                .countryName("Unknown")
                .build();
    }

    /**
     * Simulates network latency.
     */
    private void simulateLatency(int minMs, int maxMs) {
        try {
            Thread.sleep(minMs + RANDOM.nextInt(maxMs - minMs));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Initializes the airport database with common airports.
     */
    private void initializeAirports() {
        addAirport("JFK", "John F. Kennedy International Airport", "New York", "US", "United States", "America/New_York", 40.6413, -73.7781);
        addAirport("LAX", "Los Angeles International Airport", "Los Angeles", "US", "United States", "America/Los_Angeles", 33.9425, -118.4081);
        addAirport("ORD", "O'Hare International Airport", "Chicago", "US", "United States", "America/Chicago", 41.9742, -87.9073);
        addAirport("DFW", "Dallas/Fort Worth International Airport", "Dallas", "US", "United States", "America/Chicago", 32.8998, -97.0403);
        addAirport("DEN", "Denver International Airport", "Denver", "US", "United States", "America/Denver", 39.8561, -104.6737);
        addAirport("ATL", "Hartsfield-Jackson Atlanta International Airport", "Atlanta", "US", "United States", "America/New_York", 33.6407, -84.4277);
        addAirport("SFO", "San Francisco International Airport", "San Francisco", "US", "United States", "America/Los_Angeles", 37.6213, -122.3790);
        addAirport("SEA", "Seattle-Tacoma International Airport", "Seattle", "US", "United States", "America/Los_Angeles", 47.4502, -122.3088);
        addAirport("MIA", "Miami International Airport", "Miami", "US", "United States", "America/New_York", 25.7959, -80.2870);
        addAirport("BOS", "Boston Logan International Airport", "Boston", "US", "United States", "America/New_York", 42.3656, -71.0096);
        addAirport("LHR", "London Heathrow Airport", "London", "GB", "United Kingdom", "Europe/London", 51.4700, -0.4543);
        addAirport("CDG", "Charles de Gaulle Airport", "Paris", "FR", "France", "Europe/Paris", 49.0097, 2.5479);
        addAirport("FRA", "Frankfurt Airport", "Frankfurt", "DE", "Germany", "Europe/Berlin", 50.0379, 8.5622);
        addAirport("AMS", "Amsterdam Airport Schiphol", "Amsterdam", "NL", "Netherlands", "Europe/Amsterdam", 52.3105, 4.7683);
        addAirport("DXB", "Dubai International Airport", "Dubai", "AE", "United Arab Emirates", "Asia/Dubai", 25.2532, 55.3657);
        addAirport("SIN", "Singapore Changi Airport", "Singapore", "SG", "Singapore", "Asia/Singapore", 1.3644, 103.9915);
        addAirport("HKG", "Hong Kong International Airport", "Hong Kong", "HK", "Hong Kong", "Asia/Hong_Kong", 22.3080, 113.9185);
        addAirport("NRT", "Narita International Airport", "Tokyo", "JP", "Japan", "Asia/Tokyo", 35.7720, 140.3929);
        addAirport("SYD", "Sydney Kingsford Smith Airport", "Sydney", "AU", "Australia", "Australia/Sydney", -33.9399, 151.1753);
    }

    private void addAirport(String code, String name, String city, String countryCode,
                           String countryName, String timezone, double lat, double lon) {
        airportDatabase.put(code, Airport.builder()
                .iataCode(code)
                .name(name)
                .city(city)
                .countryCode(countryCode)
                .countryName(countryName)
                .timezone(timezone)
                .latitude(lat)
                .longitude(lon)
                .build());
    }

    /**
     * Initializes airline data.
     */
    private void initializeAirlines() {
        airlines.add(new AirlineData("AA", "American Airlines"));
        airlines.add(new AirlineData("UA", "United Airlines"));
        airlines.add(new AirlineData("DL", "Delta Air Lines"));
        airlines.add(new AirlineData("WN", "Southwest Airlines"));
        airlines.add(new AirlineData("B6", "JetBlue Airways"));
        airlines.add(new AirlineData("AS", "Alaska Airlines"));
        airlines.add(new AirlineData("BA", "British Airways"));
        airlines.add(new AirlineData("LH", "Lufthansa"));
        airlines.add(new AirlineData("AF", "Air France"));
        airlines.add(new AirlineData("EK", "Emirates"));
        airlines.add(new AirlineData("SQ", "Singapore Airlines"));
        airlines.add(new AirlineData("QF", "Qantas"));
    }

    private record AirlineData(String code, String name) {}
}
