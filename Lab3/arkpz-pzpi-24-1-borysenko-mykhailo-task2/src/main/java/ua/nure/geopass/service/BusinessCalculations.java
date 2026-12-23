package ua.nure.geopass.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import ua.nure.geopass.error.ApiException;

/** Pure decimal calculations for mass balance and moisture. */
public final class BusinessCalculations {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final int SCALE = 4;

    private BusinessCalculations() { }

    public static BigDecimal moisturePercent(BigDecimal wetMassG, BigDecimal dryMassG) {
        validateMassPair(wetMassG, dryMassG);
        return wetMassG.subtract(dryMassG).multiply(ONE_HUNDRED)
                .divide(wetMassG, SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal dryMassFromMoisture(BigDecimal wetMassG, BigDecimal moisturePct) {
        if (wetMassG == null || wetMassG.signum() <= 0 || moisturePct == null
                || moisturePct.signum() < 0 || moisturePct.compareTo(ONE_HUNDRED) > 0) {
            throw ApiException.badRequest("error.massInput");
        }
        return wetMassG.multiply(BigDecimal.ONE.subtract(
                moisturePct.divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static void validateMassPair(BigDecimal wetMassG, BigDecimal dryMassG) {
        if (wetMassG == null || dryMassG == null || wetMassG.signum() <= 0
                || dryMassG.signum() < 0 || dryMassG.compareTo(wetMassG) > 0) {
            throw ApiException.badRequest("error.massInput");
        }
    }

    public static BigDecimal batchDelta(BigDecimal initialMassG, BigDecimal measuredMassG) {
        return initialMassG.subtract(measuredMassG);
    }

    public static BigDecimal allowedBatchDelta(BigDecimal initialMassG, BigDecimal lossTolerance) {
        return initialMassG.multiply(lossTolerance);
    }

    public static boolean withinTolerance(BigDecimal deltaG, BigDecimal allowedDeltaG) {
        return deltaG.abs().compareTo(allowedDeltaG) <= 0;
    }

    public static BigDecimal absoluteDifference(BigDecimal first, BigDecimal second) {
        return first == null || second == null ? null : first.subtract(second).abs();
    }
}

