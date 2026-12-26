package com.panamamatrix.pricing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class NormalDistributionTest {

    @Test
    void pdfMatchesStandardNormalValues() {
        double expectedPeak = 1.0 / Math.sqrt(2.0 * Math.PI);
        assertThat(NormalDistribution.probabilityDensity(0.0)).isCloseTo(expectedPeak, within(1e-14));
        assertThat(NormalDistribution.probabilityDensity(1.0))
                .isCloseTo(NormalDistribution.probabilityDensity(-1.0), within(1e-14));
        assertThat(NormalDistribution.probabilityDensity(Double.POSITIVE_INFINITY)).isZero();
    }

    @Test
    void cdfMatchesKnownReferenceValues() {
        assertThat(NormalDistribution.cumulativeDistribution(0.0)).isCloseTo(0.5, within(1e-13));
        assertThat(NormalDistribution.cumulativeDistribution(1.0))
                .isCloseTo(0.8413447460685429, within(1e-12));
        assertThat(NormalDistribution.cumulativeDistribution(1.96))
                .isCloseTo(0.9750021048517795, within(1e-12));
        assertThat(NormalDistribution.cumulativeDistribution(-1.96))
                .isCloseTo(0.0249978951482204, within(1e-12));
        assertThat(NormalDistribution.cumulativeDistribution(2.5758293))
                .isCloseTo(0.995, within(1e-6));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.1, 1.0, 2.5, 4.0, 4.5, 6.0, 10.0})
    void cdfSatisfiesSymmetryAcrossBothNumericalBranches(double z) {
        double sum = NormalDistribution.cumulativeDistribution(z)
                + NormalDistribution.cumulativeDistribution(-z);
        assertThat(sum).isCloseTo(1.0, within(1e-12));
    }

    @Test
    void cdfIsStrictlyNonDecreasingAndBoundedInUnitInterval() {
        double previous = 0.0;
        for (double z = -8.0; z <= 8.0; z += 0.5) {
            double value = NormalDistribution.cumulativeDistribution(z);
            assertThat(value).isBetween(0.0, 1.0);
            assertThat(value).isGreaterThanOrEqualTo(previous);
            previous = value;
        }
    }

    @Test
    void cdfHandlesInfinitiesAndRejectsNaN() {
        assertThat(NormalDistribution.cumulativeDistribution(Double.POSITIVE_INFINITY)).isEqualTo(1.0);
        assertThat(NormalDistribution.cumulativeDistribution(Double.NEGATIVE_INFINITY)).isZero();

        assertThatThrownBy(() -> NormalDistribution.cumulativeDistribution(Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NormalDistribution.probabilityDensity(Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
