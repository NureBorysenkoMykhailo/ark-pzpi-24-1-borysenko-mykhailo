package ua.nure.geopass.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MoistureResponse(UUID id, UUID sampleId, BigDecimal wetMassG,
        BigDecimal dryMassG, BigDecimal moisturePct, UUID recordedBy, Instant recordedAt) { }

