package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** A place where samples were collected. */
@Entity
@Table(name = "origin_place")
@Getter
@Setter
public class OriginPlace {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String name;
    private Double latitude;
    private Double longitude;
}
