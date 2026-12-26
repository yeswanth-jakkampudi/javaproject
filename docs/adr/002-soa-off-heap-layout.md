# ADR-002: Structure-of-Arrays (SoA) Off-Heap Memory Layout

- **Status:** Accepted (Implemented in Week 2)
- **Date:** 2026-12-26

## Context
When pricing batches of 10,000 to 1,000,000 option contracts off-heap, memory layout strongly affects CPU cache efficiency and interoperability with native code.

## Decision
Store batch inputs and outputs in **Structure-of-Arrays (SoA)** layout inside dedicated `MemorySegment` columns (`S[]`, `K[]`, `T[]`, `r[]`, `sigma[]`, `type[]`, `price[]`), wrapped in an `AutoCloseable` `OffHeapMatrix` owning an `Arena`.

## Rationale
- Sequential contiguous reads maximize CPU cache-line utilization.
- Zero-copy partitioning (`MemorySegment.asSlice`) across threads becomes trivial for `Arena.ofShared()` parallel execution.
- Passing column pointers directly to an optional C kernel avoids struct padding mismatches between Java and C.
- Deterministic deallocation via `try-with-resources` prevents off-heap memory leaks.

## Consequences
- Slightly more indexing code inside the `memory` package, mitigated by isolating all `MemorySegment` / `VarHandle` logic away from controllers and services.
