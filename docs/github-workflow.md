# GitHub Workflow

## Repository Strategy

This project uses a monorepo so the backend, frontend, infrastructure, and documentation can be reviewed and deployed as one portfolio service.

```text
backend/   Spring Boot backend
frontend/  AI-assisted frontend for functional verification
infra/     Docker Compose, Nginx, Prometheus, Grafana
docs/      Architecture and troubleshooting documents
```

## Branches

- `main`: stable and deployable
- `develop`: integration branch
- `feature/*`: feature work

Recommended feature branch examples:

- `feature/project-setup`
- `feature/auth`
- `feature/oauth2`
- `feature/product-admin`
- `feature/order-payment`
- `feature/redis-coupon`
- `feature/kafka-outbox`
- `feature/observability`

## Pull Request Flow

1. Create a feature branch from `develop`.
2. Implement the feature with focused commits.
3. Open a pull request.
4. Run GitHub Actions.
5. Ask Codex for review with a clear focus, for example:
   - "이 PR 리뷰해줘. 설계/버그/테스트 위주로 봐줘."
   - "이 브랜치 main에 머지해도 괜찮은지 봐줘."
   - "GitHub Actions 실패 원인 봐줘."
6. Merge only after CI passes and review feedback is handled.

## GitHub Actions Roadmap

1. `backend-ci.yml`: build and test Spring Boot backend
2. `frontend-ci.yml`: build and lint frontend
3. `docker-build.yml`: verify Docker images
4. `deploy.yml`: deploy to the mini-computer server after tests pass

## Secret Management

Never commit secrets. Use GitHub Secrets for CI/CD and server `.env` files for runtime configuration.

Expected future secrets:

- `SERVER_HOST`
- `SERVER_USER`
- `SERVER_SSH_KEY`
- `JWT_SECRET`
- `OAUTH_CLIENT_SECRET`
- `TOSS_SECRET_KEY`
- `SPRING_DATASOURCE_PASSWORD`

