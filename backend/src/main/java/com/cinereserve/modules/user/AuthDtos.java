package com.cinereserve.modules.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record UserView(Long id, String fullName, String email, UserRole role, Instant createdAt) {
        static UserView from(UserAccount user) {
            return new UserView(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getCreatedAt());
        }
    }
    public record AuthResponse(String token, String tokenType, UserView user) {}
}
