package com.koda.kodacinema.studio.dto;

import java.time.OffsetDateTime;

import com.koda.kodacinema.studio.model.Studio;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class StudioDto {

  private StudioDto() {
  }

  public record CreateRequest(
      @NotNull Long cinemaId,
      @NotBlank @Size(max = 50) String code,
      @NotBlank @Size(max = 100) String name,
      @NotNull Studio.StudioType studioType,
      @NotNull @Min(1) Integer capacity) {
  }

  public record UpdateRequest(
      @NotNull Long cinemaId,
      @NotBlank @Size(max = 50) String code,
      @NotBlank @Size(max = 100) String name,
      @NotNull Studio.StudioType studioType,
      @NotNull @Min(1) Integer capacity) {
  }

  public record StatusRequest(
      @NotNull Boolean isActive) {
  }

  public record Response(
      Long id,
      Long cinemaId,
      String cinemaCode,
      String cinemaName,
      String code,
      String name,
      Studio.StudioType studioType,
      Integer capacity,
      Boolean isActive,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static Response from(Studio studio) {
      return new Response(
          studio.getId(),
          studio.getCinema().getId(),
          studio.getCinema().getCode(),
          studio.getCinema().getName(),
          studio.getCode(),
          studio.getName(),
          studio.getStudioType(),
          studio.getCapacity(),
          studio.getIsActive(),
          studio.getCreatedAt(),
          studio.getUpdatedAt());
    }
  }
}