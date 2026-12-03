package com.travelguard.validation;

import com.travelguard.payload.request.SignupRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Objects;

public class PasswordMatchingValidator implements ConstraintValidator<PasswordMatching, SignupRequest> {


    @Override
    public boolean isValid(SignupRequest signupRequest, ConstraintValidatorContext constraintValidatorContext) {
        if (signupRequest == null) {
            return true; // Consider null as valid, or handle it according to your requirements
        }

        return Objects.equals(signupRequest.password(), signupRequest.confirmPassword());
    }
}