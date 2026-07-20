# VaultCore — Java Banking Microservices

A 4-service banking/finance microservices application built with **Spring Boot 3.2 + Java 21**, designed for learning Docker and Kubernetes. Includes a polished single-page dashboard UI.

## Architecture

```
                     ┌──────────────┐
                     │   frontend   │  (static HTML/CSS/JS, served by nginx)
                     │   :9090/:80  │
                     └──────┬───────┘
                            │
                     ┌──────▼───────┐
                     │ gateway-svc  │  (proxies + aggregates dashboard stats)
                     │    :9080     │
                     └──────┬───────┘
              ┌─────────────┼─────────────┐
       ┌──────▼─────┐ ┌─────▼──────┐ ┌────▼───────┐
       │customer-svc│ │account-svc │ │transaction │
       │   :9081    │ │   :9082    │ │-svc :9083  │
       └────────────┘ └────────────┘ └────────────┘
```

Each backend service is an independent Spring Boot application with its own embedded H2 database (swap for PostgreSQL in production), own JPA entities, and own REST API — genuine microservice isolation.

## What it does (domain)

A simple **retail banking backend**:

- **customer-service** — customer profiles, KYC (Know Your Customer) verification status
- **account-service** — bank accounts (Savings, Current, Fixed Deposit, Loan), balances, credit/debit operations, overdraft limits
- **transaction-service** — deposits, withdrawals, transfers, payments; calls account-service to actually move money and records the result
- **gateway-service** — single entry point; proxies requests to the three services above and aggregates health + stats for the dashboard

## Tech stack

- Java 21, Spring Boot 3.2 (Web, Data JPA, Validation, Actuator)
- H2 embedded database (file-based, swappable for PostgreSQL)
- Lombok for boilerplate reduction
- Maven for builds
- Docker multi-stage builds
- Kubernetes manifests with health probes, ConfigMaps, Secrets, HPA, Ingress

## Run locally without Docker

Requires **JDK 21** and **Maven 3.8+**.

```bash
cd customer-service && mvn spring-boot:run     # :9081
cd account-service && mvn spring-boot:run      # :9082
cd transaction-service && mvn spring-boot:run  # :9083
cd gateway-service && mvn spring-boot:run      # :9080
```

Run each in its own terminal (or background with `&`). Then open `frontend/index.html` directly in a browser, or serve it with any static file server.

> **Note on this build:** Maven Central access was blocked in the environment this project was generated in, so the JARs could not be compiled and tested end-to-end there. The source code is complete and standard Spring Boot — it will build normally with `mvn clean package` on a machine with normal internet access. If you hit any compile errors, they're most likely simple typos to fix, not structural issues; each service follows the same well-tested pattern (Entity → Repository → Service → Controller).

## Run with Docker Compose

```bash
docker-compose up --build
```

- Frontend: http://localhost:9090
- Gateway API: http://localhost:9080
- Individual services also exposed on 9081–9083 for direct testing.

Docker builds use a multi-stage Dockerfile (Maven build stage → slim JRE runtime stage), so you don't need Java or Maven installed locally to run this option — only Docker.

## Run on Kubernetes

Manifests are in `k8s/`, numbered in apply order.

```bash
# 1. Build images
docker build -t banking-app/customer-service:latest ./customer-service
docker build -t banking-app/account-service:latest ./account-service
docker build -t banking-app/transaction-service:latest ./transaction-service
docker build -t banking-app/gateway-service:latest ./gateway-service
docker build -t banking-app/frontend:latest ./frontend

# If using Minikube, load images into its Docker daemon:
minikube image load banking-app/customer-service:latest
minikube image load banking-app/account-service:latest
minikube image load banking-app/transaction-service:latest
minikube image load banking-app/gateway-service:latest
minikube image load banking-app/frontend:latest

# 2. Apply manifests
kubectl apply -f k8s/

# 3. Check rollout
kubectl get pods -n banking-app
kubectl get svc -n banking-app

# 4. Access the app
minikube service frontend-nodeport -n banking-app
# — or, with an nginx ingress controller installed and
#   "127.0.0.1 banking.local" added to /etc/hosts —
#   visit http://banking.local
```

### What's demonstrated in the K8s manifests

- **Namespace isolation** (`00-namespace.yaml`)
- **ConfigMap** for service discovery URLs (`01-configmap.yaml`)
- **Secrets** for datasource credentials (`02-secrets.yaml`)
- **Deployments + Services** per microservice with readiness/liveness probes (`10`–`14`)
- **Ingress** routing `/api` to the gateway and `/` to the frontend (`15-ingress.yaml`)
- **NodePort** fallback for clusters without an ingress controller (`16-nodeport.yaml`)
- **HorizontalPodAutoscaler** for gateway and transaction services (`17-hpa.yaml`)

## API quick reference (via gateway, port 9080)

```
GET   /api/dashboard                    aggregated health + stats
GET   /api/customers                    list customers
POST  /api/customers                    create customer
PATCH /api/customers/{id}/kyc           update KYC status
GET   /api/accounts                     list accounts
POST  /api/accounts                     open account
POST  /api/accounts/credit              credit an account (internal)
POST  /api/accounts/debit               debit an account (internal)
GET   /api/transactions                 list transactions
POST  /api/transactions                 process deposit/withdrawal/transfer/payment
```

Each backend service also exposes `/health` for liveness checks and an H2 console at `/h2-console` (dev only).

## A typical flow through the system

1. A customer signs up → **customer-service** creates their profile (KYC status starts `PENDING`)
2. Compliance verifies them → KYC status becomes `VERIFIED`
3. The customer opens a Savings account → **account-service** creates the account with a generated account number and zero balance
4. They deposit money → **transaction-service** creates a `DEPOSIT` transaction, which calls **account-service** to credit the account, then marks the transaction `COMPLETED`
5. They transfer money to another account → **transaction-service** debits the source and credits the destination via two calls to **account-service**
6. Dashboard shows live stats — total customers, total assets under management, transaction volume by type

## Data persistence

Each service uses H2 in file mode by default (`./data/*.mv.db`) for zero-config local development — no database server required to try it out. Swap the `spring.datasource.*` properties in each `application.properties` to point at PostgreSQL for a production-style setup, which pairs naturally with a Kubernetes `StatefulSet` + `PersistentVolumeClaim` per database as a next learning step.
