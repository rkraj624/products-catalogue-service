# Products Catalogue Service

A Spring Boot REST service for managing a product catalogue with UUID identifiers, database-backed roles, admin-only catalogue changes, and primary/read-replica database routing.

## What is implemented

- MVC package structure: controllers, services, repositories, models, DTOs, and configuration.
- Product CRUD with validation, unique SKUs, and optimistic locking.
- User registration with BCrypt password hashing.
- Persistent `USER` and `ADMIN` roles.
- Public registrations receive `USER`; an authenticated administrator may create a user with `role: ADMIN`.
- Existing administrators can promote or demote users through `PATCH /api/users/{id}/role`.
- HTTP Basic authentication with stateless requests.
- Consistent JSON errors for validation, malformed requests, invalid UUIDs, duplicate values, `401`, and `403` responses.
- IntelliJ HTTP Client requests, Postman collection, cURL examples, and an API seeding script.
- Configurable in-memory rate limiting with token bucket, fixed window, sliding window, and leaky bucket algorithms.

## Primary and read-replica architecture

```text
HTTP request
    |
    +-- Authentication / role lookup ------------------> WRITE database
    |
    +-- @Transactional -------------------------------> WRITE database
    |
    +-- @Transactional(readOnly = true) --------------> READ replica
```

The application uses a routing datasource backed by `LazyConnectionDataSourceProxy`. Lazy acquisition is important because JPA may otherwise acquire a connection before Spring applies the transaction's `readOnly` flag.

The routing behavior is implemented in:

- `config/TransactionRoutingDataSource.java`
- `config/DataSourceConfig.java`
- `service/ProductService.java`
- `service/UserService.java`

Authentication intentionally queries the primary database so a role promotion is effective immediately. Product and user read service methods use read-only transactions and are routed to the replica. Replication itself is a database/operations responsibility; this application does not replicate data.

Read replicas are eventually consistent. A product write may not be visible to a subsequent read until replication catches up.

## Requirements

- Java 17+
- Maven (or the included `mvnw` wrapper)
- MySQL primary database
- MySQL read replica with a read-only database user

## Configuration

The defaults are in `src/main/resources/application.properties`. Override them with environment variables in deployed environments:

```bash
export WRITE_DB_URL='jdbc:mysql://primary-host:3306/products'
export WRITE_DB_USERNAME='products_writer'
export WRITE_DB_PASSWORD='writer-password'

export READ_DB_URL='jdbc:mysql://replica-host:3306/products'
export READ_DB_USERNAME='products_reader'
export READ_DB_PASSWORD='reader-password'

export INITIAL_ADMIN_EMAIL='admin@example.com'
export INITIAL_ADMIN_PASSWORD='use-a-long-random-password'
```

The initial admin is created only if the configured email does not already exist. It is stored in the users table; there is no in-memory admin account.

Use a read-only database account for `READ_DB_USERNAME`. The application routing is not a substitute for database privileges.

`spring.jpa.hibernate.ddl-auto=update` is convenient for local development. Use a controlled migration tool and run schema migrations against the primary database in production.

## Run and verify

```bash
./mvnw spring-boot:run
```

Run tests with:

```bash
./mvnw test
```

Database routing is logged by default. To include generated SQL as well, enable `logging.level.org.hibernate.SQL=DEBUG` in `application.properties`. Example:

```text
Routing database access to the READ database at jdbc:mysql://replica-host:3306/products
Hibernate: select ...
```

SQL bind values are not enabled, so passwords and email values are not logged.

## API overview

All IDs are UUIDs.

| Method | Endpoint | Access | Database |
| --- | --- | --- | --- |
| `POST` | `/api/users` | Public registration creates `USER`; authenticated `ADMIN` may create `ADMIN` | Write |
| `GET` | `/api/users` | `ADMIN` | Read replica |
| `GET` | `/api/users/{id}` | `ADMIN` | Read replica |
| `PUT` | `/api/users/{id}` | `ADMIN` | Write |
| `PATCH` | `/api/users/{id}/role` | `ADMIN` | Write |
| `DELETE` | `/api/users/{id}` | `ADMIN` | Write |
| `GET` | `/api/products` | Authenticated `USER` or `ADMIN` | Read replica |
| `GET` | `/api/products/{id}` | Authenticated `USER` or `ADMIN` | Read replica |
| `POST` | `/api/products` | `ADMIN` | Write |
| `PUT` | `/api/products/{id}` | `ADMIN` | Write |
| `DELETE` | `/api/products/{id}` | `ADMIN` | Write |

Example role promotion:

```bash
curl -u 'admin@example.com:password' \
  -X PATCH http://localhost:8080/api/users/<user-uuid>/role \
  -H 'Content-Type: application/json' \
  -d '{"role":"ADMIN"}'
```

An administrator may also create an administrator directly:

```bash
curl -u 'admin@example.com:password' \
  -X POST http://localhost:8080/api/users \
  -H 'Content-Type: application/json' \
  -d '{"name":"Catalog Admin","email":"catalog-admin@example.com","password":"1234","role":"ADMIN"}'
```

Unauthenticated registration requests that submit `role: ADMIN` are safely downgraded to `USER`.

Example product request:

```json
{
  "sku": "SKU-1001",
  "name": "Wireless Headphones",
  "description": "Noise-cancelling headphones",
  "price": 99.99,
  "active": true
}
```

## Testing without Postman

- IntelliJ HTTP Client: open `requests/catalog.http` and run requests from the gutter.
- Postman: import `requests/products.postman_collection.json`; requests run in order and capture generated UUIDs automatically.
- cURL reference: `requests/catalog-curl.sh`.
- Seed products through the API: `./requests/seed-products.sh 1000` (or pass a larger count). The script creates unique SKUs and stops on the first non-`201` response.

## Error responses

Validation failures return field-level messages:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "fieldErrors": {
    "password": "password must be between 4 and 72 characters"
  }
}
```

## Rate limiting

The rate-limit filter runs for `/api/**` after Basic authentication. Authenticated requests are keyed by username; unauthenticated requests are keyed by client IP address. Rejected requests return `429 Too Many Requests` with `Retry-After`, `X-RateLimit-Limit`, and `X-RateLimit-Remaining` headers.

Configure the algorithm and limits in `application.properties`:

```properties
app.rate-limit.enabled=true
app.rate-limit.algorithm=TOKEN_BUCKET
app.rate-limit.limit=60
app.rate-limit.burst-capacity=20
app.rate-limit.window=1m
```

Supported algorithms:

- `TOKEN_BUCKET`: allows a configurable burst and refills tokens over time; the default recommendation.
- `FIXED_WINDOW`: allows `limit` requests per fixed `window`; simplest, but can burst at window boundaries.
- `SLIDING_WINDOW`: counts requests over the continuously moving window; smoother but stores timestamps.
- `LEAKY_BUCKET`: queues up to `burst-capacity` requests and drains at a fixed rate.

The implementation is in `ratelimit/` and is intentionally in-memory. Each application instance has its own counters. For multiple application instances, use a shared Redis/API-gateway limiter so clients cannot bypass limits by switching instances.

## Production considerations

- Replace HTTP Basic authentication with OAuth2/OIDC or JWT for externally exposed deployments.
- Never commit database or initial-admin credentials; inject them through a secret manager/environment.
- Monitor replica lag and define a read-after-write strategy for workflows that require immediate consistency.
- Add pagination and filtering before exposing a large catalogue through `GET /api/products`.
- Add rate limiting and audit logging around registration, role changes, and product mutations.
