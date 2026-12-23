package ua.nure.geopass.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.MoistureRecord;
import ua.nure.geopass.dto.MoistureRequest;
import ua.nure.geopass.dto.MoistureResponse;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.AppUserRepository;
import ua.nure.geopass.repository.MoistureRecordRepository;
import ua.nure.geopass.repository.SampleRepository;

@Service
@RequiredArgsConstructor
@Transactional
public class MoistureService {
    private final SampleRepository samples;
    private final AppUserRepository users;
    private final MoistureRecordRepository records;

    public MoistureResponse record(UUID sampleId, MoistureRequest request, UUID curatorId) {
        BusinessCalculations.validateMassPair(request.wetMassG(), request.dryMassG());
        var sample = samples.findById(sampleId).orElseThrow(ApiException::notFound);
        var record = new MoistureRecord();
        record.setId(UUID.randomUUID());
        record.setSample(sample);
        record.setWetMassG(request.wetMassG());
        record.setDryMassG(request.dryMassG());
        record.setMoisturePct(BusinessCalculations.moisturePercent(
                request.wetMassG(), request.dryMassG()));
        record.setRecordedBy(users.getReferenceById(curatorId));
        record.setRecordedAt(Instant.now());
        return toResponse(records.save(record));
    }

    public BigDecimal calculateDryMass(BigDecimal wetMassG, BigDecimal moisturePct) {
        return BusinessCalculations.dryMassFromMoisture(wetMassG, moisturePct);
    }

    @Transactional(readOnly = true)
    public List<MoistureResponse> history(UUID sampleId) {
        if (!samples.existsById(sampleId)) {
            throw ApiException.notFound();
        }
        return records.findBySampleIdOrderByRecordedAtDesc(sampleId).stream()
                .map(MoistureService::toResponse).toList();
    }

    private static MoistureResponse toResponse(MoistureRecord record) {
        return new MoistureResponse(record.getId(), record.getSample().getId(), record.getWetMassG(),
                record.getDryMassG(), record.getMoisturePct(), record.getRecordedBy().getId(),
                record.getRecordedAt());
    }
}

