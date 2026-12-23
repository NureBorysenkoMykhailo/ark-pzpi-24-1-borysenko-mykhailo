package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "audit_log")
@Getter
@Setter
public class AuditLog {
    @Id
    private UUID id;
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(name = "actor_role", length = 20)
    private String actorRole;
    @Column(nullable = false, length = 16)
    private String action;
    @Column(name = "resource_path", nullable = false, length = 512)
    private String resourcePath;
    @Column(name = "http_status", nullable = false)
    private int httpStatus;
    @Column(name = "request_id", length = 64)
    private String requestId;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
}

