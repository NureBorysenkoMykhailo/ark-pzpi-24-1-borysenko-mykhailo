package ua.nure.geopass.service;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.Role;
import ua.nure.geopass.dto.UserResponse;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.AppUserRepository;

/** Administration of user accounts. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private final AppUserRepository users;

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findAll().stream().map(UserResponse::from).toList();
    }

    /** Changes the role of a user. An administrator cannot change their own role. */
    public UserResponse changeRole(UUID id, Role role, UUID actorId) {
        if (id.equals(actorId)) {
            throw ApiException.conflict("error.ownRole");
        }
        var user = users.findById(id).orElseThrow(ApiException::notFound);
        user.setRole(role);
        log.info("Role changed: user={}, role={}, by={}", id, role, actorId);
        return UserResponse.from(user);
    }
}
