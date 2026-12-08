# ADR 0013: Time handling

- **Status:** Accepted
- **Date:** 2026-11-18
- **Source:** Decision D13 in [`ProxiGaz_Project_Analysis.md` §3](../ProxiGaz_Project_Analysis.md#3-decisions-register)

## Context

Tests need control of time, and the API serves clients in Africa/Douala.

## Decision

All timestamps are `TIMESTAMPTZ` in UTC. The API uses ISO-8601 UTC. Display in Africa/Douala is a frontend concern. SQL receives `:now` from the `Clock` port and never calls `now()` in business queries.

## Consequences

`FakeClock` drives time-based tests without touching the database.

## Implementation state

**Implemented (PXG-081)** — `TIMESTAMPTZ` everywhere, the `Clock` port with `SystemClock`/`FakeClock` (PXG-008), and offset-aware API date-times. OpenAPI generation uses Java `OffsetDateTime`; domain `Instant` values are serialized in UTC with `Z`, and offset-bearing request values are converted to the same instant before entering the domain. The wire format now conforms to the contract's `date-time` / RFC 3339 semantics.
