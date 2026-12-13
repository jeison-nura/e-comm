# Almacén — e-commerce

Monolito modular (Spring Boot 4.1, Java 21, PostgreSQL 16) con Clean Architecture y DDD, y una SPA
en React 19 + TypeScript.

Las capturas del flujo completo están en [`docs/screenshots`](docs/screenshots).

## Ejecutar con Docker

```bash
cp .env.example .env   # define JWT_SECRET y las credenciales del ADMIN
docker compose up --build
```

- Aplicación: http://localhost:8081
- Swagger UI: http://localhost:8080/swagger-ui.html

## Ejecutar en desarrollo

Requisitos: Java 21, Node 24 y Docker.

```bash
# Base de datos (si no tienes ya un PostgreSQL en 5432 con usuario/clave/base "ecomm")
docker run -d --name ecomm-postgres -p 5432:5432 \
  -e POSTGRES_USER=ecomm -e POSTGRES_PASSWORD=ecomm -e POSTGRES_DB=ecomm postgres:16-alpine

# Backend (http://localhost:8080)
cd backend
export JWT_SECRET="cambia-esto-por-un-secreto-de-32-caracteres"
export ADMIN_EMAIL="admin@example.com" ADMIN_PASSWORD="una-clave-segura"
./mvnw -DskipTests install
java -jar ecommerce-app/target/ecommerce-app-0.1.0-SNAPSHOT.jar

# Frontend (http://localhost:5173, con proxy de /api al backend)
cd frontend && npm install && npm run dev
```

En PowerShell usa `$env:JWT_SECRET = "..."` y `.\mvnw.cmd`.

| Variable | Obligatoria | Valor por defecto |
|---|---|---|
| `JWT_SECRET` (mínimo 32 bytes) | Sí | — |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | No; sin ellas no se crea ADMIN | — |
| `POSTGRES_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | No | `localhost:5432/ecomm`, `ecomm`, `ecomm` |
| `ACCESS_TOKEN_TTL`, `REFRESH_TOKEN_TTL` | No | `15m`, `7d` |
| `COOKIE_SECURE`, `COOKIE_SAME_SITE` | No | `true`, `Strict` |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173` |
| `SERVER_PORT`, `FORWARD_HEADERS_STRATEGY` | No | `8080`, `native` |
| `SEED_DEMO_DATA` (productos de demostración si el catálogo está vacío) | No | `false` |
| `ADMIN_NAME`, `JWT_ISSUER` | No | `Administrator`, `ecomm` |
| `AUTH_RATE_LIMIT`, `AUTH_RATE_WINDOW` (login y registro, por IP) | No | `10`, `1m` |
| `ORDER_MAX_LINES`, `ORDER_MAX_QUANTITY`, `ORDER_TX_ATTEMPTS` | No | `50`, `1000`, `3` |
| `MAX_RESTOCK_QUANTITY`, `STOCK_MOVEMENT_LIMIT`, `MAX_AVAILABILITY_IDS` | No | `1000000`, `50`, `100` |
| `IDEMPOTENCY_RETENTION`, `PURGE_CRON` | No | `30d`, `0 0 3 * * *` |

Las variables del frontend están en `frontend/.env.example`.

## Pruebas

```bash
cd backend && ./mvnw verify          # requiere Docker (Testcontainers)
cd frontend && npm run typecheck && npm test
```

El reporte de cobertura queda en `backend/ecommerce-app/target/site/jacoco-aggregate/index.html`.

El build falla por debajo del 85 % de cobertura:

| | Comando | Qué se exige | Reporte |
|---|---|---|---|
| Backend | `./mvnw clean verify` | líneas, ramas y métodos, por módulo y en total (pruebas unitarias e integración) | la ruta de arriba |
| Frontend | `npm test` | líneas, ramas, funciones y sentencias, en cada archivo | `frontend/coverage/index.html` |

### De punta a punta

Recorre el flujo completo en un navegador (Edge, o `E2E_BROWSER=chrome`) y regenera las capturas.
Crea datos, así que usa un stack aparte con la base vacía:

```bash
export JWT_SECRET=solo-para-e2e-0123456789-0123456789 ADMIN_EMAIL=admin@example.com \
  ADMIN_PASSWORD=admin-password-1 SEED_DEMO_DATA=false \
  BACKEND_PORT=18080 FRONTEND_PORT=18081 CORS_ALLOWED_ORIGINS=http://localhost:18081
docker compose -p ecomm-e2e up -d --build
(cd e2e && npm install && npm test)
docker compose -p ecomm-e2e down -v   # borra solo el stack de prueba
```

## API

| Método y ruta | Acceso |
|---|---|
| `POST /api/auth/register`, `/login`, `/refresh`, `/logout` | Público |
| `GET /api/products`, `/api/products/{id}` | Público |
| `POST /api/products`, `PUT` y `DELETE /api/products/{id}` | ADMIN |
| `GET /api/admin/products`, `/{id}` (incluye inactivos) | ADMIN |
| `GET /api/inventory/availability?productIds=a,b` (incluye la cantidad, ADR 0003) | Público |
| `GET /api/admin/inventory`, `/{productId}`, `/{productId}/movements` | ADMIN |
| `POST /api/admin/inventory/{productId}/restock` | ADMIN |
| `POST /api/orders` (cabecera `Idempotency-Key`) | CUSTOMER |
| `GET /api/orders/me`, `/api/orders/{id}` | CUSTOMER propietario |

El detalle de cada contrato está en Swagger. Los errores usan `ProblemDetail`.

## Arquitectura

```mermaid
flowchart LR
  app[ecommerce-app] --> identity & catalog & inventory & orders
  inventory --> catalog
  orders --> catalog
  orders --> inventory
```

Cada módulo tiene `domain`, `application`, `infrastructure` y `presentation`, su propio esquema y su
propio historial de Flyway. Un módulo define lo que necesita de otro como un puerto de salida propio,
y solo un adaptador de `infrastructure` llama al `application.port.in` del otro
([ADR 0004](docs/adr/0004-adaptadores-entre-modulos.md)). ArchUnit lo verifica.

```
orders.OrderService → ProductCatalogPort ← CatalogProductsAdapter → catalog.ProductQueryUseCase
```

```mermaid
erDiagram
  USER ||--o{ ORDER : realiza
  ORDER ||--|{ ORDER_ITEM : contiene
  PRODUCT ||--o{ ORDER_ITEM : "referencia y snapshot"
  PRODUCT ||--o| INVENTORY_ITEM : "tiene stock"
  PRODUCT ||--o{ STOCK_MOVEMENT : registra
```

El diagrama muestra las relaciones del negocio. En la persistencia se implementan así:

| Relación | Implementación |
|---|---|
| Un usuario tiene muchas órdenes | `orders.orders.user_id` guarda el id; sin `@ManyToOne` ni clave foránea |
| Una orden tiene muchos productos | `@OneToMany` de la orden a sus ítems; cada ítem guarda `product_id`, nombre y precio |

`identity`, `catalog` y `orders` son contextos distintos con esquemas propios, así que entre ellos solo
viajan identificadores. A cambio, la base de datos no garantiza esas referencias: lo hacen los casos
de uso (el usuario sale del JWT y los productos se validan contra `catalog` al comprar). Dentro de un
mismo módulo sí hay claves foráneas.

La persistencia usa el patrón Repository: cada caso de uso depende de un puerto
(`OrderRepositoryPort`), un adaptador lo implementa y por debajo está Spring Data JPA.

### Creación de una orden

```mermaid
sequenceDiagram
  participant C as Cliente
  participant O as orders
  participant K as catalog
  participant I as inventory
  participant DB as PostgreSQL
  C->>O: POST /api/orders + Idempotency-Key
  O->>DB: BEGIN y reserva de la clave (UNIQUE)
  O->>K: productos activos y precios
  O->>I: descontar (orden por productId)
  I->>DB: UPDATE condicional + movimiento
  O->>DB: orden e ítems, COMMIT
  O-->>C: 201
```

## Decisiones y trade-offs

- **Stock:** `UPDATE ... WHERE available_quantity >= :quantity`; no hay lectura previa que pueda
  sobrevender. Las filas se bloquean en orden de `productId` para evitar deadlocks.
- **Idempotencia:** la clave se inserta al inicio de la transacción con `ON CONFLICT DO NOTHING`.
  Una petición concurrente con la misma clave espera y devuelve la orden original. Si la compra
  falla, la clave no queda registrada.
- **Sesiones:** access JWT en memoria; refresh token opaco, rotativo, en cookie `HttpOnly`,
  guardado como hash. Reutilizar un token rotado revoca toda la familia.
- **CSRF:** la cookie es `SameSite=Strict` y limitada a `/api/auth`; CORS rechaza otros orígenes.
  Por eso el frontend y la API se sirven desde el mismo origen (proxy).
- **Herencia:** cada contexto con entidades versionadas tiene su `@MappedSuperclass`. Se prefirió
  una pequeña duplicación a compartir clases de persistencia entre contextos.
- **Disponibilidad:** es un endpoint de `inventory`, así `catalog` no depende de él.
- **Borrado de productos:** el `DELETE` desactiva en lugar de borrar. Las órdenes pasadas y los
  movimientos de stock siguen apuntando a un producto que existe, y un inactivo no se puede comprar.
- **Sin Saga ni pagos:** ver [`docs/adr`](docs/adr).

## Retos encontrados

- **Comprar sin sobrevender ni duplicar.** Se resolvió con una sola transacción, descuento
  condicional, filas en orden fijo y la clave de idempotencia reservada al inicio. Las pruebas de
  concurrencia corren contra un PostgreSQL real, porque un mock no reproduce los bloqueos.
- **Módulos separados con una transacción común.** `orders` coordina `catalog` e `inventory` con
  puertos propios y adaptadores; separarlos en servicios exigiría además una Saga (ADR 0004).
- **Renovar la sesión sin cerrarla por error.** El refresh token rota, así que dos renovaciones en
  paralelo parecerían un robo. El frontend hace una sola y la comparte entre peticiones y pestañas.
- **Rate limit detrás de un proxy.** El backend ve la IP de nginx; nginx sobrescribe
  `X-Forwarded-For` para que el cliente no pueda falsificarla. Por eso el backend solo debe ser
  accesible a través del proxy.
- **Cobertura de un proyecto multimódulo.** Las pruebas de integración viven en `ecommerce-app` pero
  ejercitan todos los módulos; el umbral se comprueba sobre los datos combinados.

## Limitaciones conocidas

**Compras y stock**

- Si una compra queda en estado incierto y se cambia el carrito antes de reintentar, se genera una
  clave nueva y podría comprarse dos veces.
- Pasada la retención (`IDEMPOTENCY_RETENTION`, 30 días), repetir una clave cuenta como compra nueva.
- La cantidad disponible y el precio en pantalla son los del momento de la consulta; la compra se
  valida de nuevo en el servidor.
- La cantidad disponible es pública (ADR 0003), también la de un producto inactivo si se conoce su id.
- No hay pagos ni cancelación de órdenes.

**Seguridad y despliegue**

- El rate limit cuenta en memoria: con varias instancias del backend habría que compartirlo.
- Solo limita login y registro; la renovación de sesión no tiene límite.
- El backend confía en `X-Forwarded-For` desde redes privadas: solo debe accederse por el proxy.

**Interfaz**

- Los productos no tienen fotos; cada categoría tiene una ilustración.
- Los botones de categoría salen de los primeros 100 productos activos.
- Los límites del frontend (`VITE_MAX_*`) se fijan al compilar: cambiarlos exige reconstruir y
  mantenerlos iguales a los del backend. El máximo de líneas por orden solo lo valida el backend.
- El historial de movimientos muestra los últimos 50 (`STOCK_MOVEMENT_LIMIT`).

**Proyecto**

- La carga de datos de demostración no es atómica: si se interrumpe, hay que vaciar la base.
- No hay integración continua ni linter o formateador configurados.
