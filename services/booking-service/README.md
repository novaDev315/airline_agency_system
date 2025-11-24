# Booking Service

Microservice responsible for managing flight bookings with Saga pattern for distributed transaction coordination.

## Overview

The Booking Service implements a choreography-based Saga pattern to ensure data consistency across distributed services (Booking, Payment, Flight Search) without using distributed transactions.

## Features

- **Booking Management**: Create, retrieve, and cancel flight bookings
- **Saga Pattern**: Distributed transaction coordination with compensation
- **Event-Driven Architecture**: Kafka-based asynchronous communication
- **State Machine**: Manages booking lifecycle transitions
- **Optimistic Locking**: Prevents double-booking scenarios
- **Idempotency**: Prevents duplicate booking creation
- **Auto-Expiry**: Automatically cancels expired bookings (15-minute timeout)

## Architecture

### Saga Pattern Implementation

The booking process follows these steps:

1. **CreateBookingStep**: Create booking record in INITIATED state
2. **ReserveFlightStep**: Reserve flight seats with flight-search-service
3. **RequestPaymentStep**: Publish PaymentRequestEvent to payment-service
4. **ConfirmBookingStep**: Issue tickets and update to CONFIRMED state (after payment authorization)

Each step has a corresponding compensation transaction that executes in reverse order if any step fails.

### Booking State Machine

```
INITIATED → PASSENGER_DETAILS → PAYMENT_PENDING →
PAYMENT_AUTHORIZED → TICKETING → CONFIRMED →
CANCELLED → REFUND_PENDING → REFUNDED
```

### Kafka Events

**Published Events:**
- `BookingCreatedEvent` → booking-events topic
- `BookingConfirmedEvent` → booking-events topic
- `BookingCancelledEvent` → booking-events topic
- `PaymentRequestEvent` → payment-events topic

**Consumed Events:**
- `PaymentAuthorizedEvent` → Triggers booking confirmation
- `PaymentFailedEvent` → Triggers saga compensation
- `FlightAvailabilityUpdatedEvent` → Updates available seats

## API Endpoints

### Create Booking
```
POST /api/v1/bookings
Content-Type: application/json

{
  "flightOfferId": "FL123",
  "userId": "user-123",
  "contactEmail": "user@example.com",
  "contactPhone": "+1234567890",
  "passengers": [
    {
      "firstName": "John",
      "lastName": "Doe",
      "dateOfBirth": "1990-01-01",
      "passportNumber": "A12345678",
      "nationality": "US",
      "seatPreference": "WINDOW",
      "mealPreference": "VGML"
    }
  ],
  "paymentMethodId": "pm_123",
  "totalAmount": 599.99,
  "currency": "USD",
  "idempotencyKey": "unique-key-123"
}
```

### Get Booking by ID
```
GET /api/v1/bookings/{id}
```

### Get Booking by Reference
```
GET /api/v1/bookings/reference/{reference}
```

### Get User Bookings
```
GET /api/v1/bookings/my-bookings?userId={userId}
```

### Cancel Booking
```
PUT /api/v1/bookings/{id}/cancel
Content-Type: application/json

{
  "reason": "Customer request",
  "cancelledBy": "user-123",
  "processRefund": true
}
```

### Get Booking History
```
GET /api/v1/bookings/{id}/history
```

## Database Schema

### Bookings Table
- Primary booking information
- Optimistic locking with version field
- Idempotency key for duplicate prevention
- Expiry timestamp for auto-cancellation

### Booking Passengers Table
- Passenger details linked to bookings
- Seat assignments and ticket numbers

### Booking State History Table
- Audit trail of state transitions
- Tracks reason and trigger for each transition

### Saga Instances Table
- Tracks saga execution state
- Enables saga recovery and retry
- Stores compensation data

## Configuration

### Environment Variables

```yaml
# Database
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/airline_booking
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres

# Kafka
SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Redis
SPRING_DATA_REDIS_HOST=localhost
SPRING_DATA_REDIS_PORT=6379

# Booking Settings
BOOKING_EXPIRY_MINUTES=15
```

## Running the Service

### Using Docker

```bash
cd services/booking-service
docker build -t booking-service .
docker run -p 8083:8083 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/airline_booking \
  -e SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
  booking-service
```

### Using Maven

```bash
cd services/booking-service
mvn spring-boot:run
```

### Using Docker Compose

```bash
cd /home/user/airline_agency_system
docker-compose up booking-service
```

## Testing

The service includes:
- Unit tests for business logic
- Integration tests with Testcontainers (PostgreSQL, Kafka)
- Saga execution tests with compensation scenarios
- API endpoint tests

Run tests:
```bash
mvn test
```

## Monitoring

### Health Check
```
GET /api/v1/bookings/health
```

### Metrics (Prometheus)
```
GET /actuator/prometheus
```

### API Documentation (Swagger)
```
http://localhost:8083/swagger-ui.html
```

## Error Handling

The service implements comprehensive error handling:
- `BookingNotFoundException`: Booking not found (404)
- `InvalidBookingStateException`: Invalid state transition (400)
- `SagaExecutionException`: Saga execution failed (500)
- Validation errors for request payloads (400)

## Saga Recovery

Failed sagas are tracked in the `saga_instances` table:
- Automatic retry for transient failures (up to 3 attempts)
- Manual intervention required for compensation failures
- Monitoring alerts for stuck sagas (>30 minutes)

## Performance Considerations

- **Connection Pooling**: HikariCP with optimized settings
- **Batch Processing**: Hibernate batch inserts/updates
- **Optimistic Locking**: Prevents database-level locks
- **Kafka Idempotence**: Prevents duplicate event publishing
- **Scheduled Cleanup**: Removes expired bookings every 5 minutes

## Security

- Input validation on all endpoints
- SQL injection prevention via JPA
- No sensitive data in logs
- Password and secrets via environment variables

## Future Enhancements

- Circuit breaker for external service calls
- Distributed tracing with Zipkin
- Rate limiting per user
- Advanced saga recovery mechanisms
- Booking modification support
- Multi-city and round-trip bookings
