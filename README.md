# ProxiGaz

Backend API for a neighborhood gas-cylinder ordering pilot (Cameroon). Clients request nearby stock; vendors accept/refuse offers; delivery is confirmed with a code. Frontend / PWA is out of scope of this repository’s current plan.

## Status

| Area | State |
|------|--------|
| Manual demand/vendor test | Go by explicit user waiver — Sprint 0 coding unblocked |
| Sprint 0 — Foundations | Done (`PXG-001`–`PXG-011`) |
| Sprint 1 — Vendor & Catalog | In progress (`PXG-013`–`PXG-015` and Epic 1.0 `PXG-054`–`PXG-062` done; `PXG-063` awaits its staging run; Epic 1.2: brand catalogue `PXG-064`, vendor brand offers `PXG-016` and vendor self-service availability `PXG-065` and the availability rule `PXG-017` done; Epic 1.3 done: nearby query `PXG-020`, configurable radius `PXG-021`, public nearby `PXG-066`, quote `PXG-067`; the exit criteria still need the staging run and contract C1) |
| Sprints 2–4 | Not started |

Authoritative checklist: [`status.md`](status.md). Sprint breakdown: [`docs/ProxiGaz_Sprint_Plan.md`](docs/ProxiGaz_Sprint_Plan.md). How to work on tasks: [`docs/ProxiGaz_Implementation_Guideline.md`](docs/ProxiGaz_Implementation_Guideline.md).

## What works today

- Hexagonal Spring Boot scaffold with a **Demo** vertical slice (CRUD, Liquibase, OpenAPI-generated API, OAuth2 JWT scopes).
- PostgreSQL **+ PostGIS** (Liquibase enables the extension; CI/tests use `postgis/postgis:17-3.5`).
- Core domain tables migrated, including the shared `t_users` identity and role tables, vendor profiles with GIST-indexed locations, orders/offers, and related records.
- The User aggregate owns account identity, roles, optional normalized email, and admin password hashes. Vendor is a separate aggregate linked one-to-one to User by `t_vendors.c_user_id`.
- Admins can create and update vendors through `POST /admin/vendors` and `PUT /admin/vendors/{vendorId}`. Onboarding returns a one-time, cryptographically random vendor session token; only its SHA-256 hash is stored. Vendor locations persist as PostGIS geography points.
- Admins can activate vendors separately from profile updates through `PUT /admin/vendors/{vendorId}/status`. `GET /admin/vendors` supports pagination, active-status/name filters, and `sort` (`name` / `createdAt`). `GET /admin/vendors/{vendorId}` returns vendor detail including session metadata. Nearby-search filtering remains PXG-020 work.
- Vendor sessions use opaque bearer tokens. `GET /vendor/session` validates a token and returns vendor `name` / `isActive`; inactive vendors get **403**. Admins rotate or revoke through `/admin/vendors/{vendorId}/session` (soft-revoke). Token responses send `Cache-Control: no-store`. Sessions are long-lived until revoked or rotated; raw tokens are returned only once and only their hashes are stored.
- Domain VOs: order status state machine, Money (FCFA), GeoPoint, ConfirmationCode, TrackingToken, Availability.
- Config profiles: `local` (default, development defaults allowed), `staging`, `production` (secrets required via env); see [`docs/RUNTIME.md`](docs/RUNTIME.md).
- Optional initial admin creation at startup uses environment-provided credentials and stores a BCrypt password hash; see [`docs/RUNTIME.md`](docs/RUNTIME.md).
- The `local` Liquibase context seeds a development-only admin (`admin@proxigaz.local` / `password`) and five fictional vendors in central Douala, open and selling two demo brands, so `GET /vendors/nearby?lat=4.05&lng=9.70` returns results locally. Seed data is excluded from staging and production contexts.
- CI: Spotless + unit / data / e2e tests on GitHub Actions, an OpenAPI contract job (Spectral lint and an oasdiff breaking-change check against the target branch), and an API scenario job that runs the Sprint 1 Hurl scenario against the Jib image in Docker Compose.
- API docs (`/v3/api-docs`, Swagger UI) are public on the `local` and `staging` profiles only; production does not serve them.
- Brand catalogue: `GET /admin/brands` (sorted, optional `isActive` filter) and `POST /admin/brands`. Names are trimmed and unique regardless of case and spacing (`409 PROXIGAZ-409-003`); there is no seed, admins add brands. Vendors pick brands from this list.
- Vendor brand offers: `/admin/vendors/{vendorId}/brands` (`POST`, `GET`, `PUT /{vendorBrandId}`, `DELETE /{vendorBrandId}`). An offer is an active catalogue brand in one bottle size (kg, two decimals) with prices with and without an empty bottle (whole FCFA). A vendor sells each brand and size once (`409 PROXIGAZ-409-004`); an unknown or inactive brand is `422 PROXIGAZ-422-001`. Deletion is soft. A price without exchange that is not higher than the price with exchange is accepted with a warning.
- Vendor self-service (vendor session token): `GET /vendor/brands`, `PUT /vendor/brands/{vendorBrandId}/availability` (switching on without `availableUntil` keeps the offer on until the end of the day in Africa/Douala) and `PUT /vendor/open-status` (one toggle for the whole shop; vendors start closed). A vendor only ever reaches its own offers (`404 PROXIGAZ-404-003` otherwise). Every call is recorded in `t_vendor_activity_log` (ADR 0026).
- One availability rule: an offer is sellable when the vendor is active and open, the offer is on, and `availableUntil` is still ahead (checked at query time, no expiry job). It exists in Java (`Availability`) and as a SQL fragment (`AvailabilitySql`); a data test keeps them identical.
- Public nearby search: `GET /vendors/nearby?lat=…&lng=…[&brand=…&sizeKg=…&radiusM=…]`, no authentication, coordinates inside Cameroon, at most 30 vendors, the radius used returned as `radiusMeters`, `Cache-Control: no-store`, 100 requests per minute and IP (`PROXIGAZ_NEARBY_RATE_LIMIT_PER_MINUTE`). `brand` is a name matched regardless of case and spacing.
- Public quote: `POST /orders/quote {brandLinkId, hasEmptyBottle, isPickup}` returns `unitPrice`, `deliveryFee`, `total` (XAF) and `quotedAt`, writes nothing, `no-store`. An offer that cannot be sold now is `409 PROXIGAZ-409-013`; an unknown or removed one `404 PROXIGAZ-404-003`. The price rule (`PriceCalculator`) is the one order creation will reuse.
- Nearby query: PostGIS `ST_DWithin`/`ST_Distance` on `geography`, served by the GIST index on vendor locations; nearest first (ties by vendor id), only vendors with an offer sellable now, optional brand and size filters, never the vendor phone. The radius defaults to `PROXIGAZ_SEARCH_RADIUS_METERS` (5 000 m) and is capped at `PROXIGAZ_SEARCH_RADIUS_MAX_METERS` (15 000 m); `GET /admin/settings` shows the effective values.
- Admin audit log: every admin vendor, brand and offer write (vendor create, update, activate/deactivate, session rotate/revoke; brand create; offer add, update, remove) records who did what in `t_admin_audit_log`, in the same transaction as the change. `GET /admin/audit-log?targetType=VENDOR&targetId=…` lists entries newest first. Metadata never contains tokens, hashes or personal field values (offer prices are recorded).
- Server logs carry a request correlation ID on every line; SQL statements are logged on `local` (with bind values) and `staging` (without); slow queries are logged everywhere. See [`docs/RUNTIME.md`](docs/RUNTIME.md#logging).

Admin login (AUTH-01) includes JWT auth plus PXG-059 hardening (email+IP lockout → `429` / `Retry-After`, roles on `/admin/auth/me`, password `minLength`). Vendor management (VEN-01–03) and vendor session validation/rotation are implemented. Vendor brands/availability, production geo search, orders, fallback, and reviews are **not** implemented yet — see `status.md` use-case table.

Sprint delivery policy: every completed sprint closes with a staging deployment, release notes, and an annotated SemVer tag. The release workflow builds the image with Jib and publishes it to Docker Hub and GHCR; **no staging environment is provisioned yet**. Production promotion follows acceptance. See [`docs/RELEASE_AND_DEPLOYMENT.md`](docs/RELEASE_AND_DEPLOYMENT.md).

Architecture decisions are recorded as ADRs in [`docs/adr/`](docs/adr/README.md).

## Stack

- Java 25, Spring Boot 4.x, Gradle
- PostgreSQL + PostGIS + Liquibase
- OpenAPI-first (`specs/openapi/main.yaml`)
- Testcontainers + Cucumber e2e

## Quick start

```bash
cp .env.example .env   # edit secrets as needed; never commit .env
# Start PostGIS locally, e.g.:
# docker run --name proxigaz-db -e POSTGRES_USER=proxigaz -e POSTGRES_PASSWORD=proxigaz \
#   -e POSTGRES_DB=proxigaz -p 5432:5432 -d postgis/postgis:17-3.5
./gradlew bootRun
```

The default `local` profile applies the local seed data. The seeded account and vendors are for local development only.

To run the application and PostGIS with Docker Compose, build the image with Jib, then start the stack (the app needs about 35 s to answer on `:8080`):

```bash
./gradlew jibDockerBuild -Djib.to.image=proxigaz:local
docker compose up -d
```

This is the local development stack only; it does not deploy to staging.

Tests:

```bash
./gradlew test
./gradlew dataTest
./gradlew e2eTest
```

API scenarios ([Hurl](https://hurl.dev) files in `api-scenarios/`, run against a running server; CI runs them on every PR against the Compose stack):

```bash
scripts/install-hurl.sh                           # pinned, checksum-verified, to ~/.local/bin (or Docker is used)
scripts/run-api-scenarios.sh local                # against a running local stack
scripts/run-api-scenarios.sh --reset-local local  # rebuild image + fresh local database first (deletes the Compose DB volume)
```

OpenAPI contract checks (Node.js 22+ for Spectral; oasdiff installs to `~/.local/bin`):

```bash
scripts/validate-openapi.sh            # lint specs/openapi/main.yaml
scripts/install-oasdiff.sh             # pinned, checksum-verified
scripts/check-openapi-breaking.sh <base.yaml> specs/openapi/main.yaml
```

## Commits

Use Commitizen: `cz c`. Pick the type that matches the change (`docs`, `feat`, `fix`, …). Scope is the task id: e.g. `docs(PXG-002): …`. See the Implementation Guideline.

## Security

How to report vulnerabilities and which lines are supported: [`SECURITY.md`](SECURITY.md).
