# Orders API: Spring Boot, JWT/RBAC and Kafka

![CI](https://github.com/SruthiChebrolu/spring-kafka-orders-api/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F)
![Kafka](https://img.shields.io/badge/Kafka-3.8-231F20)

A secure, event-driven REST API built with Java 21 and Spring Boot. Clients authenticate with JWT bearer tokens, access is controlled by role (RBAC) and by resource ownership, and every new order is published to Kafka and confirmed asynchronously by a consumer.

## Architecture

```
 client ──POST /auth/token──▶ AuthController ──▶ signed JWT (sub, roles, exp)
 client ──Bearer JWT──▶ Spring Security (OAuth 2.0 resource server)
                              │  validates signature + expiry, maps roles → authorities
                              ▼
                        OrderController ──▶ OrderService ──▶ OrderRepository
                                                  │
                                                  └─▶ Kafka topic "orders.created" (key = orderId)
                                                            │
                               OrderEventListener ◀─────────┘  confirms order: PENDING → CONFIRMED
```

## Security model

| Endpoint | USER | ADMIN | No token |
|---|---|---|---|
| `POST /auth/token` | ✓ | ✓ | ✓ |
| `POST /api/orders` | ✓ (as themselves) | ✓ | 401 |
| `GET /api/orders/{id}` | own orders only, otherwise 403 | ✓ | 401 |
| `GET /api/orders` | 403 | ✓ | 401 |
| `DELETE /api/orders/{id}` | 403 | ✓ | 401 |

- **Tokens:** stateless JWTs signed with HS256 that expire after 30 minutes. The secret comes from `JWT_SECRET` and must be at least 256 bits.
- **Roles:** the `roles` claim maps to Spring authorities, such as `ROLE_ADMIN`.
- **Ownership:** for reads, the token's subject must match the order's customer (resource-level authorization).
- **Production:** point `spring.security.oauth2.resourceserver.jwt.issuer-uri` at an OAuth 2.0 provider (Cognito, Okta, Entra ID) and remove `/auth/token`.

## Kafka design

- **Keys:** events are keyed by `orderId`, so all events for one order go to the same partition, in order.
- **Producer:** `acks=all` with idempotence enabled, so a retry doesn't create duplicates.
- **Consumer:** idempotent. Confirming an order that is already confirmed does nothing, so redelivered messages are safe.

## Run locally

```bash
docker compose up --build          # Kafka (KRaft) + API on :8080

# Get a token
TOKEN=$(curl -s -X POST localhost:8080/auth/token \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"alice-pass"}' | jq -r .accessToken)

# Create an order: PENDING, then CONFIRMED once the Kafka consumer runs
curl -s -X POST localhost:8080/api/orders -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"product":"keyboard","quantity":2,"unitPrice":49.99}'
```

Demo users: `alice` / `alice-pass` and `bob` / `bob-pass` (USER), `admin` / `admin-pass` (ADMIN).

## Tests

```bash
mvn verify
```

- **`OrderServiceTest`:** unit tests for create, confirm (idempotent) and not-found handling.
- **`OrderControllerSecurityTest`:** 401 without a token, the RBAC matrix above, ownership checks and input validation.
- **`OrderKafkaIntegrationTest`:** a full round trip through an embedded Kafka broker: create, publish, consume and confirm.

CI also builds the Docker image and scans it with Trivy.

## Observability

Actuator exposes `/actuator/health`, `/actuator/metrics` and `/actuator/prometheus`.

## Next steps

- PostgreSQL with Spring Data JPA
- Transactional outbox for exactly-once publishing
- OpenTelemetry tracing across the Kafka hop

## License

MIT

## Author

Venkata Sai Sruthi Chebrolu · [Portfolio](https://sruthichebrolu.github.io) · [LinkedIn](https://www.linkedin.com/in/venkata10)
