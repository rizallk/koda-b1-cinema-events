package com.koda.kodacinema.studio.seat.dto;

import java.time.OffsetDateTime;
import java.util.List;

import com.koda.kodacinema.studio.seat.model.Seat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class SeatDto {

  private SeatDto() {
  }

  public record CreateRequest(
      @NotBlank @Size(max = 10) String rowLabel,
      @NotBlank @Size(max = 20) String seatNumber,
      @NotNull Seat.SeatType seatType) {
  }

  public record BulkCreateRequest(
      @NotEmpty @Valid List<CreateRequest> seats) {
  }

  public record StatusRequest(
      @NotNull Boolean isActive) {
  }

  public record Response(
      Long id,
      Long studioId,
      String studioCode,
      String studioName,
      String rowLabel,
      String seatNumber,
      Seat.SeatType seatType,
      Boolean isActive,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static Response from(Seat seat) {
      return new Response(
          seat.getId(),
          seat.getStudio().getId(),
          seat.getStudio().getCode(),
          seat.getStudio().getName(),
          seat.getRowLabel(),
          seat.getSeatNumber(),
          seat.getSeatType(),
          seat.getIsActive(),
          seat.getCreatedAt(),
          seat.getUpdatedAt());
    }
  }
}