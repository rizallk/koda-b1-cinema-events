package com.koda.kodacinema.showtime.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.studio.seat.model.Seat;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public final class ShowtimeSeatDto {

  private ShowtimeSeatDto() {
  }

  public record UpdateStatusRequest(
      @NotNull ShowtimeSeat.SeatAvailabilityStatus status) {
  }

  public record ReserveSeatsRequest(
      @NotEmpty List<@NotNull Long> showtimeSeatIds,
      @Min(1) Integer holdMinutes) {
  }

  /**
   * DTO Projection untuk daftar ketersediaan kursi per Showtime dalam satu query
   * JOIN.
   */
  public record SeatAvailabilityProjection(
      Long showtimeSeatId,
      Long seatId,
      String rowLabel,
      String seatNumber,
      Seat.SeatType seatType,
      BigDecimal price,
      ShowtimeSeat.SeatAvailabilityStatus status,
      OffsetDateTime reservedUntil) {
  }

  public record AvailabilitySummaryResponse(
      Long showtimeId,
      long totalSeats,
      long availableSeats,
      long reservedSeats,
      long bookedSeats,
      long blockedSeats,
      List<SeatAvailabilityProjection> seats) {
  }
}