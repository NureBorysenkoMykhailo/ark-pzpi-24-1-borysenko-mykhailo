package ua.nure.geopass.dto;

import jakarta.validation.constraints.*;
import ua.nure.geopass.domain.*;

/** New role of a user. */
public record RoleRequest(@NotNull Role role) { }
