package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** An IoT device that sends measurements. */
@Entity
@Table(name = "device")
@Getter
@Setter
public class Device {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String serial;
    private String name;
    /** SHA-256 hash of the device key; the key itself is never stored. */
    private String keyHash;
    private boolean active = true;
}
