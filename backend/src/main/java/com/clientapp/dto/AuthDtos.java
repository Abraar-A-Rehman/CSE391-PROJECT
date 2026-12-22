package com.clientapp.dto;

import com.clientapp.entity.Role;
import com.clientapp.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterFirmRequest(
            @NotBlank @Size(max = 150) String firmName,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @StrongPassword String password) { }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 200) String password) { }

    /** What the frontend knows about the signed-in user. Never contains the password hash. */
    public record MeResponse(Long id, String email, String fullName, Role role, FirmSummary firm,
                             ClientSummary client) { }

    public record FirmSummary(Long id, String name) { }

    /** Only present for CLIENT (portal) users: the client record they belong to. */
    public record ClientSummary(Long id, String name) { }
}
