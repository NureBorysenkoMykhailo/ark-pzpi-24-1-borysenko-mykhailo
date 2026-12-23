package ua.nure.geopass.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Public data of a user. */
public record UserResponse(UUID id, String email, String displayName, Role role) {
    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
    }
}
