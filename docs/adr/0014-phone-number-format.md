# ADR 0014: Phone number format

- **Status:** Accepted
- **Date:** 2026-11-18
- **Source:** Decision D14 in [`ProxiGaz_Project_Analysis.md` §3](../ProxiGaz_Project_Analysis.md#3-decisions-register)

## Context

Limits, the block list and support all need one phone format.

## Decision

Store E.164: `+237` and 9 digits (`^\+237[26]\d{8}$`). Accept local input formats and normalise at the edge.

## Consequences

Duplicate detection and rate limits work on one canonical value.

## Implementation state

**Partly done** — the contract validates vendor phones on create and update (`VendorWriteDTO.phone`, a `PhoneNumberDTO` with `countryCode: "237"` and `number: "[26]\d{8}"`), and the `PhoneNumber` domain value object keeps the dialling code and national number apart, accepts only supported dialling codes (`237`) and composes the stored E.164 value (`+237` + number). Not done: the domain does not yet check the Cameroon mobile prefix (`[26]`) or the nine-digit length, which only the contract enforces, and local input formats are not normalised (*amended 2026-11-28*). Client phones: PXG-022.
