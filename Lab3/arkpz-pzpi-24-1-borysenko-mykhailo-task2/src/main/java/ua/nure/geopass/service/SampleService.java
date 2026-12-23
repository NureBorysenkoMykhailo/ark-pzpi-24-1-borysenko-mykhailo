package ua.nure.geopass.service;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.*;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.*;

/** Sample passports, their life-cycle states and the operation journal. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SampleService {
    private final SampleRepository samples;
    private final BatchRepository batches;
    private final SampleTypeRepository types;
    private final SampleOperationRepository operations;
    private final MeasurementRepository measurements;
    private final AppUserRepository users;
    private final MeterRegistry metrics;

    /** Searches samples by a text in the code or name, by state and by batch. */
    @Transactional(readOnly = true)
    public Page<SampleResponse> search(String text, SampleState state, UUID batchId, Pageable page) {
        return samples.findAll(filter(text, state, batchId), page).map(SampleResponse::from);
    }

    @Transactional(readOnly = true)
    public SampleResponse get(UUID id) {
        return SampleResponse.from(find(id));
    }

    public SampleResponse create(SampleRequest request, UUID userId) {
        var sample = new Sample();
        sample.setCode(request.code());
        sample.setName(request.name());
        sample.setDescription(request.description());
        sample.setBatch(batches.findById(request.batchId()).orElseThrow(ApiException::notFound));
        sample.setSampleType(types.findById(request.sampleTypeId())
                .orElseThrow(ApiException::notFound));
        samples.saveAndFlush(sample);
        record(sample, userId, OperationType.REGISTER, null);
        log.info("Sample registered: id={}, code={}", sample.getId(), sample.getCode());
        return SampleResponse.from(sample);
    }

    public SampleResponse update(UUID id, SampleUpdateRequest request, UUID userId) {
        Sample sample = find(id);
        // The client must send the version it edited; otherwise it would overwrite newer changes.
        if (!Objects.equals(sample.getVersion(), request.version())) {
            throw new OptimisticLockingFailureException("Stale version of sample " + id);
        }
        sample.setName(request.name());
        sample.setDescription(request.description());
        record(sample, userId, OperationType.UPDATE, null);
        samples.flush();
        return SampleResponse.from(sample);
    }

    /** Attaches an NFC tag or QR code to the sample and moves it to MARKED. */
    public SampleResponse assignTag(UUID id, String tagCode, UUID userId) {
        Sample sample = find(id);
        transition(sample, SampleState.MARKED);
        sample.setTagCode(tagCode);
        record(sample, userId, OperationType.MARK, tagCode);
        samples.flush();
        return SampleResponse.from(sample);
    }

    /** Applies a manual operation: moves the sample to storage or writes it off. */
    public SampleResponse apply(UUID id, OperationRequest request, UUID userId) {
        SampleState target = switch (request.type()) {
            case STORE -> SampleState.STORED;
            case WRITE_OFF -> SampleState.WRITTEN_OFF;
            default -> throw ApiException.badRequest("error.operationNotAllowed");
        };
        Sample sample = find(id);
        transition(sample, target);
        record(sample, userId, request.type(), request.note());
        samples.flush();
        return SampleResponse.from(sample);
    }

    @Transactional(readOnly = true)
    public List<OperationResponse> history(UUID id) {
        requireExists(id);
        return operations.findBySampleIdOrderByPerformedAt(id).stream()
                .map(OperationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MeasurementResponse> measurements(UUID id) {
        requireExists(id);
        return measurements.findTop100BySampleIdOrderByMeasuredAtDesc(id).stream()
                .map(MeasurementResponse::from).toList();
    }

    private Sample find(UUID id) {
        return samples.findById(id).orElseThrow(ApiException::notFound);
    }

    private void requireExists(UUID id) {
        if (!samples.existsById(id)) {
            throw ApiException.notFound();
        }
    }

    private void transition(Sample sample, SampleState target) {
        SampleState from = sample.getState();
        sample.moveTo(target);
        metrics.counter("geopass.samples.transitions", "to", target.name()).increment();
        log.info("Sample {} moved {} -> {}", sample.getId(), from, target);
    }

    private void record(Sample sample, UUID userId, OperationType type, String note) {
        var operation = new SampleOperation();
        operation.setSample(sample);
        operation.setUser(users.getReferenceById(userId));
        operation.setType(type);
        operation.setNote(note);
        operations.save(operation);
    }

    private Specification<Sample> filter(String text, SampleState state, UUID batchId) {
        return (root, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (text != null && !text.isBlank()) {
                String pattern = "%" + escapeLike(text.toLowerCase()) + "%";
                conditions.add(builder.or(
                        builder.like(builder.lower(root.get("code")), pattern, '\\'),
                        builder.like(builder.lower(root.get("name")), pattern, '\\')));
            }
            if (state != null) {
                conditions.add(builder.equal(root.get("state"), state));
            }
            if (batchId != null) {
                conditions.add(builder.equal(root.get("batch").get("id"), batchId));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }

    /** Escapes LIKE wildcards so that user input is matched literally. */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
