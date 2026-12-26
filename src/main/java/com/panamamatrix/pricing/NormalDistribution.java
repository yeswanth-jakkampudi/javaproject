package com.panamamatrix.pricing;

/**
 * Pure mathematical utilities for the standard normal distribution
 * {@code N(0, 1)}.
 *
 * <p>Contains zero Spring, persistence, or business-logic dependencies so it
 * can be reused by Black-Scholes pricing, Greeks calculations, and future
 * off-heap or Monte Carlo components.
 *
 * <h2>Mathematical Definitions</h2>
 * <ul>
 *   <li>Probability Density Function (PDF):
 *       {@code phi(z) = (1 / sqrt(2 * pi)) * exp(-z^2 / 2)}</li>
 *   <li>Cumulative Distribution Function (CDF):
 *       {@code Phi(z) = P(Z <= z) = integral from -infinity to z of phi(t) dt}</li>
 * </ul>
 *
 * <h2>Numerical Algorithm</h2>
 * <ul>
 *   <li>For {@code |z| <= 4.0}: Marsaglia's positive-term Taylor series
 *       {@code 0.5 + phi(z) * sum(z^(2n+1) / (2n+1)!!)}. All terms share the
 *       same sign, avoiding catastrophic floating-point cancellation.</li>
 *   <li>For {@code |z| > 4.0}: Laplace's continued fraction for Mills' ratio
 *       {@code Q(x) / phi(x) = 1 / (x + 1 / (x + 2 / (x + 3 / ...)))} evaluated
 *       via modified Lentz's algorithm, preserving extreme-tail precision.</li>
 * </ul>
 */
public final class NormalDistribution {

    private static final double INV_SQRT_2PI = 1.0 / Math.sqrt(2.0 * Math.PI);
    private static final double CONTINUED_FRACTION_THRESHOLD = 4.0;
    private static final double CONTINUED_FRACTION_EPSILON = 1e-15;
    private static final double CONTINUED_FRACTION_TINY = 1e-30;
    private static final double MAX_ABS_Z = 38.0;

    private NormalDistribution() {
        // Utility class
    }

    /**
     * Evaluates the standard normal probability density function {@code phi(z)}.
     *
     * @param z finite standard normal variate (or {@code ±Infinity}, yielding {@code 0.0})
     * @return non-negative probability density at {@code z}
     * @throws IllegalArgumentException if {@code z} is {@code NaN}
     */
    public static double probabilityDensity(double z) {
        if (Double.isNaN(z)) {
            throw new IllegalArgumentException("z must not be NaN");
        }
        return INV_SQRT_2PI * Math.exp(-0.5 * z * z);
    }

    /**
     * Evaluates the standard normal cumulative distribution function {@code Phi(z)}.
     *
     * @param z standard normal variate (handles {@code ±Infinity} gracefully)
     * @return cumulative probability in {@code [0.0, 1.0]}
     * @throws IllegalArgumentException if {@code z} is {@code NaN}
     */
    public static double cumulativeDistribution(double z) {
        if (Double.isNaN(z)) {
            throw new IllegalArgumentException("z must not be NaN");
        }
        if (z >= MAX_ABS_Z) {
            return 1.0;
        }
        if (z <= -MAX_ABS_Z) {
            return 0.0;
        }

        double absZ = Math.abs(z);
        double pdf = probabilityDensity(absZ);

        if (absZ > CONTINUED_FRACTION_THRESHOLD) {
            double upperTail = pdf * continuedFractionMillsRatio(absZ);
            return z >= 0.0 ? 1.0 - upperTail : upperTail;
        }

        double term = absZ;
        double sum = term;
        double zSquared = absZ * absZ;
        for (int i = 1; i < 200; i++) {
            term = term * zSquared / (2 * i + 1);
            double nextSum = sum + term;
            if (nextSum == sum) {
                break;
            }
            sum = nextSum;
        }

        double cdfPositive = 0.5 + pdf * sum;
        return z >= 0.0 ? cdfPositive : 1.0 - cdfPositive;
    }

    /**
     * Evaluates Mills' ratio {@code Q(x) / phi(x)} for {@code x > 0} using
     * Laplace's continued fraction and modified Lentz's algorithm.
     */
    private static double continuedFractionMillsRatio(double x) {
        double f = CONTINUED_FRACTION_TINY;
        double c = f;
        double d = 0.0;

        for (int n = 1; n <= 100; n++) {
            double a = (n == 1) ? 1.0 : (n - 1.0);
            d = x + a * d;
            if (Math.abs(d) < CONTINUED_FRACTION_TINY) {
                d = CONTINUED_FRACTION_TINY;
            }
            c = x + a / c;
            if (Math.abs(c) < CONTINUED_FRACTION_TINY) {
                c = CONTINUED_FRACTION_TINY;
            }
            d = 1.0 / d;
            double delta = c * d;
            f *= delta;

            if (Math.abs(delta - 1.0) < CONTINUED_FRACTION_EPSILON) {
                break;
            }
        }
        return f;
    }
}
