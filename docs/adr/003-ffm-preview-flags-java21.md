# ADR-003: Java 21 FFM Preview Flags and Future Upgrade Path

- **Status:** Accepted
- **Date:** 2026-12-26

## Context
Java 21 includes the Foreign Function & Memory (FFM) API as a **Third Preview feature (JEP 442)**. Bytecode compiled against preview APIs requires matching flags at both compile time and runtime.

## Decision
Centralize preview flags in `pom.xml` properties and apply them to `maven-compiler-plugin`, `maven-surefire-plugin`, `maven-failsafe-plugin`, and `spring-boot-maven-plugin`:
- Compile: `--release 21 --enable-preview`
- Runtime/Tests: `--enable-preview --enable-native-access=ALL-UNNAMED`

## Rationale
- Single source of truth prevents flag mismatches between local tests, CI, and packaged JAR runs.
- `--enable-native-access=ALL-UNNAMED` prepares the runtime for restricted native downcall methods (`Linker`, `SymbolLookup`) without warning spam.

## Future Upgrade Path
Upgrading to **Java 22+** (where FFM is finalized via **JEP 454**) eliminates the need for `--enable-preview`.
