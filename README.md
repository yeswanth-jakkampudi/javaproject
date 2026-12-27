# PanamaMatrix: Off-Heap Quantitative Pricing Engine

Initial **Java 21 + Spring Boot 3.4.5 + Maven + PostgreSQL** backend project exploring the **Java Foreign Function & Memory (FFM) API** for off-heap quantitative option pricing.

> **Assumption (Confirm With Mentor):** Black-Scholes-Merton European Call and Put option pricing (default `dividendYield = 0.0`) is used as the initial quantitative demonstrator. See [ADR-001](docs/adr/001-black-scholes-assumption.md).

## Architecture (Clean Layered Structure)
Base package: `com.panamamatrix`

| Package | Responsibility |
| :--- | :--- |
| `controller` | Thin HTTP endpoints (`PricingController`, `EngineController`, `BatchController`) — zero business logic |
| `service` | Application orchestration, timing, DTO mapping, transactions (`PricingService`, `BatchService`) |
| `repository` | Spring Data JPA repositories for PostgreSQL tables |
| `entity` | JPA entities mapped to Flyway `V1__initial_schema.sql` |
| `dto` | Validated Java `record` request/response contracts |
| `pricing` | Pure domain models, `BlackScholesMath`, `PricingEngine` strategy, `HeapBlackScholesEngine`, factory |
| `memory` | Java 21 FFM layout specs (`MemoryLayoutSpec`) and safety guard (`OffHeapMemoryGuard`) |
| `config` | Externalized `PanamaProperties` and OpenAPI configuration |
| `exception` | Domain exceptions and RFC 7807 `GlobalExceptionHandler` |

## Prerequisites
- **JDK 21** (Temurin, Oracle, or Corretto 21)
- **Apache Maven 3.9+**
- **PostgreSQL 16+** installed locally (no Docker required)
- **IDE Note:** Enable language level **Java 21 (Preview)** and VM options `--enable-preview --enable-native-access=ALL-UNNAMED`.

## Java 21 FFM Preview Flags
In Java 21, the FFM API is **Third Preview (JEP 442)**. All required flags are centralized in `pom.xml`:
- Compile: `--release 21 --enable-preview`
- Tests & runtime: `--enable-preview --enable-native-access=ALL-UNNAMED`

To run the packaged JAR directly:
```bash
java --enable-preview --enable-native-access=ALL-UNNAMED -jar target/panama-matrix.jar
```

## Quick Start
1. **Start local PostgreSQL and set database password:**
   Ensure PostgreSQL is running with a database named `panamamatrix` and user `panama`, then set:
   ```powershell
   $env:DB_PASSWORD="your_postgres_password"
   ```
2. **Run Maven tests:**
   ```bash
   mvn test
   ```
3. **Start the application:**
   ```bash
   mvn spring-boot:run
   ```
4. **Explore the API:**
   - Swagger UI: http://localhost:8080/swagger-ui.html
   - Health Check: http://localhost:8080/actuator/health
   - Sample requests: [docs/api-examples.http](docs/api-examples.http)

## Logging
- Configured in `src/main/resources/application.properties` and `src/main/resources/logback-spring.xml`.
- Writes human-readable logs to the console and rolling logs to `logs/panama-matrix.log` (gitignored, 10 MB/file, 7-day history).

## Windows / OneDrive Note
If the repository resides inside `OneDrive`, sync can occasionally lock files in `target/` or `.git/`. Pause OneDrive sync while running heavy Maven builds if you encounter file-lock errors.

## Documentation
- [ADR-001: Black-Scholes Assumption](docs/adr/001-black-scholes-assumption.md)
- [ADR-002: Structure-of-Arrays (SoA) Off-Heap Layout](docs/adr/002-soa-off-heap-layout.md)
- [ADR-003: Java 21 FFM Preview Flags](docs/adr/003-ffm-preview-flags-java21.md)
