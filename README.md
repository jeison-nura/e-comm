# Almacén — e-commerce

Modular monolith (Spring Boot 4.1, Java 21, PostgreSQL 16) with Clean Architecture and DDD, and a
React 19 + TypeScript SPA.

Screenshots of the complete flow are in [`docs/screenshots`](docs/screenshots) and the answers to the
theory questions in [`docs/theory-questions.md`](docs/theory-questions.md).

## Run with Docker

```bash
cp .env.example .env   # set JWT_SECRET and the ADMIN credentials
docker compose up --build
```

- Application: http://localhost:8081
- Swagger UI: http://localhost:8080/swagger-ui.html

## Run in development

Requirements: Java 21, Node 24 and Docker.

```bash
# Database (unless you already have PostgreSQL on 5432 with user/password/database "ecomm")
docker run -d --name ecomm-postgres -p 5432:5432 \
  -e POSTGRES_USER=ecomm -e POSTGRES_PASSWORD=ecomm -e POSTGRES_DB=ecomm postgres:16-alpine

# Backend (http://localhost:8080)
cd backend
export JWT_SECRET="change-this-to-a-32-character-secret"
export ADMIN_EMAIL="admin@example.com" ADMIN_PASSWORD="a-secure-password"
./mvnw -DskipTests install
java -jar ecommerce-app/target/ecommerce-app-0.1.0-SNAPSHOT.jar

# Frontend (http://localhost:5173, proxies /api to the backend)
cd frontend && npm install && npm run dev
```

In PowerShell use `$env:JWT_SECRET = "..."` and `.\mvnw.cmd`.

| Variable | Required | Default |
|---|---|---|
| `JWT_SECRET` (at least 32 bytes) | Yes | — |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | No; without them no ADMIN is created | — |
| `POSTGRES_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | No | `localhost:5432/ecomm`, `ecomm`, `ecomm` |
| `ACCESS_TOKEN_TTL`, `REFRESH_TOKEN_TTL` | No | `15m`, `7d` |
| `COOKIE_SECURE`, `COOKIE_SAME_SITE` | No | `true`, `Strict` |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173` |
| `SERVER_PORT`, `FORWARD_HEADERS_STRATEGY` | No | `8080`, `native` |
| `SEED_DEMO_DATA` (demo products if the catalog is empty) | No | `false` |
| `ADMIN_NAME`, `JWT_ISSUER` | No | `Administrator`, `ecomm` |
| `AUTH_RATE_LIMIT`, `AUTH_RATE_WINDOW` (login and registration, per IP) | No | `10`, `1m` |
| `ORDER_MAX_LINES`, `ORDER_MAX_QUANTITY`, `ORDER_TX_ATTEMPTS` | No | `50`, `1000`, `3` |
| `MAX_RESTOCK_QUANTITY`, `STOCK_MOVEMENT_LIMIT`, `MAX_AVAILABILITY_IDS` | No | `1000000`, `50`, `100` |
| `IDEMPOTENCY_RETENTION`, `PURGE_CRON` | No | `30d`, `0 0 3 * * *` |

Frontend variables are in `frontend/.env.example`.

## Tests

```bash
cd backend && ./mvnw verify          # requires Docker (Testcontainers)
cd frontend && npm run typecheck && npm test
```

The coverage report is written to `backend/ecommerce-app/target/site/jacoco-aggregate/index.html`.

The build fails below 85 % coverage:

| | Command | What is required | Report |
|---|---|---|---|
| Backend | `./mvnw clean verify` | lines, branches and methods, per module and in total (unit and integration tests) | the path above |
| Frontend | `npm test` | lines, branches, functions and statements, in every file | `frontend/coverage/index.html` |

### End to end

Walks through the complete flow in a browser (Edge, or `E2E_BROWSER=chrome`) and regenerates the
screenshots. It creates data, so use a separate stack with an empty database:

```bash
export JWT_SECRET=solo-para-e2e-0123456789-0123456789 ADMIN_EMAIL=admin@example.com \
  ADMIN_PASSWORD=admin-password-1 SEED_DEMO_DATA=false \
  BACKEND_PORT=18080 FRONTEND_PORT=18081 CORS_ALLOWED_ORIGINS=http://localhost:18081
docker compose -p ecomm-e2e up -d --build
(cd e2e && npm install && npm test)
docker compose -p ecomm-e2e down -v   # removes only the test stack
```

## API

| Method and path | Access |
|---|---|
| `POST /api/auth/register`, `/login`, `/refresh`, `/logout` | Public |
| `GET /api/products`, `/api/products/{id}` | Public |
| `POST /api/products`, `PUT` and `DELETE /api/products/{id}` | ADMIN |
| `GET /api/admin/products`, `/{id}` (includes inactive) | ADMIN |
| `GET /api/inventory/availability?productIds=a,b` (includes the quantity, ADR 0003) | Public |
| `GET /api/admin/inventory`, `/{productId}`, `/{productId}/movements` | ADMIN |
| `POST /api/admin/inventory/{productId}/restock` | ADMIN |
| `POST /api/orders` (`Idempotency-Key` header) | CUSTOMER |
| `GET /api/orders/me`, `/api/orders/{id}` | Owning CUSTOMER |

The details of each contract are in Swagger. Errors use `ProblemDetail`.

## Architecture

```mermaid
flowchart LR
  app[ecommerce-app] --> identity & catalog & inventory & orders
  inventory --> catalog
  orders --> catalog
  orders --> inventory
```

Each module has `domain`, `application`, `infrastructure` and `presentation`, its own schema and its
own Flyway history. A module defines what it needs from another as its own output port, and only an
`infrastructure` adapter calls the other module's `application.port.in`
([ADR 0004](docs/adr/0004-adaptadores-entre-modulos.md)). ArchUnit verifies it.

```
orders.OrderService → ProductCatalogPort ← CatalogProductsAdapter → catalog.ProductQueryUseCase
```

```mermaid
erDiagram
  USER ||--o{ ORDER : places
  ORDER ||--|{ ORDER_ITEM : contains
  PRODUCT ||--o{ ORDER_ITEM : "reference and snapshot"
  PRODUCT ||--o| INVENTORY_ITEM : "has stock"
  PRODUCT ||--o{ STOCK_MOVEMENT : records
```

The diagram shows the business relationships. In persistence they are implemented like this:

| Relationship | Implementation |
|---|---|
| A user has many orders | `orders.orders.user_id` stores the id; no `@ManyToOne` or foreign key |
| An order has many products | `@OneToMany` from the order to its items; each item stores `product_id`, name and price |

`identity`, `catalog` and `orders` are separate contexts with their own schemas, so only identifiers
travel between them. In exchange, the database does not guarantee those references: the use cases do
(the user comes from the JWT and products are validated against `catalog` at purchase time). Within a
single module there are foreign keys.

Persistence uses the Repository pattern: each use case depends on a port (`OrderRepositoryPort`), an
adapter implements it, and Spring Data JPA sits underneath.

### Order creation

```mermaid
sequenceDiagram
  participant C as Client
  participant O as orders
  participant K as catalog
  participant I as inventory
  participant DB as PostgreSQL
  C->>O: POST /api/orders + Idempotency-Key
  O->>DB: BEGIN and key reservation (UNIQUE)
  O->>K: active products and prices
  O->>I: deduct (ordered by productId)
  I->>DB: conditional UPDATE + movement
  O->>DB: order and items, COMMIT
  O-->>C: 201
```

## Decisions and trade-offs

- **Stock:** `UPDATE ... WHERE available_quantity >= :quantity`; there is no prior read that could
  oversell. Rows are locked in `productId` order to avoid deadlocks.
- **Idempotency:** the key is inserted at the start of the transaction with `ON CONFLICT DO NOTHING`.
  A concurrent request with the same key waits and returns the original order. If the purchase fails,
  the key is not recorded.
- **Sessions:** access JWT in memory; opaque, rotating refresh token in an `HttpOnly` cookie, stored
  as a hash. Reusing a rotated token revokes the whole family.
- **CSRF:** the cookie is `SameSite=Strict` and scoped to `/api/auth`; CORS rejects other origins.
  That is why the frontend and the API are served from the same origin (proxy).
- **Inheritance:** each context with versioned entities has its own `@MappedSuperclass`. A small
  duplication was preferred over sharing persistence classes between contexts.
- **Availability:** it is an `inventory` endpoint, so `catalog` does not depend on it.
- **Product removal:** `DELETE` deactivates instead of deleting. Past orders and stock movements keep
  pointing to a product that exists, and an inactive one cannot be bought.
- **No Saga or payments:** see [`docs/adr`](docs/adr).

## Challenges

- **Buying without overselling or duplicating.** Solved with a single transaction, conditional
  deduction, rows in a fixed order and the idempotency key reserved at the start. Concurrency tests
  run against a real PostgreSQL, because a mock does not reproduce locking.
- **Separate modules with a shared transaction.** `orders` coordinates `catalog` and `inventory`
  through its own ports and adapters; splitting them into services would also require a Saga
  (ADR 0004).
- **Renewing the session without closing it by mistake.** The refresh token rotates, so two renewals
  in parallel would look like theft. The frontend does a single one and shares it across requests and
  tabs.
- **Rate limiting behind a proxy.** The backend sees the nginx IP; nginx overwrites
  `X-Forwarded-For` so the client cannot forge it. For that reason the backend must only be reachable
  through the proxy.
- **Coverage in a multi-module project.** Integration tests live in `ecommerce-app` but exercise
  every module; the threshold is checked against the combined data.

## Known limitations

**Purchases and stock**

- If a purchase is left in an uncertain state and the cart is changed before retrying, a new key is
  generated and the purchase could happen twice.
- After the retention period (`IDEMPOTENCY_RETENTION`, 30 days), repeating a key counts as a new
  purchase.
- The available quantity and price on screen are those at query time; the purchase is validated again
  on the server.
- The available quantity is public (ADR 0003), including that of an inactive product if its id is
  known.
- There are no payments or order cancellation.

**Security and deployment**

- The rate limit counts in memory: with several backend instances it would have to be shared.
- It only limits login and registration; session renewal has no limit.
- The backend trusts `X-Forwarded-For` from private networks: it must only be accessed through the
  proxy.

**Interface**

- Products have no photos; each category has an illustration.
- Category buttons come from the first 100 active products.
- Frontend limits (`VITE_MAX_*`) are fixed at build time: changing them requires rebuilding and
  keeping them equal to the backend's. The maximum number of lines per order is only validated by the
  backend.
- The movement history shows the latest 50 (`STOCK_MOVEMENT_LIMIT`).

**Project**

- Demo data loading is not atomic: if it is interrupted, the database has to be emptied.
- There is no continuous integration and no linter or formatter configured.
