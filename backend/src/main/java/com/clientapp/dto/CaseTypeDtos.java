package com.clientapp.dto;

import com.clientapp.entity.CaseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CaseTypeDtos {

    private CaseTypeDtos() {
    }

    /** active is optional on create (defaults to true). */
    public record CaseTypeRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            Boolean active) { }

    public record CaseTypeResponse(Long id, String name, String description, boolean active) {
        public static CaseTypeResponse from(CaseType t) {
            return new CaseTypeResponse(t.getId(), t.getName(), t.getDescription(), t.isActive());
        }
    }
}
