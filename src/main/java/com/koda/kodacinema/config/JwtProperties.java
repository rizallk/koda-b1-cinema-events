package com.koda.kodacinema.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Validated
@ConfigurationProperties(prefix = "kodacinema.jwt")
public record JwtProperties(
    @NotBlank String issuer,
    @Min(1) long expirationSeconds,
    @NotBlank String secretBase64) {

  private static final int MIN_SECRET_BYTES = 32;

  public JwtProperties {
    if (secretBase64 == null || secretBase64.isBlank()) {
      throw new IllegalArgumentException("kodacinema.jwt.secret-base64 wajib diisi");
    }
    secretBase64 = secretBase64.trim();

    byte[] decoded;
    try {
      decoded = Base64.getDecoder().decode(secretBase64);
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException("kodacinema.jwt.secret-base64 harus berupa Base64 yang valid", ex);
    }

    if (decoded.length < MIN_SECRET_BYTES) {
      throw new IllegalArgumentException(
          "JWT signing key minimal harus " + MIN_SECRET_BYTES + " byte (256-bit) untuk HS256");
    }
  }

  public SecretKey secretKey() {
    byte[] keyBytes = Base64.getDecoder().decode(secretBase64);
    return new SecretKeySpec(keyBytes, "HmacSHA256");
  }

  @Override
  public String toString() {
    return "JwtProperties[issuer=%s, expirationSeconds=%d, secretBase64=[REDACTED]]"
        .formatted(issuer, expirationSeconds);
  }
}