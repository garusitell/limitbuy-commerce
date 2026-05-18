# LimitBuy Commerce

OAuth2 authentication, payment verification, Redis caching, Kafka event processing, inventory concurrency control, admin features, and performance monitoring for a limited-quantity ecommerce backend portfolio.

## Project Direction

This project focuses on backend problems that ecommerce teams care about in production:

- Preventing payment tampering by verifying payment details on the server
- Preventing overselling for limited-stock products
- Preventing duplicate or excessive first-come coupon issuance
- Securing authentication with JWT, refresh token rotation, and Redis blacklist
- Improving read performance with Redis cache
- Processing post-order work asynchronously with Kafka and the outbox pattern
- Measuring performance with k6, Prometheus, and Grafana

## Repository Structure

```text
.
├── backend/              # Spring Boot backend
├── frontend/             # AI-assisted frontend for API verification
├── infra/                # Docker Compose, Nginx, Prometheus, Grafana
├── docs/                 # Architecture, flow docs, reports
├── .github/workflows/    # GitHub Actions workflows
└── README.md
```

## Initial Tech Stack

### Backend

- Java 21
- Spring Boot 3.x
- Spring Security
- Spring Data JPA
- QueryDSL
- MySQL
- Redis
- Kafka
- Flyway
- Spring Actuator
- Micrometer

### Frontend

- React or Next.js
- TypeScript
- Tailwind CSS
- Axios
- TanStack Query

### Infra and Observability

- Docker Compose
- Nginx Reverse Proxy
- Prometheus
- Grafana
- k6

## Development Milestones

1. Project setup, ERD, API list, Spring Boot skeleton, MySQL, Flyway
2. Member/authentication, JWT, refresh token, role separation
3. OAuth2 login, Redis token blacklist, logout, token rotation
4. Product/category/admin product management
5. Cart, order creation, order lookup, admin order lookup
6. Payment integration and server-side payment verification
7. Redis cache, coupon issuance, login rate limit
8. Inventory and coupon concurrency tests
9. Kafka and outbox pattern
10. k6 performance tests
11. Nginx, Prometheus, Grafana, deployment
12. Refactoring, documentation, troubleshooting, interview prep

## GitHub Workflow

- `main`: stable branch that should remain deployable
- `develop`: integration branch for completed features
- `feature/*`: feature branches such as `feature/auth`, `feature/product`, `feature/order-payment`

Pull requests should pass CI before merge. Codex can review PRs for architecture, bugs, tests, and production-readiness.

## Documentation

- [Project plan](docs/project-plan.md)
- [GitHub workflow](docs/github-workflow.md)

## Security Notes

Do not commit secrets. Runtime secrets must be stored in GitHub Secrets or server-side `.env` files.

