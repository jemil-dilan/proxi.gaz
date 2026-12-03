# ADR 0020: Settings come from environment configuration

- **Status:** Accepted
- **Date:** 2026-11-18
- **Source:** Decision D20 in [`ProxiGaz_Project_Analysis.md` §3](../ProxiGaz_Project_Analysis.md#3-decisions-register)

## Context

A settings CRUD is not worth building for the pilot.

## Decision

Radius, TTL, attempts and escalation delay come from **environment configuration** (`proxigaz.*`, bound by `Configurations`). `GET /admin/settings` exposes them read-only.

## Consequences

Changing a setting needs a restart.

## Implementation state

Partly done — the `Configurations` port and `proxigaz.*` binding (PXG-004). PXG-021 added the search radius (`PROXIGAZ_SEARCH_RADIUS_METERS` / `_MAX_METERS`, 5 000 / 15 000 m, `SearchRadiusPolicy`, invalid values stop startup) and the read-only `GET /admin/settings`. The variables carry the project's `PROXIGAZ_` prefix (the sprint plan lists them unprefixed). Offer TTL, attempts and escalation delay join the settings response when their Sprint 2 tasks land.
