package com.repairhub.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record CustomerRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Email @Size(max = 160) String email,
            @Size(max = 40) String phone,
            @Size(max = 160) String companyName) {
    }

    public record CustomerResponse(Long id, String fullName, String email, String phone, String companyName,
                                   OffsetDateTime createdAt) {

        public static CustomerResponse from(Customer c) {
            return new CustomerResponse(c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), c.getCompanyName(),
                    c.getCreatedAt());
        }
    }
}
