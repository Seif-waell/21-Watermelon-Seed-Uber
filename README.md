# 21-Watermelon-Seed-Uber — Milestone 3

True microservices: per-service Postgres + OpenFeign + RabbitMQ + Spring Cloud Gateway + MiniKube.

## Architecture

```
                                ┌────────────┐
              ──────────────────│ api-gateway│  port 8080 (NodePort 30080 in k8s)
                                └─────┬──────┘  JWT validates here ONCE; injects X-User-Id / X-User-Role / X-Correlation-ID
        ┌──────────────────────────────┼──────────────────────────────┐
        │           │                  │                  │           │
   ┌────▼───┐  ┌────▼────┐       ┌─────▼────┐      ┌─────▼─────┐  ┌──▼────────┐
   │ user-  │  │ driver- │       │ ride-    │      │ location- │  │ payment-  │
   │ service│  │ service │       │ service  │      │ service   │  │ service   │
   └───┬────┘  └────┬────┘       └─────┬────┘      └─────┬─────┘  └─────┬─────┘
       │           │                   │                 │              │
       │  Feign    │  Feign            │  Feign          │  Feign       │  Feign
       └─────┬─────┴─────┬─────────────┴─────────┬───────┴──────┬───────┘
             │           │                       │              │
       ┌─────▼─────┐ ┌───▼────────┐   ┌──────────▼──┐  ┌────────▼─────┐
       │ user-pg   │ │ driver-pg  │   │  ride-pg    │  │ location-pg  │  ... payment-pg
       │uberdb-users uberdb-drivers   uberdb-rides     uberdb-locations    uberdb-payments
       └───────────┘ └────────────┘   └─────────────┘  └──────────────┘

  Async events via RabbitMQ topic exchanges (publish-after-commit):
   user.events     →  ride
   driver.events   →  (observability)
   ride.events     →  user, driver, location, payment
   payment.events  →  ride                                  (saga compensation: payment.failed → ride.cancelled)
   location.events →  (audit)

  Shared NoSQL: MongoDB · Redis · Elasticsearch · Neo4j · Cassandra · RabbitMQ
```

## Modules (Maven reactor)

| Module          | Description                                                    |
|-----------------|----------------------------------------------------------------|
| `uber-contracts`| Shared event records, DTOs, Feign client interfaces, `RedisLockService`, `CorrelationIdFilter`, `FeignCorrelationConfig` |
| `user-service`  | Port 8081 — `uberdb-users` Postgres                            |
| `driver-service`| Port 8082 — `uberdb-drivers` Postgres + Elasticsearch          |
| `ride-service`  | Port 8083 — `uberdb-rides` Postgres + Neo4j                    |
| `location-service`| Port 8084 — `uberdb-locations` Postgres + Cassandra          |
| `payment-service`| Port 8085 — `uberdb-payments` Postgres                        |
| `api-gateway`   | Port 8080 — Spring Cloud Gateway + JWT global filter           |

## What M3 adds (per spec)

1. **DB isolation** — 5 separate Postgres instances; no cross-service JDBC.
2. **OpenFeign** — 12 cross-service SQL spots replaced (S1-F3/F4/F6/F9, S2-F3/F4/F7/F8/F12, S3-F2/F11/F12, S5 ride lookups + S5-F10 JSONB rewrite).
3. **RabbitMQ** — 5 topic exchanges, per-consumer queues with DLQ, publish-after-commit, idempotent state-checked handlers.
4. **Spring Cloud Gateway** — single entry point, single JWT validation, header injection, spoof stripping.
5. **Kubernetes** — see `k8s/README.md` for MiniKube deploy.
6. **Observability** — Loki4J appender per service, `X-Correlation-ID` MDC propagation across HTTP + Feign + RabbitMQ.
7. **Saga statuses** — `PAYMENT_PENDING`, `PAID`, `PAYMENT_FAILED`, `REFUNDED` added to `RideStatus`.

## Bonuses (§15)

| ID | Bonus                                          | Implementation                                                                          |
|----|-----------------------------------------------|-----------------------------------------------------------------------------------------|
| B  | Batch endpoints (removes §2.12 LIMIT 100 cap) | `POST /api/payments/users/totals` accepts `List<Long>` userIds, returns `Map<Long, BigDecimal>`. Used by S1-F6 top-riders. |
| C  | Redis SETNX distributed locks                  | `RedisLockService` in `uber-contracts`. Wraps S2-F4 OFFLINE transition + S3-F2 driver assignment with `driver::lock::{driverId}` TTL=10s. Returns 409 Conflict on contention. |
| A  | Transactional outbox (NOT IMPLEMENTED)         | Baseline uses publish-after-commit (§2.11). Adding outbox is mechanical: per-service `outbox` JPA entity + `@Scheduled` poller. Skipped due to time constraint; spec accepts publish-after-commit as baseline. |

## Local dev (docker compose)

```bash
docker compose up -d           # brings up 5 PG + Mongo + Redis + ES + Neo4j + Cassandra + RabbitMQ + 5 services + gateway
docker compose logs -f api-gateway
```

Gateway externally exposed on `http://localhost:8080`. Backend services not directly reachable.

## Kubernetes deploy (MiniKube)

See [k8s/README.md](k8s/README.md).

## Branch + tags

- `m2-final` tag — final M2 baseline (score 416/425)
- `feat/M3/55-22784` — M3 trunk branch (all phases)

## Per-feature auth (spec §2.10)

Every `{userId}` / `{driverId}` path-param endpoint enforces ownership-or-admin via gateway-injected `X-User-Id` + `X-User-Role` headers. Aggregate reports (top-riders, top-rated-drivers, revenue) require role=ADMIN.
