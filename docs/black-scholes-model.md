# Black-Scholes-Merton Pricing Model Specification

> **Assumption (Confirm With Mentor):** European Call and Put option pricing under the **Black-Scholes-Merton (BSM)** model is used as the initial quantitative demonstrator for PanamaMatrix.

## 1. Inputs
| Symbol | Parameter | Java Field | Validation Rule |
| :---: | :--- | :--- | :--- |
| $S$ | Spot price of underlying asset | `spotPrice` | Finite, $S > 0$ |
| $K$ | Strike (exercise) price | `strikePrice` | Finite, $K > 0$ |
| $r$ | Annualized continuously compounded risk-free rate | `riskFreeRate` | Finite (negative rates allowed) |
| $\sigma$ | Annualized volatility | `volatility` | Finite, $0 < \sigma \le 10.0$ |
| $T$ | Time to expiry in years | `timeToMaturityYears` | Finite, $T \ge 0$ (`0.0` = expired at maturity) |
| $q$ | Annualized continuous dividend yield (optional) | `dividendYield` | Finite (defaults to `0.0`) |

## 2. Formulas

### Active Options ($T > 0$)
$$d_1 = \frac{\ln(S / K) + (r - q + \tfrac{1}{2}\sigma^2)T}{\sigma\sqrt{T}}, \qquad d_2 = d_1 - \sigma\sqrt{T}$$

- **European Call:**
  $$C = S e^{-qT} N(d_1) - K e^{-rT} N(d_2)$$
- **European Put:**
  $$P = K e^{-rT} N(-d_2) - S e^{-qT} N(-d_1)$$

### Expired Options at Maturity ($T = 0$)
Division by $\sigma\sqrt{0}$ is avoided by returning the exact intrinsic payoff (`expired = true`, `d1 = d2 = NaN`):
- **Call:** $C = \max(S - K, 0)$
- **Put:** $P = \max(K - S, 0)$

*(In REST JSON responses, `NaN` is serialized as `null` for valid RFC 8259 JSON.)*

### Standard Normal CDF $N(z)$
Implemented in `NormalDistribution.java` with **no external math library** and **no hardcoded price tables**:
- $|z| \le 4.0$: **Marsaglia's positive-term Taylor series**
  $$N(z) = \frac{1}{2} + \phi(z) \sum_{n=0}^{\infty} \frac{z^{2n+1}}{(2n+1)!!}, \quad \phi(z) = \frac{1}{\sqrt{2\pi}} e^{-z^2/2}$$
  *(All terms share the same sign, preventing catastrophic cancellation.)*
- $|z| > 4.0$: **Laplace's continued fraction** for Mills' ratio $Q(x) / \phi(x)$ via modified Lentz's algorithm, preserving tail accuracy.

## 3. Exact Mathematical Invariants Checked in Tests
1. **Put-Call Parity:** $C - P = S e^{-qT} - K e^{-rT}$ (holds for both $T > 0$ and $T = 0$).
2. **Non-Negativity:** $C \ge 0$, $P \ge 0$ (tiny floating-point rounding dust clamped via `Math.max(0.0, raw)`).
3. **Intrinsic Lower Bound:** For $q = 0, r \ge 0$, $C \ge \max(S - K e^{-rT}, 0)$ and $P \ge \max(K e^{-rT} - S, 0)$.
4. **Monotonicity:** Increasing $S$ increases Call / decreases Put; increasing $\sigma$ increases both Call and Put (positive Vega).
5. **Known Textbook Values:** John Hull (*Options, Futures, and Other Derivatives*), ATM 1-year benchmark.

## 4. Classical Model Assumptions
- Options are **European** (exercisable only at maturity $T$).
- Underlying price follows Geometric Brownian Motion with **constant** $\sigma$ and **constant** $r$.
- Log-returns are normally distributed; no jumps or fat tails.
- Markets are frictionless (no transaction costs, taxes, or bid-ask spreads; continuous trading; unlimited borrowing/lending at $r$).

## 5. Separation of Concerns
| Class | Responsibility |
| :--- | :--- |
| `NormalDistribution` | Pure standard normal PDF/CDF math |
| `BlackScholesMath` | Pure Black-Scholes-Merton pricing formulas & zero-expiry payoff |
| `PricingInputValidator` | Domain/business validation rules throwing `InvalidOptionException` |
| `PricingOutput` | Immutable result record (`price`, `d1`, `d2`, `expired`) |
| `PricingService` | Application orchestration, timing, and DTO mapping |
