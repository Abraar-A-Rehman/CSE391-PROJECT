package com.clientapp.dto;

import com.clientapp.entity.Client;
import com.clientapp.entity.ClientStatus;
import com.clientapp.validation.ValidTags;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ClientDtos {

    private ClientDtos() {
    }

    /** Create/update payload. Note: no firmId, createdBy or timestamps: the server sets those. */
    public record ClientRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 150) String company,
            @Email @Size(max = 254) String email,
            @Size(max = 40) @Pattern(regexp = "^[0-9+()\\-. ]*$", message = "may contain only digits, spaces and + ( ) - .")
            String phone,
            @Size(max = 500) String address,
            @Size(max = 10000) String notes,
            @ValidTags List<String> tags,
            @NotNull ClientStatus status,
            /** Required on update for optimistic locking; ignored on create. */
            Long version) { }

    public record ClientResponse(Long id, String name, String company, String email, String phone, String address,
                                 String notes, List<String> tags, ClientStatus status, String createdBy,
                                 long version, Instant createdAt, Instant updatedAt, boolean archived,
                                 Instant archivedAt) {
        public static ClientResponse from(Client c) {
            return new ClientResponse(c.getId(), c.getName(), c.getCompany(), c.getEmail(), c.getPhone(),
                    c.getAddress(), c.getNotes(), List.copyOf(c.getTags()), c.getStatus(),
                    c.getCreatedBy().getFullName(), c.getVersion(), c.getCreatedAt(), c.getUpdatedAt(),
                    c.isArchived(), c.getArchivedAt());
        }
    }

    /** Invite a client contact to the client portal. */
    public record PortalInvitationRequest(@NotBlank @Email @Size(max = 254) String email) { }

    /** A client-portal login linked to this client. */
    public record PortalUserResponse(Long id, String email, String fullName, boolean enabled, Instant createdAt) { }
}
