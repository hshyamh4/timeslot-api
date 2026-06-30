package com.timeslot.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
    @NotBlank
    @Email
    @Size(max = 100)
    @Pattern(regexp = "^[^@]{3,}@.+", message = "email local part must be at least 3 characters")
    String email,
    @NotBlank @Size(max = 100) String name
) {}
