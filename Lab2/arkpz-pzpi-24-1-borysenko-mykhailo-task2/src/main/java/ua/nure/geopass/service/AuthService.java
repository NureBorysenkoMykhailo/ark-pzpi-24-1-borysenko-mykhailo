package ua.nure.geopass.service;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.config.GeoPassProperties;
import ua.nure.geopass.domain.AppUser;
import ua.nure.geopass.domain.Role;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.AppUserRepository;
import ua.nure.geopass.security.SecurityConfig;

/** Registration, sign-in and issuing of access tokens. */
@Slf4j
@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    private final GeoPassProperties properties;
    private final MeterRegistry metrics;
    /** Hash checked when the email is unknown, so both failures take the same time. */
    private final String dummyHash;

    public AuthService(AppUserRepository users, PasswordEncoder encoder, JwtEncoder jwtEncoder,
            GeoPassProperties properties, MeterRegistry metrics) {
        this.users = users;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
        this.metrics = metrics;
        this.dummyHash = encoder.encode("timing-equalizer");
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw ApiException.conflict("error.emailTaken");
        }
        AppUser user = create(request.email(), request.password(), request.displayName(), Role.VIEWER);
        return UserResponse.from(user);
    }

    /** Creates a user with the given role. The password is stored only as an Argon2id hash. */
    @Transactional
    public AppUser create(String email, String password, String displayName, Role role) {
        var user = new AppUser();
        user.setEmail(email.toLowerCase());
        user.setPasswordHash(encoder.encode(password));
        user.setDisplayName(displayName);
        user.setRole(role);
        AppUser saved = users.save(user);
        log.info("User created: id={}, role={}", saved.getId(), role);
        return saved;
    }

    // Not transactional on purpose: password hashing is slow and must not hold a database connection.
    public TokenResponse login(LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(request.email()).orElse(null);
        boolean valid = encoder.matches(request.password(),
                user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !valid) {
            // The email is not logged: it is personal data and may be a typo of another account.
            log.warn("Sign-in failed");
            metrics.counter("geopass.auth.logins", "result", "failure").increment();
            throw ApiException.unauthorized("error.credentials");
        }
        metrics.counter("geopass.auth.logins", "result", "success").increment();
        log.info("User signed in: id={}", user.getId());
        return issueToken(user);
    }

    private TokenResponse issueToken(AppUser user) {
        Instant now = Instant.now();
        Instant expires = now.plus(properties.jwt().lifetime());
        var claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER)
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiresAt(expires)
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, expires);
    }
}
