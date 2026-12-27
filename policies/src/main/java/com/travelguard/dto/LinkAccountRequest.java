package com.travelguard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Body-ul pentru PUT /api/person/{id}/account. Conține doar contul clientului:
// cine face legătura vine din JWT, nu din body, ca să nu poată fi falsificat.
// Validarea stă pe componentă; pe clasă, @Size nu are efect.
public record LinkAccountRequest(
        @NotBlank(message = "Username is required")
        @Size(max = 60, message = "Username should have a maximum length of 60 characters")
        String username) {
}
