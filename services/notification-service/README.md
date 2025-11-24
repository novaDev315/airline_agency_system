# Notification Service

Notification service for the Airline Booking System. Handles email and SMS notifications via SendGrid and Twilio, with Kafka event consumption, retry mechanisms, and template-based rendering.

## Features

- **Email Notifications** via SendGrid
- **SMS Notifications** via Twilio
- **Kafka Event Consumption** for booking and payment events
- **Template-Based Rendering** using Thymeleaf
- **Retry Mechanism** with exponential backoff
- **Dead Letter Queue** for permanently failed notifications
- **Circuit Breaker** protection for external services
- **Delivery Tracking** and status monitoring

## Architecture

### Components

1. **Controllers**: REST API endpoints for manual notification sending
2. **Services**: Business logic for email, SMS, and template rendering
3. **Kafka Consumers**: Event-driven notification triggers
4. **Scheduler**: Automated retry for failed notifications
5. **Templates**: Responsive HTML email templates

### Data Flow

```
Kafka Events → Consumer → NotificationService → EmailService/SmsService → External Provider
                                                        ↓ (failure)
                                                  RetryScheduler → Retry with Backoff
                                                        ↓ (max retries)
                                                  Dead Letter Queue
```

## API Endpoints

### Send Email
```http
POST /api/v1/notifications/email
Content-Type: application/json

{
  "userId": "uuid",
  "to": "user@example.com",
  "subject": "Booking Confirmation",
  "content": "<html>...</html>",
  "templateType": "BOOKING_CONFIRMATION",
  "templateVariables": {
    "bookingReference": "ABC123",
    "passengerName": "John Doe"
  }
}
```

### Send SMS
```http
POST /api/v1/notifications/sms
Content-Type: application/json

{
  "userId": "uuid",
  "to": "+1234567890",
  "message": "Your booking ABC123 is confirmed"
}
```

### Get Notification Status
```http
GET /api/v1/notifications/{id}
```

### Get User Notifications
```http
GET /api/v1/notifications/user/{userId}?page=0&size=20
```

### Retry Failed Notification
```http
POST /api/v1/notifications/{id}/retry
```

## Kafka Event Consumers

### Booking Events (Topic: `booking-events`)

- **BOOKING_CREATED**: Sends initial booking confirmation
- **BOOKING_CONFIRMED**: Sends e-ticket with boarding pass
- **BOOKING_CANCELLED**: Sends cancellation confirmation

### Payment Events (Topic: `payment-events`)

- **PAYMENT_CAPTURED**: Sends payment receipt
- **REFUND_COMPLETED**: Sends refund confirmation

### Notification Events (Topic: `notification-events`)

Generic notification requests from other services.

## Email Templates

### Available Templates

1. **booking-confirmation.html**: Booking confirmation with flight details
2. **booking-cancelled.html**: Cancellation confirmation with refund info
3. **payment-receipt.html**: Payment receipt with amount breakdown
4. **password-reset.html**: Password reset link with security notice

### Template Variables

All templates use Thymeleaf syntax:

```html
<span th:text="${bookingReference}">ABC123</span>
```

## Configuration

### Environment Variables

```bash
# Database
DB_USERNAME=airline_user
DB_PASSWORD=airline_pass

# Kafka
KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# SendGrid
SENDGRID_API_KEY=SG.xxx
SENDGRID_FROM_EMAIL=noreply@airline.com
SENDGRID_FROM_NAME=Airline Booking System

# Twilio
TWILIO_ACCOUNT_SID=ACxxx
TWILIO_AUTH_TOKEN=xxx
TWILIO_FROM_NUMBER=+1234567890

# Notification Settings
NOTIFICATION_MAX_RETRY_COUNT=5
NOTIFICATION_RETRY_DELAY_SECONDS=60
```

## Retry Mechanism

### Exponential Backoff

Formula: `2^retryCount × retryDelaySeconds`

Example with 60s base delay:
- Attempt 1: Immediate
- Attempt 2: After 60s (2^1 × 60)
- Attempt 3: After 120s (2^2 × 60)
- Attempt 4: After 240s (2^3 × 60)
- Attempt 5: After 480s (2^4 × 60)

After 5 failed attempts, notifications move to Dead Letter Queue.

## Circuit Breaker

### SendGrid Circuit Breaker
- Sliding window: 100 calls
- Failure threshold: 50%
- Open state duration: 60s
- Half-open calls: 10

### Twilio Circuit Breaker
- Same configuration as SendGrid

## Database Schema

### notifications Table

```sql
CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID,
    channel VARCHAR(20) NOT NULL,
    recipient VARCHAR(255) NOT NULL,
    subject VARCHAR(500),
    content TEXT,
    template_type VARCHAR(100),
    status VARCHAR(20) NOT NULL,
    retry_count INTEGER DEFAULT 0,
    last_attempt_at TIMESTAMP,
    delivered_at TIMESTAMP,
    error_message TEXT,
    metadata JSONB,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);

CREATE INDEX idx_notifications_status ON notifications(status);
CREATE INDEX idx_notifications_user_id ON notifications(user_id);
CREATE INDEX idx_notifications_channel ON notifications(channel);
CREATE INDEX idx_notifications_created_at ON notifications(created_at);
```

## Running the Service

### With Docker

```bash
# Build
docker build -t notification-service .

# Run
docker run -p 8085:8085 \
  -e DB_USERNAME=airline_user \
  -e DB_PASSWORD=airline_pass \
  -e SENDGRID_API_KEY=your_key \
  -e TWILIO_ACCOUNT_SID=your_sid \
  -e TWILIO_AUTH_TOKEN=your_token \
  notification-service
```

### With Maven

```bash
# Build
mvn clean package

# Run
java -jar target/notification-service-1.0.0-SNAPSHOT.jar
```

### With Docker Compose

Add to your `docker-compose.yml`:

```yaml
notification-service:
  build: ./services/notification-service
  ports:
    - "8085:8085"
  environment:
    - SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/airline_booking
    - KAFKA_BOOTSTRAP_SERVERS=kafka:9092
    - SENDGRID_API_KEY=${SENDGRID_API_KEY}
    - TWILIO_ACCOUNT_SID=${TWILIO_ACCOUNT_SID}
    - TWILIO_AUTH_TOKEN=${TWILIO_AUTH_TOKEN}
  depends_on:
    - postgres
    - kafka
```

## Monitoring

### Health Check

```http
GET /api/v1/notifications/health
```

### Metrics

Available at `/actuator/metrics`:
- `notification.email.sent`
- `notification.sms.sent`
- `notification.retry.count`
- `notification.dlq.count`

### Prometheus

Metrics exported at `/actuator/prometheus`

## Development

### Adding New Templates

1. Create HTML template in `src/main/resources/templates/`
2. Add entry to `TemplateType` enum
3. Use Thymeleaf syntax for variables

Example:
```java
NEW_TEMPLATE("new-template.html", "Template Subject")
```

### Testing SendGrid Integration

```bash
curl -X POST http://localhost:8085/api/v1/notifications/email \
  -H "Content-Type: application/json" \
  -d '{
    "to": "test@example.com",
    "subject": "Test Email",
    "content": "<h1>Hello World</h1>"
  }'
```

### Testing Twilio Integration

```bash
curl -X POST http://localhost:8085/api/v1/notifications/sms \
  -H "Content-Type: application/json" \
  -d '{
    "to": "+1234567890",
    "message": "Test SMS message"
  }'
```

## Troubleshooting

### Emails Not Sending

1. Check SendGrid API key is valid
2. Verify sender email is verified in SendGrid
3. Check circuit breaker status
4. Review logs for detailed errors

### SMS Not Sending

1. Check Twilio credentials
2. Verify phone number format (E.164)
3. Ensure Twilio number is verified
4. Check circuit breaker status

### Kafka Events Not Consumed

1. Verify Kafka connection
2. Check consumer group status
3. Review topic names and configuration
4. Check for deserialization errors

### Retry Mechanism Not Working

1. Verify scheduler is enabled
2. Check retry configuration
3. Review notification status in database
4. Ensure RetryScheduler is running

## License

Copyright 2025 Airline Booking System
