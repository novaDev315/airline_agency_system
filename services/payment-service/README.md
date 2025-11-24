# Payment Service

Payment processing service with Stripe integration for the Airline Booking System.

## Overview

The Payment Service handles all payment operations including authorization, capture, cancellation, and refunds. It integrates with Stripe for payment processing and maintains PCI compliance by never storing sensitive card data.

## Features

- **Payment Authorization**: Hold funds without charging (manual capture)
- **Payment Capture**: Capture authorized funds when booking confirmed
- **Payment Cancellation**: Cancel authorization and release funds
- **Refund Processing**: Full and partial refunds
- **Stripe Webhook Handling**: Process real-time payment events from Stripe
- **Kafka Event Integration**: Publish/consume payment and booking events
- **Audit Logging**: Complete audit trail for all payment operations
- **PCI Compliance**: Never stores raw card data, uses Stripe tokenization

## Architecture

### Payment Flow

1. **Authorization** (Booking Created)
   - Frontend tokenizes card via Stripe.js
   - Service creates PaymentIntent with manual capture
   - Funds are held but not charged
   - Returns authorization details

2. **Capture** (Booking Confirmed)
   - Service captures the authorized PaymentIntent
   - Funds are transferred
   - Publishes PaymentCapturedEvent

3. **Refund** (Booking Cancelled)
   - Creates Refund in Stripe
   - Updates payment status
   - Supports partial refunds

## API Endpoints

### Payment Operations

```
POST   /api/v1/payments/authorize        - Authorize payment
POST   /api/v1/payments/{id}/capture     - Capture payment
POST   /api/v1/payments/{id}/cancel      - Cancel authorization
POST   /api/v1/payments/{id}/refund      - Process refund
GET    /api/v1/payments/{id}             - Get payment details
GET    /api/v1/payments/booking/{id}     - Get payments for booking
GET    /api/v1/payments/{id}/refund-status - Get refund status
```

### Webhook

```
POST   /api/v1/payments/webhook          - Stripe webhook endpoint
```

## Configuration

### Environment Variables

Required environment variables (see `.env.example`):

```bash
# Stripe (REQUIRED)
STRIPE_API_KEY=sk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...

# Database
DB_HOST=localhost
DB_PORT=5432
DB_NAME=airline_booking

# Kafka
KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Redis
REDIS_HOST=localhost
REDIS_PORT=6379
```

### Stripe Setup

1. Create Stripe account at https://stripe.com
2. Get API keys from https://dashboard.stripe.com/apikeys
3. Configure webhook endpoint:
   - URL: `https://your-domain.com/api/v1/payments/webhook`
   - Events: `payment_intent.succeeded`, `payment_intent.payment_failed`, `charge.refunded`
4. Copy webhook signing secret

## Development

### Prerequisites

- Java 17+
- Maven 3.9+
- PostgreSQL 14+
- Kafka
- Redis
- Docker (optional)

### Build

```bash
# Build with Maven
mvn clean package

# Build Docker image
docker build -t payment-service:latest .
```

### Run Locally

```bash
# Using Maven
mvn spring-boot:run

# Using JAR
java -jar target/payment-service-1.0.0-SNAPSHOT.jar

# Using Docker
docker run -p 8084:8084 --env-file .env payment-service:latest
```

### Run with Docker Compose

```bash
# From project root
docker-compose up payment-service
```

## Testing

### Payment Authorization Test

```bash
curl -X POST http://localhost:8084/api/v1/payments/authorize \
  -H "Content-Type: application/json" \
  -d '{
    "bookingId": "BK123456",
    "paymentMethodId": "pm_card_visa",
    "amount": 299.99,
    "currency": "USD",
    "customerEmail": "customer@example.com",
    "paymentMethod": "CREDIT_CARD"
  }'
```

### Payment Capture Test

```bash
curl -X POST http://localhost:8084/api/v1/payments/{payment-id}/capture
```

### Refund Test

```bash
curl -X POST http://localhost:8084/api/v1/payments/{payment-id}/refund \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 100.00,
    "reason": "Customer requested refund"
  }'
```

### Test Stripe Webhook Locally

Use Stripe CLI:

```bash
# Install Stripe CLI
brew install stripe/stripe-cli/stripe

# Login
stripe login

# Forward webhooks to local service
stripe listen --forward-to localhost:8084/api/v1/payments/webhook

# Trigger test webhook
stripe trigger payment_intent.succeeded
```

## Kafka Events

### Published Events (payment-events topic)

- `PaymentAuthorizedEvent` - Payment authorized successfully
- `PaymentCapturedEvent` - Payment captured successfully
- `PaymentFailedEvent` - Payment failed
- `RefundCompletedEvent` - Refund processed successfully

### Consumed Events (booking-events topic)

- `BookingCreatedEvent` - Auto-authorize payment
- `BookingConfirmedEvent` - Auto-capture payment
- `BookingCancelledEvent` - Process refund or cancel authorization

## Database Schema

### payments table

- `id` (UUID) - Primary key
- `booking_id` - Reference to booking
- `transaction_id` - Stripe PaymentIntent ID
- `payment_method` - CREDIT_CARD, DEBIT_CARD, etc.
- `payment_provider` - STRIPE, PAYPAL, etc.
- `amount` - Payment amount
- `currency` - Currency code
- `payment_status` - PENDING, AUTHORIZED, CAPTURED, FAILED, REFUNDED
- `card_last_four` - Last 4 digits (PCI compliant)
- `card_brand` - Card brand (visa, mastercard, etc.)
- `refunded_amount` - Total refunded amount
- `authorized_at` - Authorization timestamp
- `captured_at` - Capture timestamp
- `refunded_at` - Refund timestamp
- Timestamps: `created_at`, `updated_at`

### payment_audits table

- `id` (UUID) - Primary key
- `payment_id` - Reference to payment
- `action` - AUTHORIZE, CAPTURE, REFUND, CANCEL
- `amount` - Transaction amount
- `gateway_response` - Full Stripe response (JSONB)
- `error_message` - Error details if failed
- `initiated_by` - User or system
- `ip_address` - Client IP
- `created_at` - Audit timestamp

## PCI Compliance

This service maintains PCI compliance by:

1. **Never storing sensitive card data**
   - No raw card numbers
   - No CVV codes
   - Only last 4 digits stored

2. **Stripe tokenization**
   - Cards tokenized on client-side via Stripe.js
   - Only tokens sent to backend

3. **Secure logging**
   - Filters card numbers from logs
   - Sanitizes error messages

4. **Audit trail**
   - Complete history of all operations
   - Immutable audit logs

5. **Encrypted communication**
   - HTTPS only in production
   - Webhook signature verification

## Monitoring

### Health Check

```bash
curl http://localhost:8084/actuator/health
```

### Metrics

```bash
curl http://localhost:8084/actuator/metrics
curl http://localhost:8084/actuator/prometheus
```

## Troubleshooting

### Payment Authorization Fails

- Check Stripe API key is valid
- Verify payment method ID from frontend
- Check Stripe dashboard for error details
- Review logs for detailed error messages

### Webhook Not Working

- Verify webhook secret matches Stripe dashboard
- Check webhook signature verification
- Ensure webhook URL is accessible from internet
- Use Stripe CLI for local testing

### Kafka Events Not Published

- Check Kafka connection
- Verify topic exists
- Check producer configuration
- Review logs for Kafka errors

## Security Considerations

- API Gateway should handle authentication
- Webhook endpoint validates Stripe signatures
- Rate limiting recommended for payment endpoints
- IP allowlisting for webhook endpoint
- Secrets stored in environment variables, never in code

## License

Copyright 2024 Airline Booking System
