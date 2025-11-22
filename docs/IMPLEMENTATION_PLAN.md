# Airline Booking System - Implementation Plan

> **Last Updated:** 2025-11-22
> **Status:** Approved
> **Review Grade:** B+ (post-revision)

## Overview

| Attribute | Value |
|-----------|-------|
| **Duration** | 8-11 months across 3 phases |
| **Architecture** | Microservices with event-driven communication |
| **Backend** | Java Spring Boot 3.2.x (Java 21 LTS) |
| **Frontend** | React 18 / Next.js 14 |
| **Database** | PostgreSQL 16 |
| **Caching** | Redis 7.x |
| **Messaging** | Apache Kafka |

---

## Table of Contents

- [Phase 1: MVP Development](#phase-1-mvp-development-3-4-months)
- [Phase 2: Enhanced Features](#phase-2-enhanced-features-2-3-months)
- [Phase 3: Scale & Optimization](#phase-3-scale--optimization-2-3-months)
- [Technical Architecture](#technical-architecture)
- [Project Structure](#project-structure)
- [Risk Mitigations](#risk-mitigations)
- [Database Schema](#database-schema)

---

## Phase 1: MVP Development (3-4 months)

### Week 0-1: Prerequisites

External service onboarding and foundational setup.

- [ ] Apply for Amadeus Self-Service API credentials
- [ ] Set up Stripe test account and obtain API keys
- [ ] Configure SendGrid domain authentication (SPF/DKIM)
- [ ] Define API contracts (OpenAPI 3.0 specifications)
- [ ] Establish coding standards and PR review process
- [ ] Create shared event schemas (`shared/event-schemas/`)

### Week 1-3: Infrastructure & Security Foundation

#### Docker Infrastructure

- [ ] Docker Compose for dev/test environments
- [ ] PostgreSQL with Flyway migrations
- [ ] Redis for session/caching
- [ ] Kafka + Zookeeper for messaging
- [ ] API Gateway (Spring Cloud Gateway)

#### Security Foundation

- [ ] Spring Security with OAuth 2.0 Resource Server
- [ ] Rate limiting at API Gateway (100 req/min default)
- [ ] CORS configuration with allowed origins
- [ ] Secret management strategy (env-based for MVP)
- [ ] Request validation and sanitization
- [ ] Security headers (X-Frame-Options, X-Content-Type-Options, CSP)

#### Observability

- [ ] Centralized logging (ELK stack in Docker)
- [ ] Health check endpoints framework
- [ ] Correlation ID propagation across services

### Week 3-6: Core Services Phase A

#### User Service

- [ ] OAuth 2.0 + OpenID Connect authentication
- [ ] JWT management (15-min access token, 30-day refresh token)
- [ ] User registration with email verification
- [ ] Role-based access control (Customer, Agent roles)
- [ ] Circuit breaker for external auth providers
- [ ] Global exception handler with RFC 9457 responses
- [ ] 80%+ unit test coverage

#### Flight Search Service

- [ ] Amadeus Self-Service API integration
- [ ] GDS response DTOs with validation
- [ ] Redis caching with 4-hour TTL
- [ ] Circuit breaker with fallback to cached results
- [ ] Mock GDS server for development/testing
- [ ] Search pagination (top 20 results)
- [ ] Response time target: < 2 seconds

### Week 6-9: Core Services Phase B

#### Booking Service

Complete state machine implementation:

```
INITIATED → PASSENGER_DETAILS → PAYMENT_PENDING →
PAYMENT_AUTHORIZED → TICKETING → CONFIRMED →
CANCELLED → REFUND_PENDING → REFUNDED
```

- [ ] Saga pattern for distributed transactions
- [ ] Optimistic locking with version column
- [ ] Booking state history audit table
- [ ] Idempotency key for duplicate prevention
- [ ] PNR creation workflow
- [ ] Passenger details management
- [ ] Compensating transactions for failure scenarios

#### Payment Service

- [ ] Stripe integration with tokenization
- [ ] Authorization → Capture flow (hold before booking)
- [ ] Compensating transaction for failed bookings
- [ ] Refund workflow with 7-day compliance tracking (US DOT)
- [ ] Payment audit logging
- [ ] PCI-DSS compliance via Stripe tokenization

### Week 9-11: Core Services Phase C

#### Notification Service

- [ ] SendGrid email integration
- [ ] Kafka event consumption
- [ ] Booking confirmation templates
- [ ] Retry mechanism for failed deliveries
- [ ] Dead letter queue for undeliverable messages

#### Integration Testing

- [ ] GDS integration tests with WireMock stubs
- [ ] Payment flow tests with Stripe test mode
- [ ] Kafka consumer/producer tests with embedded Kafka
- [ ] Database tests with Testcontainers
- [ ] Contract tests with Pact

### Week 8-14: Frontend Development (Parallel Track)

#### Week 8-10: Foundation with Mocked APIs

- [ ] Next.js 14 project with App Router
- [ ] API mocking from OpenAPI specs
- [ ] Flight search UI with filters
- [ ] Component library setup

#### Week 10-12: Core Flows

- [ ] 5-step booking wizard
- [ ] User authentication pages
- [ ] Booking confirmation page
- [ ] Error handling and user feedback

#### Week 12-14: Integration & Admin

- [ ] Integration with real backend APIs
- [ ] Basic admin panel (view bookings)
- [ ] Responsive design optimization

### Week 12-14: Hardening & Launch Prep

- [ ] End-to-end testing suite
- [ ] Performance baseline (100 concurrent users)
- [ ] Bug fixes and security hardening
- [ ] API documentation portal (Swagger UI)
- [ ] Deployment documentation
- [ ] Runbook for common operations

### Phase 1 Deliverables

| Deliverable | Target |
|-------------|--------|
| Working booking flow | End-to-end with Saga pattern |
| Security foundation | Auth, rate limiting, validation |
| Circuit breakers | All external service calls |
| Booking capacity | 100-500 daily bookings |
| Test coverage | 80%+ on core services |
| Response time | < 2s for search, < 5s for booking |

---

## Phase 2: Enhanced Features (2-3 months)

### 2.1 Search Enhancements

- [ ] Multi-city and round-trip booking logic
- [ ] Fare component and pricing unit validation
- [ ] Advanced filters (airlines, connections, time windows)
- [ ] Flexible date search (+/- 3 days)
- [ ] Second GDS integration (Sabre or Travelport)
- [ ] Search result caching optimization

### 2.2 Seat Selection & Ancillaries

- [ ] Visual seat map component
- [ ] Real-time seat availability sync with DCS
- [ ] Dynamic seat pricing tiers
  - Standard: Complimentary
  - Preferred: $10-30
  - Extra legroom: $40-100
- [ ] Baggage selection with dynamic pricing
- [ ] Meal preference selection

### 2.3 User Experience Improvements

- [ ] User dashboard (upcoming trips, history)
- [ ] Booking modifications (date changes, upgrades)
- [ ] Cancellation workflow with refund calculator
- [ ] Loyalty program number linking
- [ ] PayPal payment integration
- [ ] Digital boarding pass (Apple Wallet, Google Pay)

### 2.4 Agent Portal Foundation

- [ ] Agent authentication (8-hour session timeout)
- [ ] Quick search with saved templates
- [ ] Customer profile management
- [ ] Commission tracking system
- [ ] Booking history and customer 360 view
- [ ] Keyboard shortcuts for power users

### 2.5 Notifications Enhancement

- [ ] Twilio SMS integration
- [ ] Pre-flight reminders (24-48h before departure)
- [ ] Gate change notifications (real-time)
- [ ] Check-in reminder automation
- [ ] Delay/cancellation notifications

### Phase 2 Deliverables

| Deliverable | Target |
|-------------|--------|
| Multi-GDS search | 2+ GDS providers |
| Ancillary services | Seats, bags, meals |
| Agent portal | MVP with core workflows |
| GDS cost reduction | 60-70% via caching |
| SMS notifications | Critical flight updates |

---

## Phase 3: Scale & Optimization (2-3 months)

### 3.1 Microservices Refinement

- [ ] Service boundary optimization based on Phase 1-2 learnings
- [ ] Enhanced Saga orchestration with Choreography pattern
- [ ] Service discovery with Spring Cloud Eureka
- [ ] Distributed tracing with Jaeger/Zipkin
- [ ] API versioning strategy (URI-based: /v1, /v2)
- [ ] Service mesh evaluation (Istio/Linkerd)

### 3.2 Internationalization

- [ ] Multi-language support (5-10 languages)
  - English, Spanish, French, German, Chinese
  - react-i18next for frontend
  - Spring MessageSource for backend
- [ ] Multi-currency with real-time conversion
  - Display in user's preferred currency
  - Settlement in ticketing currency
- [ ] Timezone-aware datetime handling
- [ ] Locale-specific formatting (dates, numbers)

### 3.3 Analytics Platform

#### Data Warehouse Design (Star Schema)

```
FactBookings (measures)
├── DimPassengers (demographics, loyalty)
├── DimFlights (route, aircraft, schedule)
├── DimAirports (location, type, services)
├── DimTime (date, season, holidays)
└── DimPayment (method, status)
```

- [ ] Star schema implementation
- [ ] ETL pipeline for data warehouse population
- [ ] Real-time operational dashboard
  - Active bookings in progress
  - System health indicators
  - Payment processing status
- [ ] Financial reporting dashboard
  - Daily/monthly revenue trends
  - Payment method breakdown
  - Refund processing metrics

### Phase 3 Deliverables

| Deliverable | Target |
|-------------|--------|
| Microservices | Production-ready with observability |
| Languages | 5-10 supported |
| Currencies | Real-time conversion |
| Analytics | BI dashboards operational |

---

## Technical Architecture

```
┌─────────────────────────────────────────────────────────────┐
│            API Gateway (Spring Cloud Gateway)               │
│         [Rate Limiting, Auth, Circuit Breaker]              │
├─────────────────────────────────────────────────────────────┤
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐       │
│  │  User    │ │  Flight  │ │ Booking  │ │ Payment  │       │
│  │ Service  │ │  Search  │ │ Service  │ │ Service  │       │
│  │          │ │          │ │  (Saga)  │ │          │       │
│  └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘       │
│       │            │            │            │              │
│       │       ┌────┴────┐      │            │              │
│       │       │ Amadeus │      │            │              │
│       │       │   GDS   │      │            │              │
│       │       └─────────┘      │            │              │
│       │            │            │            │              │
│  ┌────┴────────────┴────────────┴────────────┴────┐        │
│  │         Apache Kafka (Events + Saga)            │        │
│  │    [BookingCreated, PaymentAuthorized, etc.]    │        │
│  └─────────────────────────────────────────────────┘        │
│       │            │            │                           │
│  ┌────┴─────┐ ┌────┴─────┐ ┌────┴─────┐ ┌──────────┐       │
│  │PostgreSQL│ │  Redis   │ │   ELK    │ │Notification│      │
│  │ +Flyway  │ │ (Cache)  │ │ (Logs)   │ │ Service   │       │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘       │
└─────────────────────────────────────────────────────────────┘

External Services:
┌──────────┐ ┌──────────┐ ┌──────────┐
│  Stripe  │ │ SendGrid │ │  Twilio  │
│ Payment  │ │  Email   │ │   SMS    │
└──────────┘ └──────────┘ └──────────┘
```

### Service Communication Patterns

| Pattern | Use Case |
|---------|----------|
| Synchronous (REST) | User queries, search requests |
| Asynchronous (Kafka) | Booking events, notifications |
| Saga (Choreography) | Payment-Booking consistency |
| Circuit Breaker | All external API calls |

---

## Project Structure

```
airline_agency_system/
├── docker/
│   ├── docker-compose.yml          # Production-like
│   ├── docker-compose.dev.yml      # Development
│   └── docker-compose.test.yml     # Testing
│
├── services/
│   ├── api-gateway/
│   │   ├── src/
│   │   ├── Dockerfile
│   │   └── pom.xml
│   │
│   ├── user-service/
│   │   ├── src/
│   │   │   ├── main/java/
│   │   │   └── test/java/
│   │   ├── Dockerfile
│   │   └── pom.xml
│   │
│   ├── flight-search-service/
│   │   ├── src/
│   │   ├── Dockerfile
│   │   └── pom.xml
│   │
│   ├── booking-service/
│   │   ├── src/
│   │   ├── Dockerfile
│   │   └── pom.xml
│   │
│   ├── payment-service/
│   │   ├── src/
│   │   ├── Dockerfile
│   │   └── pom.xml
│   │
│   ├── notification-service/
│   │   ├── src/
│   │   ├── Dockerfile
│   │   └── pom.xml
│   │
│   └── analytics-service/
│       ├── src/
│       ├── Dockerfile
│       └── pom.xml
│
├── frontend/
│   ├── customer-portal/            # Next.js 14
│   │   ├── app/
│   │   ├── components/
│   │   ├── lib/
│   │   ├── package.json
│   │   └── Dockerfile
│   │
│   └── agent-dashboard/            # Next.js 14
│       ├── app/
│       ├── components/
│       ├── lib/
│       ├── package.json
│       └── Dockerfile
│
├── shared/
│   ├── common-dto/                 # Shared DTOs
│   │   ├── src/
│   │   └── pom.xml
│   │
│   ├── event-schemas/              # Kafka event schemas
│   │   ├── booking-events.json
│   │   ├── payment-events.json
│   │   └── notification-events.json
│   │
│   └── security-lib/               # Shared security utils
│       ├── src/
│       └── pom.xml
│
├── infrastructure/
│   ├── flyway/
│   │   └── migrations/
│   │       ├── V1__initial_schema.sql
│   │       ├── V2__add_audit_tables.sql
│   │       └── V3__add_indexes.sql
│   │
│   └── elk/
│       ├── elasticsearch/
│       ├── logstash/
│       └── kibana/
│
├── docs/
│   ├── api/                        # OpenAPI specs
│   │   ├── user-service.yaml
│   │   ├── flight-search.yaml
│   │   ├── booking-service.yaml
│   │   └── payment-service.yaml
│   │
│   ├── architecture/
│   │   ├── ARCHITECTURE.md
│   │   └── diagrams/
│   │
│   ├── PRD.md
│   └── IMPLEMENTATION_PLAN.md
│
├── pom.xml                         # Parent POM
├── README.md
└── CLAUDE.md
```

---

## Risk Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| GDS Integration Failures | High | Severe | Circuit breaker + cache fallback from Phase 1 |
| Payment-Booking Inconsistency | Medium | Severe | Saga pattern with compensating transactions |
| Concurrent Booking Conflicts | High | High | Optimistic locking + real-time verification before payment |
| Security Vulnerabilities | Medium | Severe | Security foundation in Week 1-3, dependency scanning |
| External Service Delays | Medium | High | Prerequisites week for API onboarding, mock servers |
| Performance Under Load | Medium | High | Performance baseline testing, caching strategy |

### GDS Circuit Breaker Implementation

```java
@Service
public class FlightSearchService {

    @CircuitBreaker(name = "amadeus", fallbackMethod = "searchFallback")
    @Retry(name = "amadeus")
    @TimeLimiter(name = "amadeus")
    public CompletableFuture<FlightSearchResponse> search(SearchRequest req) {
        return amadeusClient.search(req);
    }

    public CompletableFuture<FlightSearchResponse> searchFallback(
            SearchRequest req, Throwable t) {
        return cacheService.getCachedResults(req)
            .orElse(FlightSearchResponse.serviceUnavailable());
    }
}
```

### Booking Saga Flow

```
1. CreateBookingCommand     → BookingCreatedEvent
2. ReservePaymentCommand    → PaymentReservedEvent (authorization only)
3. CreatePNRCommand         → PNRCreatedEvent
4. CapturePaymentCommand    → PaymentCapturedEvent
5. SendConfirmationCommand  → ConfirmationSentEvent

Compensating Transactions:
- PNR creation fails   → Release payment authorization
- Payment capture fails → Cancel PNR
- Confirmation fails   → Log for manual retry (non-critical)
```

---

## Database Schema

### Core Tables

```sql
-- Users
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER',
    email_verified BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    version INTEGER DEFAULT 1 NOT NULL
);

-- Flights
CREATE TABLE flights (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    flight_number VARCHAR(10) NOT NULL,
    airline_id UUID NOT NULL REFERENCES airlines(id),
    origin_airport VARCHAR(3) NOT NULL,
    destination_airport VARCHAR(3) NOT NULL,
    departure_datetime TIMESTAMP WITH TIME ZONE NOT NULL,
    arrival_datetime TIMESTAMP WITH TIME ZONE NOT NULL,
    flight_status VARCHAR(20) DEFAULT 'SCHEDULED',
    economy_available INTEGER DEFAULT 0,
    business_available INTEGER DEFAULT 0,
    base_price DECIMAL(10,2) NOT NULL,
    currency CHAR(3) DEFAULT 'USD',
    gds_provider VARCHAR(20) NOT NULL,
    last_synced_at TIMESTAMP,
    version INTEGER DEFAULT 1 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_flights_search ON flights(
    origin_airport, destination_airport, departure_datetime
);

-- Bookings
CREATE TABLE bookings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_reference VARCHAR(6) UNIQUE NOT NULL,
    user_id UUID REFERENCES users(id),
    flight_id UUID NOT NULL REFERENCES flights(id),
    booking_status VARCHAR(30) NOT NULL DEFAULT 'INITIATED',
    total_amount DECIMAL(10,2) NOT NULL,
    currency CHAR(3) DEFAULT 'USD',
    contact_email VARCHAR(255) NOT NULL,
    contact_phone VARCHAR(20),
    gds_pnr VARCHAR(10),
    booking_channel VARCHAR(20) DEFAULT 'WEB',
    idempotency_key VARCHAR(64) UNIQUE,
    expires_at TIMESTAMP,
    created_by_agent_id UUID,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    version INTEGER DEFAULT 1 NOT NULL
);

CREATE INDEX idx_bookings_reference ON bookings(booking_reference);
CREATE INDEX idx_bookings_user ON bookings(user_id, created_at DESC);

-- Booking State History (Audit)
CREATE TABLE booking_state_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(id),
    from_state VARCHAR(30),
    to_state VARCHAR(30) NOT NULL,
    reason VARCHAR(255),
    changed_by UUID,
    changed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    metadata JSONB
);

CREATE INDEX idx_booking_state_history ON booking_state_history(booking_id);

-- Payments
CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(id),
    payment_method VARCHAR(20) NOT NULL,
    payment_provider VARCHAR(20) NOT NULL,
    transaction_id VARCHAR(100),
    amount DECIMAL(10,2) NOT NULL,
    currency CHAR(3) DEFAULT 'USD',
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    card_last_four VARCHAR(4),
    authorization_code VARCHAR(50),
    captured_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Payment Audit
CREATE TABLE payment_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id UUID NOT NULL REFERENCES payments(id),
    action VARCHAR(30) NOT NULL,
    amount DECIMAL(10,2),
    currency CHAR(3),
    gateway_response JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payment_audit ON payment_audit(payment_id);
```

### Booking States

| State | Description |
|-------|-------------|
| INITIATED | Booking started, collecting passenger details |
| PASSENGER_DETAILS | Passenger information submitted |
| PAYMENT_PENDING | Awaiting payment |
| PAYMENT_AUTHORIZED | Payment held, awaiting confirmation |
| TICKETING | Creating PNR in GDS |
| CONFIRMED | Booking complete, ticket issued |
| CANCELLED | Booking cancelled by user/agent |
| REFUND_PENDING | Refund requested |
| REFUND_PROCESSING | Refund in progress |
| REFUNDED | Refund completed |

---

## Next Steps

1. **Week 0**: Begin external service onboarding (Amadeus, Stripe, SendGrid)
2. **Week 1**: Set up Docker infrastructure and database migrations
3. **Week 2**: Create shared event schemas and API contracts
4. **Week 3**: Start User Service implementation

---

## References

- [PRD Document](./PRD.md)
- [Amadeus Self-Service APIs](https://developers.amadeus.com/)
- [Stripe API Documentation](https://stripe.com/docs/api)
- [Spring Boot 3.x Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
