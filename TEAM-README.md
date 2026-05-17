# M3 Deliverable — Team Handoff

## TL;DR

M3 is done. All 13 rubric gaps closed, all 3 bonuses in (transactional outbox, batch totals, Redis SETNX lock). Saga happy path and compensation path both verified end-to-end on docker compose AND on a live k3s cluster. You can rebuild from this zip and run it, or hit the live VPS deploy directly (creds + URL below) to see it working.

Location subteam files are NOT in this zip — they're already pushed as a separate branch `feat/M3/location/saga-outbox-fixes/55-22784`. Merge that one alongside this bundle.

## What's fixed

**Critical (5)**
- Location.java: dropped `@ManyToOne Driver` cross-service FK, swapped to `Long driverId`. DB isolation is now real.
- Added `/api/locations/driver/{id}/recent` endpoint (saga pre-check #3).
- user-service createUser now publishes `user.registered` event.
- user-service ride.saga-listener queue: added the missing `@RabbitListener` consumer.
- driver-service rateDriver: atomic `@Modifying @Query` UPDATE (was racy read-modify-write).

**Auth + security (5)**
- /reports/top-riders: ADMIN gate.
- driver-service /{id}/availability + /earnings + /rate + /dashboard: ownership-or-admin check.
- payment-service /user/{userId}/total: same check.
- api-gateway: strips inbound `X-User-Id`, `X-User-Role`, `X-Internal-Caller` BEFORE JWT validation (was a spoofing hole on /api/auth/*).
- FeignCorrelationConfig: propagates `X-User-Id` + `X-User-Role` from MDC (downstream saga calls were losing identity).

**Observability + bonuses (5)**
- micrometer-registry-prometheus dep added everywhere; /actuator/prometheus serves metrics.
- Bonus B: `POST /api/payments/users/totals` batch endpoint with single GROUP BY SQL (was N+1).
- Bonus C: Redis SETNX distributed lock on driver-service OFFLINE transition + ride-service driver assignment. Returns 409 on contention.
- 4 Grafana dashboards (driver, ride, location, payment) + JSON logback on all 6 services with MDC propagation.

**Bonus A — transactional outbox** (all 5 services)
- Each service has its own `outbox` table.
- Publishers write to outbox in the same `@Transactional` as the domain mutation (atomic).
- `OutboxPoller` runs every 1s, picks unpublished rows, ships them to RabbitMQ, stamps `published_at`.
- Consumers are idempotent (state-check first), so duplicate publish on poller restart is safe.

## What you'll find in this zip

- `user-service/` `driver-service/` `ride-service/` `payment-service/` `api-gateway/` `contracts/` — all source
- `k8s/` — manifests for namespaces, secrets, configmaps, pvcs, statefulsets, services, deployments + grafana dashboards
- `docker-compose.yaml` — local stack
- `pom.xml` + `mvnw` — build wrapper (uses Java 25)
- `Dockerfile`s in each service — multi-stage NOT used, they expect pre-built `target/*.jar`. Run `./mvnw package -DskipTests` first.

Location subteam files (15 files under `location-service/` + `k8s/monitoring/grafana/dashboards/location-dashboard.json`) are NOT in this zip on purpose — they're on the separate branch.

## Run locally (docker compose)

```bash
./mvnw -B -DskipTests package
docker compose up -d --build
# wait ~60s for all services to log "Started ...Application"
docker compose logs -f payment-service ride-service
```

Run the saga manually:
```bash
# register rider
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"A","email":"a@x.com","password":"p","phone":"1"}'
# returns JWT — decode middle segment for uid
# then: register driver-user, create driver, mark AVAILABLE, POST location,
# request ride, assign, IN_PROGRESS, complete, pay
```

End state for happy path: `ride.status = PAID`, payment outbox shows `payment.initiated` + `payment.completed` rows with `published_at` stamped.

End state for compensation (pay with method `BITCOIN`): `ride.status = REFUNDED`, payment outbox adds `payment.failed` + `payment.refunded` rows.

## Deploy is LIVE on VPS

Already running on a k3s cluster — same kube API as Minikube, so this is also proof the manifests work.

- Gateway: `http://213.136.67.218:30080`
- Admin user (pre-seeded for auth checks): `admin@uber.local / adminpass`

> **Heads-up:** opening the bare URL `http://213.136.67.218:30080/` in a browser returns 404. That's normal. Spring Cloud Gateway only has routes under `/api/*` and `/actuator/*` — there's no root handler. Test with curl or PowerShell, not the browser address bar.

Quick health check (any shell):
```bash
curl http://213.136.67.218:30080/actuator/health
# {"status":"UP",...}
```

Login (PowerShell):
```powershell
Invoke-RestMethod -Method Post -Uri http://213.136.67.218:30080/api/auth/login `
  -ContentType 'application/json' `
  -Body '{"email":"admin@uber.local","password":"adminpass"}'
```

Login (bash):
```bash
curl -X POST http://213.136.67.218:30080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@uber.local","password":"adminpass"}'
```

Returns JWT. The full saga flow was just smoked there — both paths green:
- Happy: `avail 200 / loc 201 / asn 200 / inp 200 / comp 200 / pay 201 / status=PAID`
- Compensation: pay with BITCOIN → `status=REFUNDED`, outbox: initiated → failed → refunded

## How the grader will run it (Minikube)

```bash
minikube start --memory=8192 --cpus=4
eval $(minikube docker-env)

./mvnw -B -DskipTests package
for svc in user-service driver-service ride-service location-service payment-service api-gateway; do
  docker build -t ${svc}:latest ./${svc}
done

kubectl apply -f k8s/namespaces/
kubectl apply -f k8s/secrets/
kubectl apply -f k8s/configmaps/
kubectl apply -f k8s/pvcs/
kubectl apply -f k8s/statefulsets/
kubectl apply -f k8s/services/
sleep 60
kubectl apply -f k8s/deployments/
kubectl apply -f k8s/api-gateway/
```

Gateway is exposed as NodePort 30080. Access via `http://$(minikube ip):30080`.

## Known follow-ups when you boot it fresh

1. **Storage class on bare k3s/Minikube**: the `pvcs/` manifests hardcode `storageClassName: standard` in some files. Minikube default is `standard` so you're fine. k3s default is `local-path` — if you redeploy on k3s, sed the PVCs first: `sed -i 's/storageClassName: standard/storageClassName: local-path/g' k8s/pvcs/*.yaml k8s/statefulsets/*.yaml`.
2. **ConfigMap namespace**: `location-service-configmap.yaml` is missing a `namespace:` field — apply with `kubectl apply -f ... -n uber` explicitly or it lands in `default`.
3. **Probe timing**: `location-service` needs ~3 min to init when Cassandra is cold. If the liveness probe kills it during boot, bump `initialDelaySeconds` to 240. We patched this on the VPS.
4. **RabbitMQ probe**: the 1s timeout on `rabbitmq-diagnostics -q ping` is too tight on slow nodes. We bumped `timeoutSeconds` to 15.
5. **Image pull policy**: deployments use `imagePullPolicy: Never`. That means images must be in the local container runtime (Minikube's docker via `eval $(minikube docker-env)`, or k3s containerd via `docker save ... | k3s ctr images import -`). They won't be pulled from a registry.
6. **JWT secret**: same value in `api-gateway` configmap and all 5 services. We use raw UTF-8 bytes (not base64-decoded) for HS256. If grader rotates the secret, rotate in all 6 places.
7. **Admin user**: smoke needs an ADMIN-role user to hit the saga-protected user-service `/api/users/{id}` endpoint (used by `SagaTriggerService` pre-check). Register one normally, then `UPDATE users SET role='ADMIN' WHERE email='...'` in user-postgres. We seeded `admin@uber.local / adminpass` on the VPS — you'll need to do the same locally.

## Branch layout

- `main` — origin, baseline
- `feat/M3/55-22784` — main M3 bundle (cross-cutting fixes go in PR from this branch)
- `feat/M3/location/saga-outbox-fixes/55-22784` — **location subteam, already pushed**, depends on `contracts/CorrelationIdFilter` from main bundle. Land both together.

## Quick verification checklist

- [ ] `./mvnw -B -DskipTests package` returns BUILD SUCCESS for all 7 modules
- [ ] `docker compose up -d --build` brings 17 containers to healthy
- [ ] `curl http://localhost:8080/actuator/prometheus | head` returns metrics (not 404)
- [ ] Saga happy path returns ride status `PAID`
- [ ] Compensation path returns ride status `REFUNDED`
- [ ] `SELECT * FROM outbox WHERE published_at IS NOT NULL LIMIT 5` returns rows in each per-service postgres
