# ADR-001: Black-Scholes-Merton European Option Pricing as Initial Demonstrator

- **Status:** Proposed (Pending Mentor Confirmation)
- **Date:** 2026-12-26

## Context
PanamaMatrix requires a deterministic, mathematically verifiable quantitative workload to demonstrate the performance and memory benefits of off-heap memory via Java 21's Foreign Function & Memory (FFM) API.

## Decision
Use **Black-Scholes-Merton (BSM) European Call and Put option pricing** (with continuous dividend yield `q` defaulting to `0.0`) as the initial demonstrator.

## Rationale
- Closed-form analytical formula with widely known textbook test values (e.g., Hull) and an exact invariant (**put-call parity**).
- Heavy transcendental math (`log`, `exp`, `sqrt`, normal CDF) per contract makes batch CPU throughput easy to benchmark cleanly.
- Keeping Greeks (`delta`, `gamma`, `vega`, `theta`, `rho`) nullable in the schema lets us deliver the MVP within four weeks while preserving room to add them if requested.

## Open Questions for Mentor
1. Confirm BSM European Call/Put as the target pricing model.
2. Confirm whether Greeks or Implied Volatility should be MVP or Stretch.
3. Confirm whether a native C shared library downcall (`Linker` / `SymbolLookup`) is required or optional.
