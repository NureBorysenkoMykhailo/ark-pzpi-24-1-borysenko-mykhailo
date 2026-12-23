package ua.nure.geopass.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ua.nure.geopass.config.GeoPassProperties;
import ua.nure.geopass.domain.Role;
import ua.nure.geopass.repository.AppUserRepository;

/** Creates the first administrator at startup if it does not exist yet. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final AppUserRepository users;
    private final AuthService auth;
    private final GeoPassProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        GeoPassProperties.Admin admin = properties.admin();
        if (users.existsByEmailIgnoreCase(admin.email())) {
            return;
        }
        auth.create(admin.email(), admin.password(), "Administrator", Role.ADMIN);
        log.info("Initial administrator created");
    }
}
