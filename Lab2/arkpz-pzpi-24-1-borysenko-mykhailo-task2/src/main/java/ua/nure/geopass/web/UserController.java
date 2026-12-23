package ua.nure.geopass.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.service.*;

/** Administration of user roles. */
@Tag(name = "Users", description = "User administration (ADMIN only)")
@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class UserController {
    private final UserService users;

    @Operation(summary = "List users")
    @GetMapping
    public List<UserResponse> list() {
        return users.list();
    }

    @Operation(summary = "Change the role of a user",
            description = "An administrator cannot change their own role.")
    @ApiResponse(responseCode = "409", description = "Attempt to change the caller's own role")
    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@PathVariable UUID id, @Valid @RequestBody RoleRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return users.changeRole(id, request.role(), UUID.fromString(jwt.getSubject()));
    }
}
