package ua.nure.geopass.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ua.nure.geopass.dto.AdministrationDtos.*;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.service.*;

@Tag(name = "Administration", description = "ADMIN-only audit, settings, archives, backups, and certificate inventory")
@RestController
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "bearer")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {
    private final AuditService audit;
    private final SystemSettingsService settings;
    private final DataArchiveService archives;
    private final CertificateManagementService certificates;

    @Operation(summary = "List audit events")
    @GetMapping("/audit")
    public PagedModel<AuditLogResponse> audit(@ParameterObject @PageableDefault(size = 50) Pageable page) {
        return new PagedModel<>(audit.list(page));
    }

    @Operation(summary = "Read system settings")
    @GetMapping("/settings")
    public SystemSettingsResponse settings() { return settings.get(); }

    @Operation(summary = "Update default batch loss tolerance or storage violation duration")
    @PutMapping("/settings")
    public SystemSettingsResponse updateSettings(@Valid @RequestBody SystemSettingsRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return settings.update(request, actorId(jwt));
    }

    @Operation(summary = "Export all non-secret data and settings as JSON or CSV")
    @ApiResponse(responseCode = "400", description = "Unsupported export format")
    @GetMapping("/exports")
    public ResponseEntity<String> export(@RequestParam(defaultValue = "json") String format) {
        return switch (format.toLowerCase(java.util.Locale.ROOT)) {
            case "json" -> ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=geopass-export.json")
                    .body(archives.exportJson());
            case "csv" -> ResponseEntity.ok().contentType(new MediaType("text", "csv"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=geopass-export.csv")
                    .body(archives.exportCsv());
            default -> throw ApiException.badRequest("error.archiveFormat");
        };
    }

    @Operation(summary = "Validate and transactionally import a JSON or CSV archive")
    @ApiResponse(responseCode = "400", description = "Invalid archive")
    @PostMapping(value = "/imports", consumes = {"application/json", "text/csv"})
    public DataArchiveService.RestoreResult importArchive(@RequestParam(defaultValue = "json") String format,
            @RequestParam boolean confirmed, @RequestBody String payload, @AuthenticationPrincipal Jwt jwt) {
        if (payload.length() > 50_000_000) throw ApiException.badRequest("error.archiveTooLarge");
        return switch (format.toLowerCase(java.util.Locale.ROOT)) {
            case "json" -> archives.importJson(payload, confirmed, actorId(jwt));
            case "csv" -> archives.importCsv(payload, confirmed, actorId(jwt));
            default -> throw ApiException.badRequest("error.archiveFormat");
        };
    }

    @Operation(summary = "Create a persisted non-secret backup")
    @PostMapping("/backups")
    @ResponseStatus(HttpStatus.CREATED)
    public DataArchiveService.BackupResponse createBackup(@AuthenticationPrincipal Jwt jwt) {
        return archives.createBackup(actorId(jwt));
    }

    @Operation(summary = "List backups without returning archive contents")
    @GetMapping("/backups")
    public java.util.List<DataArchiveService.BackupResponse> backups() { return archives.backups(); }

    @Operation(summary = "Restore a backup; confirmation must be explicitly true")
    @ApiResponse(responseCode = "400", description = "Explicit confirmation required")
    @PostMapping("/backups/{id}/restore")
    public DataArchiveService.RestoreResult restoreBackup(@PathVariable UUID id,
            @Valid @RequestBody RestoreConfirmation confirmation, @AuthenticationPrincipal Jwt jwt) {
        return archives.restoreBackup(id, confirmation.confirmed(), actorId(jwt));
    }

    @Operation(summary = "List registered public certificates without returning PEM bodies")
    @GetMapping("/certificates")
    public java.util.List<CertificateResponse> certificates() { return certificates.list(); }

    @Operation(summary = "Register an X.509 server or device certificate; private keys are rejected")
    @PostMapping("/certificates")
    @ResponseStatus(HttpStatus.CREATED)
    public CertificateResponse registerCertificate(@Valid @RequestBody CertificateRegistrationRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return certificates.register(request, actorId(jwt));
    }

    @Operation(summary = "Revoke a registered certificate")
    @PostMapping("/certificates/{id}/revoke")
    public CertificateResponse revokeCertificate(@PathVariable UUID id) { return certificates.revoke(id); }

    private static UUID actorId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}

