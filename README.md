# ✈️ Airline Agency Booking System

A comprehensive, production-ready airline booking platform built with microservices architecture, supporting both B2C (customers) and B2B (travel agents) workflows.

## 🎯 Project Overview

This system provides a complete airline booking solution with GDS integration, real-time flight search, secure payment processing, and comprehensive booking management capabilities.

### Key Features

- 🔍 **Real-time Flight Search** - Integration with Amadeus GDS for live availability
- 💳 **Secure Payment Processing** - PCI-compliant payment handling via Stripe
- 📱 **Dual Interface** - Separate portals for customers and travel agents
- 🔄 **Distributed Transactions** - Saga pattern for reliable booking workflows
- 📊 **Analytics Dashboard** - Real-time business intelligence and reporting
- 🚀 **High Performance** - Sub-2 second search with intelligent caching
- 🔒 **Enterprise Security** - OAuth 2.0, JWT, and comprehensive audit trails

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────┐
│            API Gateway (Spring Cloud Gateway)    │
├─────────────────────────────────────────────────┤
│  User    │  Flight  │ Booking  │ Payment │ More │
│ Service  │  Search  │ Service  │ Service │ ...  │
├─────────────────────────────────────────────────┤
│         Apache Kafka (Event Streaming)          │
├─────────────────────────────────────────────────┤
│ PostgreSQL │  Redis  │   ELK    │ Monitoring    │
└─────────────────────────────────────────────────┘
```

## 🚀 Quick Start

### Prerequisites

- Java 21 LTS
- Node.js 18+
- Docker & Docker Compose
- Maven 3.8+
- Git

### Development Setup

```bash
# Clone the repository
git clone https://github.com/your-org/airline_agency_system.git
cd airline_agency_system

# Start infrastructure services
docker-compose -f docker/docker-compose.dev.yml up -d

# Run database migrations
mvn flyway:migrate

# Start API Gateway
cd services/api-gateway && mvn spring-boot:run

# Start other services (in separate terminals)
cd services/user-service && mvn spring-boot:run
cd services/flight-search-service && mvn spring-boot:run
cd services/booking-service && mvn spring-boot:run

# Start frontend (in another terminal)
cd frontend/customer-portal && npm install && npm run dev
```

Access the application:
- Customer Portal: http://localhost:3000
- Agent Dashboard: http://localhost:3001
- API Gateway: http://localhost:8080
- API Documentation: http://localhost:8080/swagger-ui

## 📁 Project Structure

```
airline_agency_system/
├── docker/                     # Docker configurations
│   ├── docker-compose.yml      # Production setup
│   ├── docker-compose.dev.yml  # Development setup
│   └── docker-compose.test.yml # Testing setup
├── services/                   # Microservices
│   ├── api-gateway/           # API Gateway service
│   ├── user-service/          # Authentication & users
│   ├── flight-search-service/ # GDS integration & search
│   ├── booking-service/       # Booking management
│   ├── payment-service/       # Payment processing
│   └── notification-service/  # Email/SMS notifications
├── frontend/                   # Frontend applications
│   ├── customer-portal/       # Customer-facing UI
│   └── agent-dashboard/       # Agent management UI
├── shared/                     # Shared libraries
│   ├── common-dto/            # Common data models
│   ├── event-schemas/         # Kafka event schemas
│   └── security-lib/          # Security utilities
├── infrastructure/             # Infrastructure code
│   └── flyway/migrations/     # Database migrations
└── docs/                      # Documentation
```

## 🛠️ Technology Stack

### Backend
- **Framework**: Spring Boot 3.2.x (Java 21)
- **API Gateway**: Spring Cloud Gateway
- **Security**: Spring Security, OAuth 2.0, JWT
- **Database**: PostgreSQL 16
- **Caching**: Redis 7.x
- **Messaging**: Apache Kafka
- **Search**: Elasticsearch

### Frontend
- **Framework**: React 18, Next.js 14
- **Styling**: Tailwind CSS
- **State Management**: Zustand
- **API Client**: Axios
- **Testing**: Jest, React Testing Library

### Infrastructure
- **Containerization**: Docker
- **Orchestration**: Kubernetes
- **CI/CD**: GitHub Actions
- **Monitoring**: Prometheus, Grafana
- **Logging**: ELK Stack

### External Services
- **GDS**: Amadeus Self-Service APIs
- **Payments**: Stripe
- **Email**: SendGrid
- **SMS**: Twilio

## 📊 Key Metrics

| Metric | Target | Current |
|--------|--------|---------|
| Search Response Time | < 2s | - |
| Booking Success Rate | > 99% | - |
| System Availability | 99.99% | - |
| Test Coverage | > 80% | - |
| Cache Hit Rate | > 90% | - |

## 🔄 Development Workflow

### Branch Strategy

```
main
  ├── develop
  │     ├── feature/flight-search
  │     ├── feature/booking-flow
  │     └── feature/payment-integration
  └── release/v1.0.0
```

### Commit Convention

```bash
feat(booking): add saga pattern for distributed transactions
fix(payment): resolve race condition in authorization flow
docs: update API documentation
test(user): add integration tests for authentication
```

## 🧪 Testing

```bash
# Run unit tests
mvn test

# Run integration tests
mvn verify -Pintegration

# Run specific service tests
cd services/booking-service && mvn test

# Run frontend tests
cd frontend/customer-portal && npm test

# Load testing
mvn gatling:test
```

## 📦 Building & Deployment

```bash
# Build all services
mvn clean package

# Build Docker images
docker-compose build

# Deploy to Kubernetes
kubectl apply -f k8s/

# Deploy to staging
./deploy.sh staging

# Deploy to production
./deploy.sh production
```

## 📚 Documentation

- [Product Requirements (PRD)](docs/PRD.md)
- [Architecture Overview](docs/ARCHITECTURE.md)
- [Implementation Plan](docs/IMPLEMENTATION_PLAN.md)
- [Execution Guide](docs/EXECUTION_PLAN.md)
- [Implementation Checklist](docs/IMPLEMENTATION_CHECKLIST.md)
- [API Documentation](http://localhost:8080/swagger-ui)
- [Developer Guide](docs/DEVELOPER_GUIDE.md)
- [Deployment Guide](docs/DEPLOYMENT.md)

## 🔐 Security

- OAuth 2.0 authentication
- JWT token-based authorization
- PCI-DSS compliant payment handling
- End-to-end encryption for sensitive data
- Regular security audits and dependency scanning
- GDPR compliant data handling

## 🤝 Contributing

Please read our [Contributing Guidelines](CONTRIBUTING.md) before submitting PRs.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📊 Project Status

| Phase | Status | Completion | Target Date |
|-------|--------|------------|-------------|
| Phase 0: Setup | 🔄 In Progress | 0% | Week 1 |
| Phase 1: Infrastructure | ⏳ Pending | 0% | Weeks 2-4 |
| Phase 2: Core Services | ⏳ Pending | 0% | Weeks 5-8 |
| Phase 3: Integration | ⏳ Pending | 0% | Weeks 9-11 |
| Phase 4: Deployment | ⏳ Pending | 0% | Weeks 12-13 |

## 🚨 Known Issues

- None at this time (greenfield project)

## 📞 Support

- **Technical Issues**: Create a GitHub issue
- **Security Issues**: security@company.com
- **Business Inquiries**: business@company.com

## 📝 License

This project is proprietary and confidential.

## 👥 Team

- **Solution Architect**: Defines system architecture
- **Backend Team**: Implements microservices
- **Frontend Team**: Builds user interfaces
- **DevOps Team**: Manages infrastructure
- **QA Team**: Ensures quality
- **Product Team**: Defines requirements

---

**Version**: 1.0.0-SNAPSHOT
**Last Updated**: 2025-11-22
**Status**: 🚧 Under Development

---

<p align="center">
  Built with ❤️ for the travel industry
</p>