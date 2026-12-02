# ADR 0012: `is_open_now` belongs to the vendor

- **Status:** Accepted
- **Date:** 2026-11-18
- **Source:** Decision D12 in [`ProxiGaz_Project_Analysis.md` §3](../ProxiGaz_Project_Analysis.md#3-decisions-register)

## Context

The spec has a single "Ouvert maintenant" toggle per vendor, while availability is per brand.

## Decision

`is_open_now` is a **Vendor** attribute; `is_available` and `available_until` stay on **VendorBrand**. A vendor's brand is available when `vendor.is_active ∧ vendor.is_open_now ∧ brand.is_available ∧ brand.available_until > :now`.

## Consequences

One toggle closes the whole shop.

## Implementation state

**Done** — PXG-065 moved `c_is_open_now` from `t_vendor_brands` to `t_vendors` (`v-11-open-now-on-vendor.xml`, vendors start closed). The vendor sets it with `PUT /vendor/open-status`; admins read it in `VendorDTO` but cannot change it. Offer availability is switched by the vendor with `PUT /vendor/brands/{id}/availability` (end of the business day in Africa/Douala when no end is given). PXG-017 made the combined rule a single definition: `domain.vendoroffer.Availability` (vendor active ∧ open now ∧ offer available ∧ `availableUntil > now`) and its SQL twin `AvailabilitySql` (also excludes removed offers, binds `:now` from the application clock). `AvailabilitySqlDataTest` runs the domain truth table through Postgres and fails if the two diverge.
