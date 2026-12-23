package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "data_backup")
@Getter
@Setter
public class DataBackup {
    @Id
    private UUID id;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "archive_json", nullable = false, columnDefinition = "text")
    private String archiveJson;
}

