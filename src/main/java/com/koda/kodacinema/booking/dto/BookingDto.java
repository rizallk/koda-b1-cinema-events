package com.koda.kodacinema.booking.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import com.koda.kodacinema.booking.model.Booking;
import com.koda.kodacinema.booking.model.BookingItem;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public final class BookingDto {

  private BookingDto() {
  }

  public record CreateRequest(
      @NotNull Long showtimeId,
      @NotEmpty List<@NotNull Long> showtimeSeatIds) {
  }

  public record ItemResponse(
      Long id,
      Long showtimeSeatId,
      Long seatId,
      String rowLabel,
      String seatNumber,
      String seatType,
      BigDecimal price) {
    public static ItemResponse from(BookingItem item) {
      return new ItemResponse(
          item.getId(),
          item.getShowtimeSeat().getId(),
          item.getShowtimeSeat().getSeat().getId(),
          item.getShowtimeSeat().getSeat().getRowLabel(),
          item.getShowtimeSeat().getSeat().getSeatNumber(),
          item.getShowtimeSeat().getSeat().getSeatType().name(),
          item.getPrice());
    }
  }

  public record Response(
      Long id,
      String bookingCode,
      Long userId,
      String username,
      String fullName,
      Long showtimeId,
      String movieTitle,
      String cinemaName,
      String studioName,
      OffsetDateTime startTime,
      Booking.BookingStatus status,
      BigDecimal totalAmount,
      OffsetDateTime expiresAt,
      List<ItemResponse> items,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static Response from(Booking booking) {
      List<ItemResponse> itemResponses = booking.getBookingItems().stream()
          .map(ItemResponse::from)
          .toList();

      return new Response(
          booking.getId(),
          booking.getBookingCode(),
          booking.getUser().getId(),
          booking.getUser().getUsername(),
          booking.getUser().getFullName(),
          booking.getShowtime().getId(),
          booking.getShowtime().getMovie().getTitle(),
          booking.getShowtime().getStudio().getCinema().getName(),
          booking.getShowtime().getStudio().getName(),
          booking.getShowtime().getStartTime(),
          booking.getStatus(),
          booking.getTotalAmount(),
          booking.getExpiresAt(),
          itemResponses,
          booking.getCreatedAt(),
          booking.getUpdatedAt());
    }
  }

  public record CleanupResponse(
      int expiredCount) {
  }
}