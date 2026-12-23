package ua.nure.geopass.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "system_setting")
@Getter
@Setter
public class SystemSetting {
    @Id
    @Column(name = "setting_key", length = 80)
    private String key;
    @Column(name = "setting_value", nullable = false, length = 256)
    private String value;
    @Column(name = "updated_by")
    private UUID updatedBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}

