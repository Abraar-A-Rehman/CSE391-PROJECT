package com.clientapp.dto;

import com.clientapp.entity.Role;
import com.clientapp.entity.User;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class UserDtos {

    private UserDtos() {
    }

    /** clientId is only set for CLIENT (portal) users. */
    public record UserResponse(Long id, String email, String fullName, Role role, boolean enabled, Instant createdAt,
                               Long clientId) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.isEnabled(),
                    u.getCreatedAt(), u.getClientId());
        }
    }

    public record ChangeRoleRequest(@NotNull Role role) { }

    public record ChangeStatusRequest(@NotNull Boolean enabled) { }
}
