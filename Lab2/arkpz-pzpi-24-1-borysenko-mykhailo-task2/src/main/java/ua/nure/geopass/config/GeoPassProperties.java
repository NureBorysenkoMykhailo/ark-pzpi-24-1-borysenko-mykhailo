package ua.nure.geopass.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Application settings bound from the {@code geopass.*} properties.
 * The application fails fast at startup if a value is missing or invalid.
 */
@Validated
@ConfigurationProperties("geopass")
public record GeoPassProperties(@Valid @NotNull Jwt jwt, @Valid @NotNull Admin admin) {

    /** Settings of access tokens. */
    public record Jwt(@NotBlank @Size(min = 32) String secret, @NotNull Duration lifetime) { }

    /** Credentials of the initial administrator. */
    public record Admin(@NotBlank @Email String email, @NotBlank @Size(min = 10) String password) { }
}
