package ua.nure.geopass.service;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.*;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.*;

/** Reference data: places of origin, sample types and batches. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CatalogService {
    private final OriginPlaceRepository places;
    private final SampleTypeRepository types;
    private final BatchRepository batches;
    private final SystemSettingsService settings;

    @Transactional(readOnly = true)
    public List<PlaceDto> places() {
        return places.findAll(Sort.by("name")).stream().map(PlaceDto::from).toList();
    }

    public PlaceDto createPlace(PlaceDto request) {
        var place = new OriginPlace();
        place.setName(request.name());
        place.setLatitude(request.latitude());
        place.setLongitude(request.longitude());
        places.save(place);
        log.info("Origin place created: id={}", place.getId());
        return PlaceDto.from(place);
    }

    @Transactional(readOnly = true)
    public List<SampleTypeDto> types() {
        return types.findAll(Sort.by("name")).stream().map(SampleTypeDto::from).toList();
    }

    public SampleTypeDto createType(SampleTypeDto request) {
        var type = new SampleType();
        type.setName(request.name());
        type.setMinTemperature(request.minTemperature());
        type.setMaxTemperature(request.maxTemperature());
        type.setMinHumidity(request.minHumidity());
        type.setMaxHumidity(request.maxHumidity());
        types.save(type);
        log.info("Sample type created: id={}", type.getId());
        return SampleTypeDto.from(type);
    }

    @Transactional(readOnly = true)
    public List<BatchDto> batches() {
        return batches.findAll(Sort.by("code")).stream().map(BatchDto::from).toList();
    }

    @Transactional(readOnly = true)
    public BatchDto batch(UUID id) {
        return batches.findById(id).map(BatchDto::from).orElseThrow(ApiException::notFound);
    }

    public BatchDto createBatch(BatchDto request) {
        var batch = new Batch();
        batch.setCode(request.code());
        batch.setOriginPlace(places.findById(request.originPlaceId())
                .orElseThrow(ApiException::notFound));
        batch.setInitialMassG(request.initialMassG());
        batch.setLossTolerance(request.lossTolerance() == null
                ? settings.defaultLossTolerance() : request.lossTolerance());
        batch.setCollectedOn(request.collectedOn());
        batches.save(batch);
        log.info("Batch created: id={}", batch.getId());
        return BatchDto.from(batch);
    }
}
