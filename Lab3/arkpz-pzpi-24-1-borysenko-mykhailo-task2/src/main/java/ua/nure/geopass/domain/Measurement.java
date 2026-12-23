package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** A single measurement sent by a device. */
@Entity
@Table(name = "measurement")
@Getter
@Setter
public class Measurement {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID packetId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Device device;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Sample sample;
    @Column(name = "mass_g")
    private BigDecimal massG;
    @Column(name = "temperature_c")
    private BigDecimal temperatureC;
    private BigDecimal humidityPct;
    private Instant measuredAt;
    private Instant receivedAt = Instant.now();
}
