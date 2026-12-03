package com.repairhub.technician;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class TechnicianDtos {

    private TechnicianDtos() {
    }

    public record TechnicianRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotNull Specialization specialization,
            @NotNull TechnicianRole role,
            Boolean active,
            @Size(min = 6, max = 72) String password) {
    }

    public record TechnicianResponse(Long id, String fullName, String email, Specialization specialization,
                                     TechnicianRole role, boolean active) {

        public static TechnicianResponse from(Technician t) {
            return new TechnicianResponse(t.getId(), t.getFullName(), t.getEmail(), t.getSpecialization(),
                    t.getRole(), t.isActive());
        }
    }
}
