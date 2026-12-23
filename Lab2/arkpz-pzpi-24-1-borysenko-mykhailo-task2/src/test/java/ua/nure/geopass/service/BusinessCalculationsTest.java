package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import ua.nure.geopass.error.ApiException;

class BusinessCalculationsTest {
    @Test
    void moistureIsCalculatedAtFourDecimalPlaces() {
        assertEquals(new BigDecimal("20.0000"), BusinessCalculations.moisturePercent(
                new BigDecimal("100"), new BigDecimal("80")));
    }

    @Test
    void moistureAcceptsZeroDryMassAndEqualWetDryMass() {
        assertEquals(new BigDecimal("100.0000"), BusinessCalculations.moisturePercent(
                new BigDecimal("10"), BigDecimal.ZERO));
        assertEquals(new BigDecimal("0.0000"), BusinessCalculations.moisturePercent(
                new BigDecimal("10"), new BigDecimal("10")));
    }

    @Test
    void moistureRejectsZeroOrNegativeWetMassNegativeDryMassAndDryGreaterThanWet() {
        assertThrows(ApiException.class, () -> BusinessCalculations.moisturePercent(
                BigDecimal.ZERO, BigDecimal.ZERO));
        assertThrows(ApiException.class, () -> BusinessCalculations.moisturePercent(
                new BigDecimal("-1"), BigDecimal.ZERO));
        assertThrows(ApiException.class, () -> BusinessCalculations.moisturePercent(
                BigDecimal.ONE, new BigDecimal("-0.01")));
        assertThrows(ApiException.class, () -> BusinessCalculations.moisturePercent(
                BigDecimal.ONE, new BigDecimal("1.01")));
    }

    @Test
    void derivesDryMassAndHandlesMoistureBoundaries() {
        assertEquals(new BigDecimal("80.00"), BusinessCalculations.dryMassFromMoisture(
                new BigDecimal("100"), new BigDecimal("20")));
        assertEquals(new BigDecimal("0.00"), BusinessCalculations.dryMassFromMoisture(
                new BigDecimal("5"), new BigDecimal("100")));
        assertEquals(new BigDecimal("5.00"), BusinessCalculations.dryMassFromMoisture(
                new BigDecimal("5"), BigDecimal.ZERO));
        assertThrows(ApiException.class, () -> BusinessCalculations.dryMassFromMoisture(
                BigDecimal.ZERO, BigDecimal.ZERO));
        assertThrows(ApiException.class, () -> BusinessCalculations.dryMassFromMoisture(
                BigDecimal.ONE, new BigDecimal("100.01")));
    }

    @Test
    void batchToleranceUsesFractionAndIncludesExactBoundary() {
        BigDecimal initial = new BigDecimal("1000");
        BigDecimal tolerance = new BigDecimal("0.01");
        BigDecimal allowed = BusinessCalculations.allowedBatchDelta(initial, tolerance);
        assertEquals(new BigDecimal("10.00"), allowed);
        assertTrue(BusinessCalculations.withinTolerance(new BigDecimal("10.00"), allowed));
        assertTrue(BusinessCalculations.withinTolerance(new BigDecimal("-10.00"), allowed));
        assertFalse(BusinessCalculations.withinTolerance(new BigDecimal("10.01"), allowed));
        assertFalse(BusinessCalculations.withinTolerance(new BigDecimal("-10.01"), allowed));
    }

    @Test
    void balanceDeltaAndComparisonHandleLossGainAndMissingData() {
        assertEquals(new BigDecimal("100"), BusinessCalculations.batchDelta(
                new BigDecimal("1000"), new BigDecimal("900")));
        assertEquals(new BigDecimal("-25"), BusinessCalculations.batchDelta(
                new BigDecimal("1000"), new BigDecimal("1025")));
        assertEquals(new BigDecimal("5"), BusinessCalculations.absoluteDifference(
                new BigDecimal("10"), new BigDecimal("5")));
        assertNull(BusinessCalculations.absoluteDifference(null, BigDecimal.ONE));
    }
}

