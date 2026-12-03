package com.travelguard.payload.request;

import com.travelguard.validation.PasswordMatching;
import com.travelguard.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@PasswordMatching(message = "Password and Confirm Password must match")

public record SignupRequest(

        @NotBlank @Size(min = 3, max = 20) String username,
        @NotBlank @Size(min = 3, max = 50) @Email String email,
        @NotBlank
        @StrongPassword String password,
        @NotBlank
        String confirmPassword

) {}