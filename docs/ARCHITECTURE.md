# Airline Booking System - Solution Architecture

> **Version:** 1.0.0
> **Last Updated:** 2025-11-22
> **Status:** Implementation Ready
> **Architecture Grade:** A-

## Executive Summary

This document defines the comprehensive solution architecture for a greenfield Travel Agency Airline Booking System. The architecture employs a microservices pattern with event-driven communication, enabling independent scaling and deployment of services while maintaining data consistency through the Saga pattern.

### Key Design Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| **Architecture Pattern** | Microservices with API Gateway | Independent scaling, technology flexibility, fault isolation |
| **Communication** | REST (sync) + Kafka (async) | Balance between simplicity and decoupling |
| **Data Consistency** | Saga Pattern (Choreography) | Distributed transaction management without 2PC overhead |
| **Caching Strategy** | Multi-layer (CDN + Redis) | 70-90% GDS cost reduction, <2s response times |
| **Security Model** | OAuth 2.0 + JWT | Industry standard, stateless validation |
| **Deployment** | Kubernetes on AWS EKS | Auto-scaling, self-healing, cloud-native |

---

## System Context (C4 Level 1)

```mermaid
graph TB
    subgraph "Users"
        C[Customers]
        A[Travel Agents]
        AD[Admins]
    end

    subgraph "Airline Booking System"
        ABS[Booking Platform]
    end

    subgraph "External Systems"
        GDS[GDS Providers<br/>Amadeus/Sabre]
        PS[Payment Services<br/>Stripe/PayPal]
        NS[Notification Services<br/>SendGrid/Twilio]
        AS[Airline Systems<br/>DCS/PNR]
    end

    C --> ABS
    A --> ABS
    AD --> ABS
    ABS --> GDS
    ABS --> PS
    ABS --> NS
    ABS --> AS
```

---

## Container Architecture (C4 Level 2)

```mermaid
graph TB
    subgraph "Client Applications"
        WEB[Customer Portal<br/>React/Next.js]
        AGENT[Agent Dashboard<br/>React/Next.js]
        MOBILE[Mobile PWA]
    end

    subgraph "API Layer"
        GW[API Gateway<br/>Spring Cloud Gateway]
    end

    subgraph "Microservices"
        US[User Service<br/>Spring Boot]
        FS[Flight Search<br/>Spring Boot]
        BS[Booking Service<br/>Spring Boot]
        PS[Payment Service<br/>Spring Boot]
        NS[Notification Service<br/>Spring Boot]
        AS[Analytics Service<br/>Spring Boot]
    end

    subgraph "Data Layer"
        PG[(PostgreSQL<br/>Primary DB)]
        RD[(Redis<br/>Cache)]
        MQ[Apache Kafka<br/>Events]
    end

    subgraph "External"
        EXT[External Services]
    end

    WEB --> GW
    AGENT --> GW
    MOBILE --> GW
    GW --> US
    GW --> FS
    GW --> BS
    GW --> PS

    US --> PG
    FS --> RD
    BS --> PG
    PS --> PG

    BS --> MQ
    PS --> MQ
    MQ --> NS
    MQ --> AS

    FS --> EXT
    PS --> EXT
    NS --> EXT
```

---

## Service Architecture Details

### 1. API Gateway Service

**Purpose:** Single entry point for all client requests with cross-cutting concerns

**Responsibilities:**
- Request routing and load balancing
- Authentication/Authorization (OAuth 2.0)
- Rate limiting (Token Bucket algorithm)
- Circuit breaking for backend services
- Request/Response transformation
- API versioning (URI-based: /v1, /v2)

**Technology Stack:**
- Spring Cloud Gateway 4.x
- Spring Security OAuth 2.0
- Resilience4j Circuit Breaker
- Redis for rate limiting state

**Key Configurations:**
```yaml
Routes:
  - /api/v1/users/** → User Service
  - /api/v1/flights/** → Flight Search Service
  - /api/v1/bookings/** → Booking Service
  - /api/v1/payments/** → Payment Service

Rate Limits:
  - Free Tier: 100 req/min, 1,000 req/day
  - Premium: 1,000 req/min, 1M req/day
  - Agent: 5,000 req/min, unlimited daily

Circuit Breaker:
  - Failure Threshold: 50%
  - Wait Duration: 30s
  - Minimum Calls: 10
```

### 2. User Service

**Purpose:** Identity management, authentication, and authorization

**Responsibilities:**
- User registration with email verification
- OAuth 2.0 + OpenID Connect authentication
- JWT token management (access: 15min, refresh: 30d)
- Role-based access control (RBAC)
- Profile management
- Password reset workflows

**Database Schema:**
```sql
users: id, email, password_hash, first_name, last_name,
       role, email_verified, created_at, updated_at, version

user_profiles: user_id, phone, date_of_birth, nationality,
               passport_number, passport_expiry, preferences

user_sessions: id, user_id, token_hash, expires_at,
               ip_address, user_agent, created_at
```

**API Endpoints:**
- POST /auth/register
- POST /auth/login
- POST /auth/refresh
- POST /auth/logout
- GET /users/profile
- PUT /users/profile

### 3. Flight Search Service

**Purpose:** GDS integration and flight inventory management

**Responsibilities:**
- Real-time flight search via GDS APIs
- Multi-city and round-trip logic
- Fare rules evaluation
- Caching strategy implementation
- Mock GDS for development
- Search result ranking

**Caching Strategy:**
```
Cache Layers:
1. CDN: Static data (airports, airlines) - 7-30 days
2. Redis L1: Flight schedules - 12-24 hours
3. Redis L2: Search results - 2-4 hours
4. Redis L3: User sessions - 15-30 minutes

Expected Performance:
- Cache Hit Ratio: 92%
- GDS Cost Reduction: 70-90%
- Response Time: <2 seconds
```

**Integration Pattern:**
```java
@CircuitBreaker(name = "amadeus", fallbackMethod = "searchFallback")
@Retry(name = "amadeus", maxAttempts = 3)
@TimeLimiter(name = "amadeus", timeoutDuration = "5s")
public CompletableFuture<FlightSearchResponse> search(SearchRequest req) {
    return amadeusClient.search(req);
}
```

### 4. Booking Service

**Purpose:** Reservation lifecycle management with distributed transactions

**State Machine:**
```mermaid
stateDiagram-v2
    [*] --> INITIATED
    INITIATED --> PASSENGER_DETAILS
    PASSENGER_DETAILS --> PAYMENT_PENDING
    PAYMENT_PENDING --> PAYMENT_AUTHORIZED
    PAYMENT_AUTHORIZED --> TICKETING
    TICKETING --> CONFIRMED
    CONFIRMED --> [*]

    PAYMENT_AUTHORIZED --> PAYMENT_FAILED
    PAYMENT_FAILED --> CANCELLED

    CONFIRMED --> CANCELLED
    CANCELLED --> REFUND_PENDING
    REFUND_PENDING --> REFUND_PROCESSING
    REFUND_PROCESSING --> REFUNDED
    REFUNDED --> [*]
```

**Saga Orchestration:**
```
1. CreateBookingCommand → BookingCreatedEvent
2. ReservePaymentCommand → PaymentReservedEvent
3. CreatePNRCommand → PNRCreatedEvent
4. CapturePaymentCommand → PaymentCapturedEvent
5. SendConfirmationCommand → ConfirmationSentEvent

Compensating Transactions:
- PNR fails → Release payment authorization
- Payment capture fails → Cancel PNR
- Any failure → Rollback to previous state
```

**Database Design:**
```sql
bookings: id, booking_reference, user_id, flight_id,
          booking_status, total_amount, currency,
          contact_email, contact_phone, gds_pnr,
          idempotency_key, version, created_at, updated_at

booking_passengers: booking_id, passenger_id,
                   seat_number, ticket_number,
                   fare_class, baggage_allowance

booking_state_history: booking_id, from_state, to_state,
                      reason, changed_by, changed_at, metadata
```

### 5. Payment Service

**Purpose:** PCI-compliant payment processing with multiple gateways

**Responsibilities:**
- Payment tokenization (never store raw cards)
- Authorization → Capture flow
- Refund processing (7-day DOT compliance)
- Multi-currency support
- 3D Secure handling
- Payment audit logging

**Integration Flow:**
```
1. Frontend: Collect card → Tokenize with Stripe.js
2. Backend: Receive token → Create PaymentIntent
3. Authorize: Hold funds (no capture)
4. Booking: Confirm reservation
5. Capture: Charge authorized amount
6. Failure: Release authorization

Refund Flow:
1. Validate refund eligibility
2. Calculate refund amount per rules
3. Process refund via gateway
4. Update booking status
5. Send confirmation
```

### 6. Notification Service

**Purpose:** Multi-channel customer communication

**Responsibilities:**
- Email notifications (SendGrid)
- SMS notifications (Twilio)
- Push notifications (Firebase)
- Template management
- Delivery tracking
- Retry logic with exponential backoff

**Event Handlers:**
```yaml
BookingCreatedEvent:
  - Send confirmation email
  - Send SMS if opted-in

PaymentAuthorizedEvent:
  - Send payment receipt

FlightDelayedEvent:
  - Send SMS alert
  - Send push notification
  - Send email update

CheckInAvailableEvent:
  - Send reminder (24h before)
```

---

## Data Architecture

### Primary Database (PostgreSQL)

**Design Principles:**
- ACID compliance for critical transactions
- Optimistic locking for concurrent updates
- Version fields for conflict detection
- Comprehensive audit trails

**Optimization:**
```sql
-- Critical Indexes
CREATE INDEX idx_flights_search
ON flights(origin_airport, destination_airport, departure_datetime);

CREATE INDEX idx_bookings_reference
ON bookings(booking_reference);

CREATE INDEX idx_bookings_user
ON bookings(user_id, created_at DESC);

-- Partitioning for scale
CREATE TABLE bookings_2025 PARTITION OF bookings
FOR VALUES FROM ('2025-01-01') TO ('2026-01-01');
```

### Caching Layer (Redis)

**Cache Design:**
```yaml
Namespaces:
  flight:schedule:{route}:{date} - TTL: 24h
  flight:search:{hash} - TTL: 4h
  flight:availability:{id} - TTL: 2h
  user:session:{token} - TTL: 30m
  booking:draft:{id} - TTL: 20m

Eviction Policy: allkeys-lru
Memory Limit: 4GB (production)
Persistence: RDB snapshots every 5 min
```

### Event Store (Kafka)

**Topic Design:**
```yaml
Topics:
  booking-events:
    - Partitions: 10
    - Retention: 30 days
    - Replication: 3

  payment-events:
    - Partitions: 5
    - Retention: 90 days
    - Replication: 3

  notification-events:
    - Partitions: 3
    - Retention: 7 days
    - Replication: 2

Consumer Groups:
  - notification-service-group
  - analytics-service-group
  - audit-service-group
```

---

## Security Architecture

### Authentication & Authorization

```yaml
OAuth 2.0 Configuration:
  Grant Types:
    - Authorization Code (web)
    - Refresh Token
    - Client Credentials (service-to-service)

  Token Configuration:
    Access Token:
      - Lifetime: 15 minutes
      - Algorithm: RS256
      - Claims: sub, email, roles, exp

    Refresh Token:
      - Lifetime: 30 days (customers)
      - Lifetime: 8 hours (agents)
      - Rotation: true

RBAC Roles:
  - CUSTOMER: Basic booking operations
  - AGENT: Customer management, bookings
  - SENIOR_AGENT: Refunds, modifications
  - ADMIN: Full system access
  - SUPER_ADMIN: Configuration, user management
```

### API Security

```yaml
Security Headers:
  X-Content-Type-Options: nosniff
  X-Frame-Options: DENY
  X-XSS-Protection: 1; mode=block
  Strict-Transport-Security: max-age=31536000
  Content-Security-Policy: default-src 'self'

Input Validation:
  - SQL injection prevention via prepared statements
  - XSS prevention via output encoding
  - Request size limits: 10MB
  - File upload restrictions

Rate Limiting:
  - Per IP: 1000 req/hour
  - Per User: Based on tier
  - DDoS protection via CloudFlare
```

---

## Infrastructure Architecture

### Deployment Topology

```yaml
Production Environment (AWS):
  Region: us-east-1 (primary), us-west-2 (DR)

  Compute:
    - EKS Cluster: 3 master nodes, 5-20 worker nodes
    - Node Type: t3.large (baseline), c5.xlarge (peak)
    - Auto-scaling: CPU > 70%, Memory > 80%

  Database:
    - RDS PostgreSQL: db.r5.xlarge
    - Multi-AZ: true
    - Read Replicas: 2
    - Backup: Daily snapshots, 30-day retention

  Caching:
    - ElastiCache Redis: cache.r6g.xlarge
    - Cluster Mode: enabled
    - Replicas: 2 per shard

  Messaging:
    - MSK (Managed Kafka): kafka.m5.large
    - Brokers: 3
    - Storage: 1TB per broker
```

### High Availability Design

```yaml
Availability Targets:
  - System Uptime: 99.99% (52 min/year downtime)
  - RTO: 1 hour
  - RPO: 5 minutes

Strategies:
  - Multi-AZ deployments
  - Auto-scaling groups
  - Health checks every 30s
  - Circuit breakers on all external calls
  - Graceful degradation
  - Cache fallbacks
```

### Disaster Recovery

```yaml
Backup Strategy:
  - Database: Continuous replication to DR region
  - Application State: Stored in external services
  - Configuration: GitOps with ArgoCD

Recovery Procedures:
  1. Detect failure via monitoring
  2. Initiate DR runbook
  3. Promote DR database to primary
  4. Update DNS to DR endpoints
  5. Verify system functionality
  6. Communicate status to users
```

---

## Performance Requirements

### Service Level Objectives (SLOs)

| Metric | Target | Measurement |
|--------|--------|-------------|
| **Search Response Time** | p95 < 2s | API Gateway metrics |
| **Booking Success Rate** | > 99.5% | Booking Service metrics |
| **Payment Success Rate** | > 98% | Payment Service metrics |
| **Availability** | 99.99% | Uptime monitoring |
| **Error Rate** | < 0.1% | APM tools |
| **Cache Hit Ratio** | > 90% | Redis metrics |

### Capacity Planning

```yaml
Expected Load:
  - Daily Active Users: 100,000
  - Peak Concurrent Users: 10,000
  - Searches per Second: 100
  - Bookings per Hour: 1,000
  - Database Size Growth: 10GB/month

Resource Requirements:
  - Application Pods: 20-50
  - Database Connections: 200
  - Redis Memory: 4-8GB
  - Kafka Storage: 3TB
  - Network Bandwidth: 100 Mbps
```

---

## Monitoring & Observability

### Three Pillars of Observability

```yaml
Metrics (Prometheus + Grafana):
  - Request rate, latency, errors
  - Resource utilization
  - Business KPIs
  - Custom application metrics

Logs (ELK Stack):
  - Centralized logging
  - Structured JSON format
  - Correlation IDs
  - Log levels: ERROR, WARN, INFO, DEBUG

Traces (Jaeger):
  - Distributed tracing
  - Request flow visualization
  - Performance bottleneck identification
  - Service dependency mapping
```

### Alert Configuration

```yaml
Critical Alerts (Page immediately):
  - Service down > 1 minute
  - Error rate > 5%
  - Database connection pool exhausted
  - Payment gateway unreachable

Warning Alerts (Notify team):
  - Response time > SLO
  - Cache hit ratio < 80%
  - Disk usage > 80%
  - Failed background jobs > 10

Business Alerts:
  - Booking conversion < 2%
  - Daily revenue < threshold
  - Unusual refund patterns
```

---

## Technology Decisions Record

### ADR-001: Microservices Architecture

**Status:** Accepted

**Context:** Need to build scalable booking platform supporting multiple user types

**Decision:** Adopt microservices architecture with clear service boundaries

**Consequences:**
- ✅ Independent scaling and deployment
- ✅ Technology flexibility per service
- ✅ Fault isolation
- ❌ Increased operational complexity
- ❌ Distributed transaction challenges

### ADR-002: Event-Driven Communication

**Status:** Accepted

**Context:** Services need to communicate without tight coupling

**Decision:** Use Apache Kafka for asynchronous event streaming

**Consequences:**
- ✅ Loose coupling between services
- ✅ Event sourcing capability
- ✅ Scalable message processing
- ❌ Eventual consistency complexities
- ❌ Additional infrastructure to manage

### ADR-003: Saga Pattern for Transactions

**Status:** Accepted

**Context:** Need distributed transactions across multiple services

**Decision:** Implement choreography-based Saga pattern

**Consequences:**
- ✅ No distributed lock manager needed
- ✅ Services remain autonomous
- ✅ Better performance than 2PC
- ❌ Complex compensation logic
- ❌ Difficult debugging

---

## Migration & Evolution Strategy

### Phase 1 to Phase 2 Evolution

```yaml
Database Evolution:
  - Add read replicas for search queries
  - Implement partitioning for bookings table
  - Optimize indexes based on query patterns

Service Evolution:
  - Extract Analytics Service from monolith
  - Add second GDS provider integration
  - Implement advanced caching strategies

Infrastructure Evolution:
  - Migrate from single to multi-region
  - Add CDN for static assets
  - Implement service mesh (Istio)
```

### Long-term Roadmap

```yaml
Year 1:
  - Core booking functionality
  - Single GDS integration
  - Basic analytics

Year 2:
  - Multi-GDS support
  - Advanced analytics platform
  - Mobile applications
  - AI-powered recommendations

Year 3:
  - Global expansion
  - White-label platform
  - Blockchain ticketing
  - Real-time pricing optimization
```

---

## Appendix: Reference Configurations

### Docker Compose Structure

```yaml
version: '3.8'
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: airline_booking
      POSTGRES_USER: booking_user
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./infrastructure/flyway/migrations:/docker-entrypoint-initdb.d

  redis:
    image: redis:7-alpine
    command: redis-server --appendonly yes
    volumes:
      - redis_data:/data

  kafka:
    image: confluentinc/cp-kafka:7.5.0
    environment:
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
    depends_on:
      - zookeeper
```

### Kubernetes Deployment Template

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: booking-service
spec:
  replicas: 3
  selector:
    matchLabels:
      app: booking-service
  template:
    metadata:
      labels:
        app: booking-service
    spec:
      containers:
      - name: booking-service
        image: airline/booking-service:1.0.0
        ports:
        - containerPort: 8080
        env:
        - name: SPRING_PROFILES_ACTIVE
          value: production
        resources:
          requests:
            memory: "512Mi"
            cpu: "500m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
        livenessProbe:
          httpGet:
            path: /actuator/health/liveness
            port: 8080
          initialDelaySeconds: 60
        readinessProbe:
          httpGet:
            path: /actuator/health/readiness
            port: 8080
          initialDelaySeconds: 30
```

---

## Document Control

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0.0 | 2025-11-22 | Solution Architect | Initial architecture design |

## Review Sign-off

- [ ] Technical Lead
- [ ] Security Architect
- [ ] DevOps Lead
- [ ] Product Manager
- [ ] Engineering Manager