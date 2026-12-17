package com.koda.kodacinema.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodacinema.user.dto.AuthDto;
import com.koda.kodacinema.user.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Authentication", description = "Registrasi pengguna dan login JWT")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  @Operation(summary = "Register Pengguna Baru")
  @SecurityRequirements
  @PostMapping("/register")
  public ResponseEntity<AuthDto.UserSummary> register(@Valid @RequestBody AuthDto.RegisterRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
  }

  @Operation(summary = "Login & Dapatkan JWT Token")
  @SecurityRequirements
  @PostMapping("/login")
  public ResponseEntity<AuthDto.TokenResponse> login(@Valid @RequestBody AuthDto.LoginRequest request) {
    return ResponseEntity.ok(authService.login(request));
  }

  @Operation(summary = "Get Data Pengguna yang Sedang Login (JWT)")
  @GetMapping("/me")
  public ResponseEntity<AuthDto.CurrentUserResponse> me(@AuthenticationPrincipal Jwt jwt) {
    return ResponseEntity.ok(authService.getCurrentUser(jwt));
  }
}