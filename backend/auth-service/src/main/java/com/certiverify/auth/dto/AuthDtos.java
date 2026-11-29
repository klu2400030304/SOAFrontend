package com.certiverify.auth.dto;

import com.certiverify.auth.entity.AccountStatus;
import com.certiverify.auth.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request and response objects for the Auth Service (entities are never returned directly). */
public final class AuthDtos {

    /** 8-64 characters, at least one letter and one digit. */
    public static final String PASSWORD_RULE = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$";
    public static final String PASSWORD_MESSAGE = "Password must be 8-64 characters with at least one letter and one number";

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Institution name is required") @Size(max = 150) String institutionName,
            @NotBlank(message = "Email is required") @Email(message = "Email is not valid") @Size(max = 150) String email,
            @NotBlank(message = "Password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Email is not valid") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword) {
    }

    public record StatusUpdateRequest(@NotNull(message = "Status is required") AccountStatus status) {
    }

    public record UserResponse(Long id, String institutionName, String email, String role, String status,
                               Instant createdAt) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getInstitutionName(), u.getEmail(), u.getRole().name(),
                    u.getStatus().name(), u.getCreatedAt());
        }
    }

    public record LoginResponse(String token, String tokenType, long expiresIn, UserResponse user) {
    }

    public record MessageResponse(String message) {
    }
}
