# Rate Limiter

A Spring Boot REST API demonstrating Redis-backed rate limiting with fixed-window and token-bucket algorithms.

## Requirements

- Java 25
- Redis running on `localhost:6379` (configurable in `src/main/resources/application.properties`)

## Run

Start Redis, then launch the application with the Maven wrapper:

```sh
./mvnw spring-boot:run
```

Run the test suite with:

```sh
./mvnw test
```

## Endpoints

All request bodies use JSON with a `clientId` string.

### Fixed window

- `POST /api/rate-limit/check` — increments the client's per-minute counter and returns whether the request is allowed and the remaining quota.
- `GET /api/rate-limit/status/{clientId}` — reports the current minute's counter without incrementing it.

The fixed-window limit is 100 requests per client per minute.

### Token bucket

- `POST /api/rate-limit/token-bucket/check` — checks and consumes one token from the client's bucket.

The bucket capacity is 100 tokens and refills at 100 tokens per minute.

Example request body:

```json
{"clientId":"client-123"}
```

Successful responses have the shape:

```json
{"allowed":true,"remaining":99}
```
