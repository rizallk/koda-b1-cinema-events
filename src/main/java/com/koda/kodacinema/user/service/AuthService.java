package com.koda.kodacinema.user.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.user.dto.AuthDto;
import com.koda.kodacinema.user.exception.UserNotFoundException;
import com.koda.kodacinema.user.exception.UserRuleViolationException;
import com.koda.kodacinema.user.model.Role;
import com.koda.kodacinema.user.model.User;
import com.koda.kodacinema.user.repository.RoleRepository;
import com.koda.kodacinema.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final PasswordEncoder passwordEncoder;
  private final AuthenticationManager authenticationManager;
  private final JwtEncoder jwtEncoder;

  @Value("${cinema.jwt.issuer:cinema-api}")
  private String issuer;

  @Value("${cinema.jwt.expiration-seconds:3600}")
  private long expirationSeconds;

  @Transactional
  public AuthDto.UserSummary register(AuthDto.RegisterRequest request) {
    if (userRepository.existsByUsername(request.username().trim())) {
      throw new UserRuleViolationException("Username sudah digunakan");
    }
    if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
      throw new UserRuleViolationException("Email sudah terdaftar");
    }

    Role customerRole = roleRepository.findByCode(Role.RoleCode.CUSTOMER)
        .orElseThrow(() -> new UserNotFoundException("Role default CUSTOMER tidak ditemukan"));

    User user = User.builder()
        .username(request.username().trim())
        .fullName(request.fullName().trim())
        .email(request.email().trim().toLowerCase())
        .phone(request.phone())
        .passwordHash(passwordEncoder.encode(request.password()))
        .isActive(true)
        .roles(Set.of(customerRole))
        .build();

    return toSummary(userRepository.save(user));
  }

  @Transactional(readOnly = true)
  public AuthDto.TokenResponse login(AuthDto.LoginRequest request) {
    User user = userRepository.findByUsername(request.usernameOrEmail().trim())
        .or(() -> userRepository.findByEmail(request.usernameOrEmail().trim().toLowerCase()))
        .orElseThrow(() -> new BadCredentialsException("Username atau password salah"));

    if (!Boolean.TRUE.equals(user.getIsActive())) {
      throw new BadCredentialsException("Akun pengguna tidak aktif");
    }

    try {
      authenticationManager.authenticate(
          new UsernamePasswordAuthenticationToken(user.getUsername(), request.password()));
    } catch (BadCredentialsException ex) {
      throw new BadCredentialsException("Username atau password salah");
    }

    Instant now = Instant.now();
    List<String> roleCodes = user.getRoles().stream()
        .map(r -> r.getCode().name())
        .toList();

    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(issuer)
        .subject(user.getUsername())
        .issuedAt(now)
        .expiresAt(now.plusSeconds(expirationSeconds))
        .claim("userId", user.getId())
        .claim("roles", roleCodes)
        .build();

    String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    return new AuthDto.TokenResponse(token, "Bearer", expirationSeconds, toSummary(user));
  }

  private AuthDto.UserSummary toSummary(User user) {
    return new AuthDto.UserSummary(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.getEmail(),
        user.getRoles().stream().map(r -> r.getCode().name()).collect(Collectors.toUnmodifiableSet()));
  }
}