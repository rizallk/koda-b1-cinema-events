package com.koda.kodacinema.user.dto;

import java.time.OffsetDateTime;
import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDto {
  private AuthDto() {
  }

  public record RegisterRequest(
      @NotBlank @Size(min = 3, max = 50) String username,
      @NotBlank @Size(max = 150) String fullName,
      @NotBlank @Email @Size(max = 150) String email,
      @Size(max = 30) String phone,
      @NotBlank @Size(min = 8, max = 100) String password) {
  }

  public record LoginRequest(
      @NotBlank String usernameOrEmail,
      @NotBlank String password) {
  }

  public record TokenResponse(
      String accessToken,
      String tokenType,
      long expiresIn,
      UserSummary user) {
  }

  public record UserSummary(
      Long id,
      String username,
      String fullName,
      String email,
      Set<String> roles) {
  }

  public record CurrentUserResponse(
      Long id,
      String username,
      String fullName,
      String email,
      String phone,
      Boolean isActive,
      Set<String> roles,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
  }
}