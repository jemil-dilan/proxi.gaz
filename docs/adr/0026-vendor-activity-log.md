# ADR 0026: Vendor activity log

- **Status:** Accepted
- **Date:** 2026-11-25
- **Source:** PXG-065

## Context

Vendors now change data themselves: the shop's "open now" toggle and each offer's availability. The pilot KPIs need to know how often vendors keep that data fresh. The admin audit log (ADR 0023) requires an admin user as actor, and is read by admins investigating changes, not by KPI queries.

## Decision

Vendor self-service actions go to a separate append-only table, `t_vendor_activity_log` (vendor, action, optional target, allowlisted jsonb metadata, created_at, insertion sequence), written in the same transaction as the change (`Propagation.MANDATORY`).

- Actions: `VENDOR_OPEN_STATUS_CHANGED` (`isOpenNow`, `previousOpenNow`) and `VENDOR_AVAILABILITY_CHANGED` (target: the offer; `isAvailable`, `previousAvailable`, `availableUntil`, `defaulted`).
- Every call is recorded, even when the value does not change: a re-confirmation is the freshness signal.
- Metadata never holds phone numbers, tokens or prices.

## Consequences

Two logs instead of one generalised actor log; a timeline of everything that happened to a vendor reads both. There is no read endpoint yet: the KPI work (Sprint 3) adds the queries it needs.

## Implementation state

**Done** — PXG-065 (`v-11-open-now-on-vendor.xml`, `JpaVendorActivityLogRepository`).
