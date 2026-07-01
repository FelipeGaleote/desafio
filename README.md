# Scale Weighing System

Grain weighing reception, stabilization, and reporting system for a grain-transport
company with truck scales (ESP32 + LPR) across multiple branches.

## Stack

- Java 17 + Spring Boot 3.3
- PostgreSQL 16 + Flyway (migrations)
- springdoc-openapi (Swagger UI)
- Maven
- Docker / Docker Compose
- JUnit 5, Mockito, AssertJ, Testcontainers, Awaitility

## How to run

### Via Docker Compose (recommended)

```bash
docker compose up -d --build
```

The API comes up at `http://localhost:8080`. Flyway migrations are applied
automatically on startup. Swagger UI: `http://localhost:8080/swagger-ui.html`
(OpenAPI JSON at `/v3/api-docs`).

To restart from scratch (wiping the Postgres volume):

```bash
docker compose down -v
docker compose up -d --build
```

### Locally (without Docker for the application)

Requires Java 17+ and a local Postgres (or `docker compose up -d postgres`).

```bash
mvn spring-boot:run
```

The default configuration (`application.yml`) points to
`jdbc:postgresql://localhost:5432/scale_weighing`, user `scale_app`, password
`changeme` (overridable via the `POSTGRES_PASSWORD` env var).

### Tests

```bash
mvn test
```

Includes unit tests (stabilization strategy, stabilization engine under concurrency,
margin calculation, authentication filter, ingestion controller) and an integration
test with Testcontainers (`WeighingIngestionIntegrationTest`) that spins up a real
Postgres, applies the migrations, and validates the full weighing flow, including
idempotency.

### Simulating the ESP32 manually

With the stack up (`docker compose up -d`), run:

```bash
./scripts/simulate-esp32.sh
```

The script creates the necessary reference data (branch, grain type, truck, scale),
opens a transport transaction, sends readings every 100ms simulating noisy weight
converging, sends retries (to prove idempotency), and confirms via the API that
exactly one weighing was persisted, also showing the potential profits report.

## Architecture

Package-by-feature structure, with internal layers (entity/repository/
service/controller/dto) per package:

```
config/          OpenAPI
security/        scale authentication by API key (filter), request body caching
common/          report filter, pagination, global exception handling
branch/          branch reference data
graintype/       grain type reference data
truck/           truck reference data
scale/           scale reference data (business key = ESP32 id)
stock/           grain stock per branch (used in margin calculation)
transaction/     transport transaction lifecycle (purchase + weighing)
weighing/        stabilized weighing record + ESP32 ingestion endpoint
stabilization/   stabilization engine (Strategy + state-machine based engine)
pricing/         dynamic margin/profit calculation
reports/         aggregated reports (weighings, costs, potential profits)
```

### Flow of a weighing

1. A truck receives a demand: `POST /api/v1/transport-transactions` creates a
   `TransportTransaction` (status `OPEN`) linking truck, grain type, and branch.
2. The truck returns to the branch and is directed to the scale. The ESP32 starts
   sending `POST /api/v1/ingest/weighings` every 100ms with `{id, plate, weight}`.
   The controller only enqueues the reading onto a dedicated executor
   (`weighingIngestionExecutor`) and returns `202` immediately — it does not wait for
   the reading to be processed. See "Decoupling ingestion from processing" below.
3. The `StabilizationEngine` (running on that executor's worker threads, not the
   Tomcat request thread) keeps, per scale, a sliding window of readings.
   Once the window converges (see the stabilization section below), the average is
   sent to `WeighingService`, which:
   - looks up the open `TransportTransaction` matching the plate,
   - calculates tare, net weight, and cost,
   - persists the `Weighing` record,
   - marks the transaction as `COMPLETED`,
   - increments the branch's grain stock (used in margin calculation).
4. When the weight drops back to zero (truck leaves the scale), the scale's state is
   reset, ready for the next truck.

### Decoupling ingestion from processing

`WeighingIngestController` does not call `StabilizationEngine.onReading` directly on
the Tomcat request thread. It submits it to `weighingIngestionExecutor`, a bounded
`ThreadPoolExecutor` (`scale-weighing.stabilization.ingestion-thread-pool-size`,
default 16 threads; `ingestion-queue-capacity`, default 2000), and returns `202`
right away.

This matters because `StabilizationEngine.onReading` isn't always cheap: while
accumulating readings it's just an in-memory buffer update, but the reading that
triggers stabilization also performs a **synchronous database write**
(`WeighingService.persistStabilized`) while holding that scale's `ReentrantLock`.
Running that on the HTTP request thread would tie up Tomcat's thread pool under load
from hundreds of scales posting every 100ms — enough concurrent stabilizations could
exhaust the pool and start rejecting unrelated requests. Moving the work to a
separate, bounded pool keeps request handling fast and isolates ingestion load from
the rest of the API.

The queue is deliberately bounded rather than unbounded: if it fills up (the app is
falling behind), new readings are rejected with `503 Service Unavailable` instead of
growing memory without limit. This is safe because the protocol already tolerates
losing readings — the ESP32 resends every 100ms and stabilization is based on a
rolling window, not any single sample, so a dropped reading just delays convergence
slightly rather than corrupting it.

One trade-off worth calling out: with a multi-threaded pool, strict per-scale
ordering of readings is no longer guaranteed the way it implicitly was when
processing was synchronous on the request thread (where the ESP32 would wait for a
response before sending the next reading). In practice this is a non-issue for a
single physical scale (its ESP32 has one request in flight at a time), and the
sliding-window algorithm already tolerates minor jitter in arrival order; but it's
listed here for completeness rather than left implicit.

### Scale authentication

Each scale has an API key generated on creation (returned in plain text **only
once**; only the SHA-256 hash is stored). The ingestion endpoint
(`/api/v1/ingest/**`) is protected by a filter (`ScaleApiKeyFilter`) that:

1. Requires the `X-Scale-Api-Key` header.
2. Reads the `id` field from the request body (via a request wrapper with a cached
   body, so it doesn't prevent the controller from reading it afterwards).
3. Checks that the scale exists, is active, and that the key matches the stored
   hash. Otherwise, responds with `401`/`403` before reaching the controller.

The other endpoints (CRUD, reports) do not go through this filter.

## Stabilization strategy

**Problem**: the scale oscillates constantly (the physical stabilization mechanism
hasn't been implemented yet), so we can't simply save the last reading received —
we need to detect the moment the values converge.

**Chosen strategy: sliding window + amplitude (max-min)**, implemented behind a
`StabilizationStrategy` interface (Strategy pattern), with
`SlidingWindowAmplitudeStrategy` as the default implementation:

1. For each scale (ESP32 `id`), the last N readings are kept in memory
   (`scale-weighing.stabilization.window-size`, default 10 — about 1s of data at
   100ms/reading).
2. On each new reading, the amplitude (`max - min`) of the window is computed
   (including the new reading). If the window is already full and the amplitude
   falls below a configurable threshold (`threshold-kg`, default 2kg), the reading
   is considered stabilized.
3. The persisted weight is the window's **arithmetic mean**, smoothing out point
   noise instead of relying on a single reading.
4. Truck arrival/departure detection: readings below `zero-weight-threshold-kg`
   (default 50kg) are interpreted as "empty scale", triggering a reset of that
   scale's buffer.
5. A periodic cleanup (`@Scheduled`, every 30s) resets buffers with no readings for
   more than `stale-buffer-timeout-minutes` (default 5min), in case an ESP32 loses
   connection mid-weighing and would otherwise leave the scale stuck indefinitely.

Each scale has its own buffer and lock (`ConcurrentHashMap<scaleId,
ScaleReadingBuffer>`, with a `ReentrantLock` per scale), so different scales never
block each other — necessary since "all scales can send data simultaneously".

The strategy is pluggable: to swap the algorithm (e.g. a Kalman filter, moving
median, etc.), just implement `StabilizationStrategy` and swap the bean used by
`StabilizationEngine`.

## Main endpoints

- `POST /api/v1/ingest/weighings` — ESP32 ingestion (authenticated via
  `X-Scale-Api-Key`).
- CRUD: `/api/v1/branches`, `/api/v1/grain-types`, `/api/v1/trucks`,
  `/api/v1/scales` (+ `/rotate-key`), `/api/v1/transport-transactions` (+
  `/cancel`), `/api/v1/grain-stocks`, `/api/v1/weighings` (read-only).
- Reports (all accept the same optional, combinable filters `branchId`,
  `truckId`, `grainTypeId`, `dateFrom`, `dateTo`, `page`, `size`, returning a
  paginated list + aggregate summary of the full filtered set):
  - `GET /api/v1/reports/weighings`
  - `GET /api/v1/reports/costs`
  - `GET /api/v1/reports/potential-profits`

Full interactive documentation at `/swagger-ui.html`.

## Suggestions for evolution

- **Move beyond the in-process executor to a real queue** (Kafka/RabbitMQ) partitioned
  by scale id. The in-process `weighingIngestionExecutor` already decouples ingestion
  from the HTTP thread within a single instance, but a partitioned external queue would additionally guarantee
  strict per-scale ordering and let ingestion scale across multiple app instances.
- **Externalize the stabilization engine's state** (Redis or consistent routing per
  scale) if the application starts running multiple instances — today the
  `ConcurrentHashMap` assumes a single JVM owns all buffers.
- **Metrics** (Micrometer/Prometheus): time-to-stabilization per scale, readings
  discarded due to missing transaction, stale buffer resets.
