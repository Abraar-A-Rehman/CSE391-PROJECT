package com.clientapp.service;

import com.clientapp.dto.UserDtos.UserResponse;
import com.clientapp.entity.Role;
import com.clientapp.entity.User;
import com.clientapp.exception.BadRequestException;
import com.clientapp.exception.ConflictException;
import com.clientapp.exception.NotFoundException;
import com.clientapp.repository.UserRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import com.clientapp.security.SessionService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin-only user management. @PreAuthorize repeats the URL rule as a second check. */
@Service
@PreAuthorize("hasRole('ADMIN')")
public class UserService {

    private final UserRepository users;
    private final SessionService sessions;

    public UserService(UserRepository users, SessionService sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findAllByFirmIdOrderByFullNameAsc(CurrentUser.firmId()).stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse changeRole(Long userId, Role role) {
        User user = loadOther(userId);
        if (role == Role.CLIENT || user.getRole() == Role.CLIENT) {
            throw new BadRequestException("Client portal logins cannot be changed to or from a staff role.");
        }
        if (user.getRole() == Role.ADMIN && role != Role.ADMIN) {
            requireAnotherAdmin(user);
        }
        user.setRole(role);
        // Sessions hold the role, so end them; the user signs in again with the new role.
        sessions.revokeAll(user.getEmail());
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changeStatus(Long userId, boolean enabled) {
        User user = loadOther(userId);
        if (!enabled && user.getRole() == Role.ADMIN) {
            requireAnotherAdmin(user);
        }
        user.setEnabled(enabled);
        if (!enabled) {
            sessions.revokeAll(user.getEmail());
        }
        return UserResponse.from(user);
    }

    private User loadOther(Long userId) {
        AppUserPrincipal me = CurrentUser.get();
        if (me.getUserId().equals(userId)) {
            throw new BadRequestException("You cannot change your own role or status.");
        }
        return users.findByIdAndFirmId(userId, me.getFirmId())
                .orElseThrow(() -> new NotFoundException("User not found."));
    }

    private void requireAnotherAdmin(User user) {
        long activeAdmins = users.countByFirmIdAndRoleAndEnabledTrue(user.getFirmId(), Role.ADMIN);
        if (activeAdmins <= 1 && user.isEnabled()) {
            throw new ConflictException("A firm must keep at least one active admin.");
        }
    }
}
