package ua.nure.geopass;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Entry point of the GeoPass server. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class GeoPassApplication {
    public static void main(String[] args) {
        SpringApplication.run(GeoPassApplication.class, args);
    }
}
