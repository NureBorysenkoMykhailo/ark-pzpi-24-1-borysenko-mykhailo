package ua.nure.geopass.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.dto.AdministrationDtos.AuditLogResponse;
import ua.nure.geopass.repository.AuditLogRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditService {
    private final AuditLogRepository auditLogs;

    public Page<AuditLogResponse> list(Pageable page) {
        return auditLogs.findAll(page).map(AuditLogResponse::from);
    }
}

