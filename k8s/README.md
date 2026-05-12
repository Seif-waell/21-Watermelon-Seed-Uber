# M3 Kubernetes Deployment (MiniKube)

## Prerequisites
- Docker
- MiniKube
- kubectl

## Build images locally + load into MiniKube

MiniKube doesn't reach Docker Hub by default; build images via MiniKube's docker daemon
so pods can find them with `imagePullPolicy: IfNotPresent`.

```powershell
# Point local docker CLI at MiniKube's daemon (Windows PowerShell)
& minikube -p minikube docker-env --shell powershell | Invoke-Expression

# Build all service images (run from repo root)
./mvnw -DskipTests package
docker build -t uber/user-service:latest      ./user-service
docker build -t uber/driver-service:latest    ./driver-service
docker build -t uber/ride-service:latest      ./ride-service
docker build -t uber/location-service:latest  ./location-service
docker build -t uber/payment-service:latest   ./payment-service
docker build -t uber/api-gateway:latest       ./api-gateway
```

## Deploy

```powershell
minikube start --memory=8192 --cpus=4
kubectl apply -k k8s/
kubectl -n uber-m3 wait --for=condition=Ready pod --all --timeout=600s
```

## Smoke test

```powershell
$GATEWAY = minikube service api-gateway -n uber-m3 --url
curl "$GATEWAY/api/users"     # 401 — no JWT
# Register, login, then re-curl with `Authorization: Bearer <jwt>`.
```

## Tear down

```powershell
kubectl delete -k k8s/
minikube stop
```

## Resource budget

| Component         | Memory (req/limit) |
|-------------------|--------------------|
| 5 × Postgres      | 256Mi / 512Mi each |
| MongoDB           | 256Mi / 512Mi      |
| Redis             | 128Mi / 300Mi      |
| Elasticsearch     | 512Mi / 1Gi        |
| Neo4j             | 512Mi / 768Mi      |
| Cassandra         | 768Mi / 1Gi        |
| RabbitMQ          | 256Mi / 512Mi      |
| 5 × backend svc   | 384Mi / 768Mi each |
| api-gateway       | 256Mi / 512Mi      |
| **Sum (limits)**  | **~10 GiB**        |

MiniKube needs ≥8GB RAM. If OOM: drop one heavy NoSQL (cassandra or elasticsearch) — both
are M2-feature-specific and not used by every M3 test path.
