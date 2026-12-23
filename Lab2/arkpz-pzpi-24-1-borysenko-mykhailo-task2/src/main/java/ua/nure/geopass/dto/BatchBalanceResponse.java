package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Batch mass balance calculated using each sample's latest measurement")
public record BatchBalanceResponse(UUID batchId, boolean complete, long measuredSamples,
        long unmeasuredSamples, BigDecimal initialMassG, BigDecimal measuredMassG,
        BigDecimal deltaG, BigDecimal allowedDeltaG, boolean discrepancy,
        String explanation, Instant explanationRecordedAt) { }

