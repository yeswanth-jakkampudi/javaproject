# PanamaMatrix REST API — Postman Examples

Base URL: `http://localhost:8080`

Start your local PostgreSQL service, set `DB_PASSWORD`, and start the Spring Boot application:
```powershell
$env:DB_PASSWORD="your_postgres_password"
mvn spring-boot:run
```

---

## 1. Instruments CRUD (`/api/instruments`)

### 1.1 Create Instrument — `POST /api/instruments`
**Request Body (`Content-Type: application/json`):**
```json
{
  "symbol": "AAPL",
  "optionType": "CALL",
  "spotPrice": 100.0,
  "strikePrice": 100.0,
  "timeToMaturityYears": 1.0,
  "riskFreeRate": 0.05,
  "volatility": 0.20,
  "dividendYield": 0.0
}
```

**Response (`201 Created`):**
- Header: `Location: http://localhost:8080/api/instruments/11111111-1111-1111-1111-111111111111`
```json
{
  "id": "11111111-1111-1111-1111-111111111111",
  "symbol": "AAPL",
  "optionType": "CALL",
  "spotPrice": 100.0,
  "strikePrice": 100.0,
  "timeToMaturityYears": 1.0,
  "riskFreeRate": 0.05,
  "volatility": 0.2,
  "dividendYield": 0.0,
  "createdAt": "2026-12-26T11:20:00Z",
  "updatedAt": "2026-12-26T11:20:00Z"
}
```

---

### 1.2 List Instruments — `GET /api/instruments`
Optional query params: `?symbol=AAPL&page=0&size=20&sort=createdAt,desc`

**Response (`200 OK`):**
```json
{
  "content": [
    {
      "id": "11111111-1111-1111-1111-111111111111",
      "symbol": "AAPL",
      "optionType": "CALL",
      "spotPrice": 100.0,
      "strikePrice": 100.0,
      "timeToMaturityYears": 1.0,
      "riskFreeRate": 0.05,
      "volatility": 0.2,
      "dividendYield": 0.0,
      "createdAt": "2026-12-26T11:20:00Z",
      "updatedAt": "2026-12-26T11:20:00Z"
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 20,
  "number": 0
}
```

---

### 1.3 Get Instrument by ID — `GET /api/instruments/{id}`
Example: `GET http://localhost:8080/api/instruments/11111111-1111-1111-1111-111111111111`

**Response (`200 OK`):**
```json
{
  "id": "11111111-1111-1111-1111-111111111111",
  "symbol": "AAPL",
  "optionType": "CALL",
  "spotPrice": 100.0,
  "strikePrice": 100.0,
  "timeToMaturityYears": 1.0,
  "riskFreeRate": 0.05,
  "volatility": 0.2,
  "dividendYield": 0.0,
  "createdAt": "2026-12-26T11:20:00Z",
  "updatedAt": "2026-12-26T11:20:00Z"
}
```

---

### 1.4 Update Instrument — `PUT /api/instruments/{id}`
**Request Body (`Content-Type: application/json`):**
```json
{
  "symbol": "AAPL",
  "optionType": "PUT",
  "spotPrice": 42.0,
  "strikePrice": 40.0,
  "timeToMaturityYears": 0.5,
  "riskFreeRate": 0.10,
  "volatility": 0.20,
  "dividendYield": 0.0
}
```

**Response (`200 OK`):**
```json
{
  "id": "11111111-1111-1111-1111-111111111111",
  "symbol": "AAPL",
  "optionType": "PUT",
  "spotPrice": 42.0,
  "strikePrice": 40.0,
  "timeToMaturityYears": 0.5,
  "riskFreeRate": 0.1,
  "volatility": 0.2,
  "dividendYield": 0.0,
  "createdAt": "2026-12-26T11:20:00Z",
  "updatedAt": "2026-12-26T11:22:00Z"
}
```

---

### 1.5 Delete Instrument — `DELETE /api/instruments/{id}`
Example: `DELETE http://localhost:8080/api/instruments/11111111-1111-1111-1111-111111111111`

**Response:** `204 No Content` (empty body)

---

## 2. Pricing Calculations (`/api/pricing`)

### 2.1 Calculate with Direct Inputs — `POST /api/pricing/calculate`
**Request Body (`Content-Type: application/json`):**
```json
{
  "symbol": "AAPL",
  "optionType": "CALL",
  "engineType": "HEAP",
  "spotPrice": 100.0,
  "strikePrice": 100.0,
  "timeToMaturityYears": 1.0,
  "riskFreeRate": 0.05,
  "volatility": 0.20,
  "dividendYield": 0.0
}
```

**Response (`201 Created`):**
- Header: `Location: http://localhost:8080/api/pricing/results/22222222-2222-2222-2222-222222222222`
```json
{
  "id": "22222222-2222-2222-2222-222222222222",
  "instrumentId": null,
  "symbol": "AAPL",
  "optionType": "CALL",
  "engineType": "HEAP",
  "spotPrice": 100.0,
  "strikePrice": 100.0,
  "timeToMaturityYears": 1.0,
  "riskFreeRate": 0.05,
  "volatility": 0.2,
  "dividendYield": 0.0,
  "computedPrice": 10.450583572185565,
  "d1": 0.35,
  "d2": 0.15,
  "expired": false,
  "computeDurationNs": 14500,
  "calculatedAt": "2026-12-26T11:25:00Z"
}
```

### 2.2 Calculate from Saved Instrument — `POST /api/pricing/calculate`
**Request Body (`Content-Type: application/json`):**
```json
{
  "instrumentId": "11111111-1111-1111-1111-111111111111",
  "engineType": "HEAP"
}
```

**Response (`201 Created`):** Same shape as above with `instrumentId` populated.

---

### 2.3 List Pricing Results — `GET /api/pricing/results`
Optional query params: `?instrumentId=<uuid>&page=0&size=20&sort=calculatedAt,desc`

**Response (`200 OK`):** Paginated `Page<PricingCalculationResponse>` JSON.

---

### 2.4 Get Pricing Result by ID — `GET /api/pricing/results/{id}`
Example: `GET http://localhost:8080/api/pricing/results/22222222-2222-2222-2222-222222222222`

**Response (`200 OK`):** Single `PricingCalculationResponse` JSON object.

---

## 3. Error Responses (RFC 7807 `ProblemDetail`)

### Validation Error (`400 Bad Request`)
```json
{
  "type": "https://panamamatrix.dev/errors/validation",
  "title": "Validation Failed",
  "status": 400,
  "detail": "Request validation failed. Check fieldErrors for details.",
  "fieldErrors": [
    {
      "field": "volatility",
      "message": "volatility must be > 0"
    }
  ]
}
```

### Resource Not Found (`404 Not Found`)
```json
{
  "type": "https://panamamatrix.dev/errors/not-found",
  "title": "Resource Not Found",
  "status": 404,
  "detail": "Instrument not found: 99999999-9999-9999-9999-999999999999"
}
```

### Invalid UUID Parameter (`400 Bad Request`)
```json
{
  "type": "https://panamamatrix.dev/errors/invalid-parameter",
  "title": "Invalid Parameter",
  "status": 400,
  "detail": "Invalid value for parameter 'id': not-a-uuid"
}
```

---

## 4. Transactional Pricing Workflow & History (`FinancialInstrument` → `PricingRequest` → `PricingResult`)

### 4.1 Execute Full Workflow — `POST /api/pricing/workflow`
Validates input → saves/resolves `FinancialInstrument` → saves `PricingRequest` (`PENDING`) → calculates Black-Scholes price → validates finite non-negative result → saves linked `PricingResult` → marks request `COMPLETED` (all inside one `@Transactional` boundary).

**Request Body (`Content-Type: application/json`):**
```json
{
  "symbol": "AAPL",
  "engineType": "HEAP",
  "optionType": "CALL",
  "spotPrice": 100.0,
  "strikePrice": 100.0,
  "timeToMaturityYears": 1.0,
  "riskFreeRate": 0.05,
  "volatility": 0.20,
  "dividendYield": 0.0
}
```

**Response (`201 Created`):**
- Header: `Location: http://localhost:8080/api/pricing/history/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa`
```json
{
  "requestId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
  "resultId": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
  "instrumentId": "cccccccc-cccc-cccc-cccc-cccccccccccc",
  "symbol": "AAPL",
  "engineType": "HEAP",
  "optionType": "CALL",
  "status": "COMPLETED",
  "spotPrice": 100.0,
  "strikePrice": 100.0,
  "timeToMaturityYears": 1.0,
  "riskFreeRate": 0.05,
  "volatility": 0.2,
  "dividendYield": 0.0,
  "computedPrice": 10.450583572185565,
  "d1": 0.35,
  "d2": 0.15,
  "expired": false,
  "computeDurationNs": 14200,
  "requestedAt": "2026-12-26T11:30:00Z",
  "calculatedAt": "2026-12-26T11:30:00Z"
}
```

### 4.2 Get Pricing History — `GET /api/pricing/history`
Optional query params: `?instrumentId=<uuid>&status=COMPLETED&page=0&size=20&sort=requestedAt,desc`

**Response (`200 OK`):** Paginated `Page<PricingWorkflowResponse>` joining each `PricingRequest` with its `PricingResult`.

### 4.3 Get Single History Entry — `GET /api/pricing/history/{requestId}`
Example: `GET http://localhost:8080/api/pricing/history/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa`

**Response (`200 OK`):** Single `PricingWorkflowResponse` JSON object (`404 Not Found` if missing).
