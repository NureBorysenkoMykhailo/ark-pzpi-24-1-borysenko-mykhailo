# GeoPass

GeoPass is a system for cataloguing and sensor-based passportization of geological educational samples. This repository currently contains the Spring Boot REST API and PostgreSQL database. The React web client described below is the implementation brief for the next development task; it is not present yet.

## Web-client implementation brief

Build a responsive React + TypeScript web application that uses the existing REST API. Use the API contract rather than inventing endpoints or storing application data only in the browser. The original Vision & Scope document was supplied separately; the relevant product goals are summarized here and distinguished from the backend functionality that exists today.

Recommended client baseline:

- React + TypeScript, scaffolded with Vite.
- React Router (or an equivalent small router) for the routes below.
- `i18next`/`react-i18next` for Ukrainian and English.
- A centralized typed API client for URL construction, JSON, authentication, locale, and errors.
- Keep the UI usable on desktop, tablet, and phone. Aim for WCAG 2.1 AA: keyboard access, visible focus, labels, semantic headings, and sufficient contrast.

No visual design system is prescribed. Use a clear, restrained catalogue/admin interface and provide loading, empty, validation, and error states. Do not add a mobile app, device configuration experience, or unsupported server behavior as if it were functional.

### Suggested routes and workflows

| Route | Purpose | Access |
|---|---|---|
| `/login` | Sign in with email and password | Public |
| `/register` | Create an account | Public |
| `/samples` | Search, filter, sort, and page through the sample catalogue | Authenticated |
| `/samples/:id` | View a sample passport, operation journal, and available measurement history | Authenticated |
| `/catalog` | Browse places of origin, sample types, and batches; show create actions only to editors | Authenticated |
| `/admin/users` | List users and change roles | ADMIN |

After sign-in, take the user to `/samples`. Navigation and mutation controls should reflect the current role, but the server remains authoritative and can still return `403`.

The main implemented workflow is: curator creates reference data and a batch; curator registers a sample; curator attaches a tag; a registered device submits measurements; the curator stores or writes off the sample. Users can inspect the resulting passport, operation history, and measurements. A sample is registered in `REGISTERED`; attaching a tag moves it to `MARKED`. Sensor measurements can move it to `MEASURED`; curator operations can store or write it off.

### Authentication and roles

- Register with `POST /api/v1/auth/register` using `{ "email", "password", "displayName" }`. New accounts always receive `VIEWER`.
- Sign in with `POST /api/v1/auth/login` using `{ "email", "password" }`. The response contains `accessToken` and `expiresAt`.
- For authenticated requests, set the HTTP `Authorization` header to the `Bearer` scheme followed by the `accessToken`. The API is stateless; it does not issue browser cookies, refresh tokens, or a logout endpoint. Client logout means clearing the locally held token.
- The JWT contains `sub` (user UUID), `role`, `iss`, `iat`, and `exp`. There is no `/me` endpoint and the token does not contain the user's email or display name. Do not invent a profile lookup.
- Prefer keeping the access token in memory for the session. If persistence across reloads is implemented, document the browser-storage trade-off and clear expired tokens. Never log or expose tokens.
- `VIEWER` can read catalogue and sample data. `CURATOR` can create places, sample types, batches, and samples; edit sample passports; attach tags; and store/write off samples. `ADMIN` also has curator rights and can manage users, devices, audit, settings, archives/backups, and public certificate records.
- A user cannot change their own role. Role values are exactly `ADMIN`, `CURATOR`, and `VIEWER`.
- A `401` should clear the invalid session and lead back to sign-in; a `403` should show an access-denied state without discarding a valid session.

### API contract

The base API path is `/api/v1`. The checked-in `openapi.yaml` is a snapshot; the running backend also serves Swagger UI at `http://localhost:8080/swagger-ui.html` and the current generated OpenAPI JSON at `http://localhost:8080/v3/api-docs`. Check the live specification when the snapshot and running API differ.

All endpoints below require a bearer token unless marked **Public** or **Device**. `ADMIN` inherits `CURATOR` permissions.

| Method and path | Purpose | Permission |
|---|---|---|
| `POST /auth/register` | Register a viewer | Public |
| `POST /auth/login` | Sign in and issue JWT | Public |
| `GET /users` | List users | ADMIN |
| `PATCH /users/{id}/role` | Change a user's role; body `{ "role": "VIEWER" }` | ADMIN |
| `GET`, `POST /origin-places` | List or create origin places | Read: authenticated; create: CURATOR |
| `GET`, `POST /sample-types` | List or create sample types | Read: authenticated; create: CURATOR |
| `GET`, `POST /batches` | List or create batches | Read: authenticated; create: CURATOR |
| `GET /batches/{id}` | Get a batch | Authenticated |
| `GET /samples` | Search and page through samples | Authenticated |
| `POST /samples` | Register a sample | CURATOR |
| `GET /samples/{id}` | Get a sample passport | Authenticated |
| `PUT /samples/{id}` | Update passport name/description with version check | CURATOR |
| `POST /samples/{id}/tag` | Attach NFC/QR tag code | CURATOR |
| `GET /samples/{id}/operations` | Read operation journal | Authenticated |
| `POST /samples/{id}/operations` | Store or write off a sample | CURATOR |
| `GET /samples/{id}/measurements` | Read the latest 100 measurements | Authenticated |
| `GET /batches/{id}/balance` | Calculate mass balance from each sample's latest measurement; incomplete until all samples are measured | Authenticated |
| `POST /batches/{id}/balance/explanations` | Record an explanation for a complete discrepant batch | CURATOR |
| `POST`, `GET /samples/{id}/moisture` | Record curator wet/dry masses and read moisture history | Create: CURATOR; read: authenticated |
| `POST /moisture/dry-mass` | Calculate dry mass from wet mass and moisture percent | CURATOR |
| `GET /samples/compare?firstSampleId=…&secondSampleId=…` | Compare latest mass, moisture, environmental readings, and recorded violation duration | Authenticated |
| `GET /samples/{id}/storage-violations` | Read recorded storage-condition violation episodes | Authenticated |
| `GET /measurements/aggregates?from=…&to=…` | UTC daily count/min/max/average by sample and batch; interval limited to 366 days | Authenticated |
| `POST /devices` | Register a device; response includes a secret key shown only once | ADMIN |
| `POST /devices/{id}/rotate-key` | Rotate a device key and reactivate it; new key shown once | ADMIN |
| `POST /measurements` | Submit a sensor packet | Device headers, no user JWT |
| `GET /admin/audit` | Page through write-action audit records | ADMIN |
| `GET`, `PUT /admin/settings` | Read/update default loss tolerance and storage violation duration | ADMIN |
| `GET /admin/exports?format=json\|csv` | Export data and settings without password hashes or device keys | ADMIN |
| `POST /admin/imports?format=json\|csv&confirmed=true` | Validate and transactionally replace data/settings from an archive | ADMIN |
| `GET`, `POST /admin/backups` | List backup metadata or create a persisted non-secret backup | ADMIN |
| `POST /admin/backups/{id}/restore` | Restore a backup only with body `{ "confirmed": true }` | ADMIN |
| `GET`, `POST /admin/certificates` | List metadata or register public server/device X.509 certificates | ADMIN |
| `POST /admin/certificates/{id}/revoke` | Revoke a registered certificate | ADMIN |

Sample search accepts `q`, `state`, `batchId`, `page`, `size`, and `sort`. `q` searches sample code/name. Pages are zero-based; default size is 20 and maximum is 100. The response has a `content` array and `page` metadata (`size`, `number`, `totalElements`, `totalPages`). Use server-side pagination instead of fetching the whole catalogue.

The device measurement endpoint is not a normal user endpoint: it authenticates with `X-Device-Serial` and `X-Device-Key`, accepts a `MeasurementRequest`, and returns `201` for a new packet or `200` for a duplicate `packetId`. Do not send the user's JWT to this endpoint or expose device keys in the UI except in one-time admin registration/key-rotation flows.

Archives and backups intentionally omit user password hashes and device key hashes. Restore does not create/change user accounts or roles: every archived user ID and email must already exist locally. Existing device key hashes are preserved; devices present in an archive but absent locally are created disabled with random unusable keys and must be explicitly re-keyed via the ADMIN rotation endpoint. Certificate exports include public X.509 certificates only. Restore requires explicit confirmation and runs transactionally; a failed validation or write rolls the entire restore back. Audit history is retained/merged rather than erased.

### Main data shapes

Use the full OpenAPI schemas for exact fields. These are the key UI-facing request/response fields:

| Entity | Fields |
|---|---|
| User | `id`, `email`, `displayName`, `role` |
| Origin place | `id`, `name`, optional `latitude`, `longitude` |
| Sample type | `id`, `name`, optional `minTemperature`, `maxTemperature`, `minHumidity`, `maxHumidity` |
| Batch | `id`, `code`, `originPlaceId`, `initialMassG`, optional `lossTolerance` (defaults to the ADMIN setting, initially 1%), `collectedOn` |
| Sample | `id`, `code`, `name`, `batchId`, `sampleTypeId`, `state`, optional `tagCode`, `description`, `version`, `createdAt` |
| Operation | `type`, optional `note`, `userName`, `performedAt` |
| Measurement | `id`, `massG`, optional `temperatureC`, `humidityPct`, `measuredAt` |

Create-sample body: `code`, `name`, `batchId`, `sampleTypeId`, optional `description`. Update-sample body: `name`, optional `description`, and the current `version` returned by the API. On a `409` version conflict, reload the passport and ask the user to retry; do not silently overwrite.

Sample states are `REGISTERED`, `MARKED`, `MEASURED`, `STORED`, and `WRITTEN_OFF`. `WRITTEN_OFF` is terminal. Valid transitions are `REGISTERED → MARKED` or `WRITTEN_OFF`; `MARKED → MEASURED` or `WRITTEN_OFF`; `MEASURED → STORED` or `WRITTEN_OFF`; and `STORED → MEASURED` or `WRITTEN_OFF`. The tag endpoint performs the `REGISTERED → MARKED` transition. The user operation endpoint accepts only `STORE` and `WRITE_OFF`; measurements arrive through the device endpoint.

### Errors, localization, and browser integration

- Errors follow RFC 9457 Problem Details (`application/problem+json`) with fields such as `type`, `title`, `status`, `detail`, and sometimes `fields` for validation errors. Validation `fields` is a list of field names. Display localized, actionable messages; do not show stack traces or raw server internals.
- Send `Accept-Language: uk` or `Accept-Language: en` with API requests. The server localizes error details in these languages. Translate client-side labels and statuses as well.
- Timestamps are ISO-8601 instants in UTC; format them in the user's locale and local time zone. The API stores mass in grams and environmental values in Celsius/percent; convert only for display if alternate units are added.
- Every API response includes `X-Request-Id`. Include it in a useful error/support detail when available.
- The backend currently has no CORS configuration. During Vite development, proxy `/api` to `http://localhost:8080` so browser requests are same-origin. For production, use a same-origin reverse proxy or add an explicit backend CORS allowlist; do not use a permissive wildcard with bearer-token APIs.

### Important scope boundary

The Vision & Scope document describes broader goals than the current backend implements. The following capabilities do **not** have corresponding user-facing API endpoints yet; do not present them as working features or fake successful saves:

- Sample photos/uploads, QR image generation/scanning, and NFC/BLE interactions.
- AI-generated descriptions and human approval workflow.
- User profile/preferences, consent, personal-data export/deletion, and log-retention controls.
- Offline mode and synchronization, scheduled notifications, subscriptions/payments, PDF passports/labels, and IGSN export.

Measurement history and UTC daily aggregates are read-only; the API does not expose a manual measurement-create action or a current-mass field on the sample itself. Storage violation intervals are inferred from ordered sensor readings; an episode is emitted only after readings remain outside configured sample-type limits for longer than the configured duration (default `PT1H`). ADMINs can change this duration through `PUT /api/v1/admin/settings`. Out-of-order readings cause the affected sample's event-time episodes to be recalculated; duplicate packets remain idempotent. Do not let a normal user call the device-only packet endpoint.

## Running the backend locally

Requirements: JDK 21, Maven 3.9+, and Docker Desktop. In Windows PowerShell, from the repository root:

```powershell
docker compose up -d db

$env:DB_URL = "jdbc:postgresql://localhost:5433/geopass"
$env:DB_USER = "geopass"
$env:DB_PASSWORD = "geopass"
$env:JWT_SECRET = "local-development-secret-change-me-32chars"
$env:ADMIN_EMAIL = "admin@geopass.local"
$env:ADMIN_PASSWORD = "ChangeMe-12345"
$env:JDK_JAVA_OPTIONS = "-Duser.timezone=UTC"

mvn spring-boot:run
```

The example secret and administrator password are for local development only; replace them outside a disposable local environment. Keep the environment variables and `mvn spring-boot:run` in the same PowerShell window. `JDK_JAVA_OPTIONS` avoids a Windows PostgreSQL/JVM timezone-name mismatch.

Docker publishes its PostgreSQL port as **5433 → container 5432** because some Windows machines already run PostgreSQL on host port 5432. Connect pgAdmin to host `localhost`, port `5433`, database/user `geopass`. The compose volume is named `pgdata`; do not run `docker compose down -v` unless you intend to delete local database data. Existing volumes retain their initialized database credentials, regardless of later changes to `POSTGRES_PASSWORD`.

When the backend is running:

| Resource | URL |
|---|---|
| API | `http://localhost:8080/api/v1` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| Live OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| Health | `http://localhost:8080/actuator/health` |

Run backend tests with `mvn test`. The API flow integration test uses Testcontainers and is skipped when Docker is unavailable.

## Backend implementation notes

- Java 21, Spring Boot 3.5, Spring Security, JPA/Hibernate, Flyway, and PostgreSQL.
- `src/main/resources/db/migration/` owns the schema; V1 is preserved and later changes use additive migrations.
- API controllers are under `src/main/java/ua/nure/geopass/web`.
- OpenAPI metadata and custom error-schema documentation are configured in `OpenApiConfig`; endpoint descriptions and request/response schemas use annotations and DTOs.
- `openapi.yaml` is a checked-in snapshot, while `/v3/api-docs` is generated from the running backend.
- Container image: `docker build -t geopass .`.
