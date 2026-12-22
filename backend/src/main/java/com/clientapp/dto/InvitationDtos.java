package com.clientapp.dto;

import com.clientapp.entity.Invitation;
import com.clientapp.entity.Role;
import com.clientapp.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class InvitationDtos {

    private InvitationDtos() {
    }

    /** clientId is required when role is CLIENT (which client record the login belongs to), and not allowed otherwise. */
    public record CreateInvitationRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull Role role,
            Long clientId) { }

    /** clientId is only set for CLIENT (portal) invitations. */
    public record InvitationResponse(Long id, String email, Role role, String invitedBy,
                                     Instant createdAt, Instant expiresAt, Long clientId) {
        public static InvitationResponse from(Invitation i) {
            return new InvitationResponse(i.getId(), i.getEmail(), i.getRole(), i.getInvitedBy().getFullName(),
                    i.getCreatedAt(), i.getExpiresAt(), i.getClientId());
        }
    }

    /** Returned when an admin creates an invitation. acceptUrl is only included when email is not configured (dev). */
    public record InvitationCreatedResponse(InvitationResponse invitation, boolean emailSent, String acceptUrl) { }

    public record InvitationPreview(String firmName, String email, Role role, Instant expiresAt) { }

    public record AcceptInvitationRequest(
            @NotBlank @Size(max = 200) String token,
            @NotBlank @Size(max = 150) String fullName,
            @StrongPassword String password) { }
}
