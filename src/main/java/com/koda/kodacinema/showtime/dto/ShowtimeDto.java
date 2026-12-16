package com.koda.kodacinema.showtime.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.studio.model.Studio;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public final class ShowtimeDto {

  private ShowtimeDto() {
  }

  public record CreateRequest(
      @NotNull Long movieId,
      @NotNull Long studioId,
      @NotNull OffsetDateTime startTime,
      OffsetDateTime endTime,
      @NotNull @DecimalMin("0.00") BigDecimal basePrice) {
  }

  public record RescheduleRequest(
      @NotNull Long movieId,
      @NotNull Long studioId,
      @NotNull OffsetDateTime startTime,
      OffsetDateTime endTime,
      @NotNull @DecimalMin("0.00") BigDecimal basePrice) {
  }

  public record StatusRequest(
      @NotNull Showtime.ShowtimeStatus status) {
  }

  /**
   * DTO Projection untuk daftar Showtime (menghindari N+1 query pada Movie,
   * Studio, Cinema, dan agregasi kursi tersedia).
   */
  public record SummaryProjection(
      Long id,
      Long movieId,
      String movieCode,
      String movieTitle,
      Integer durationMinutes,
      Movie.AgeRating ageRating,
      Long cinemaId,
      String cinemaName,
      String city,
      Long studioId,
      String studioCode,
      String studioName,
      Studio.StudioType studioType,
      OffsetDateTime startTime,
      OffsetDateTime endTime,
      BigDecimal basePrice,
      Showtime.ShowtimeStatus status,
      Long totalSeats,
      Long availableSeats) {
  }

  public record DetailResponse(
      Long id,
      Long movieId,
      String movieCode,
      String movieTitle,
      Integer durationMinutes,
      Movie.AgeRating ageRating,
      Long cinemaId,
      String cinemaCode,
      String cinemaName,
      String city,
      Long studioId,
      String studioCode,
      String studioName,
      Studio.StudioType studioType,
      OffsetDateTime startTime,
      OffsetDateTime endTime,
      BigDecimal basePrice,
      Showtime.ShowtimeStatus status,
      long totalSeats,
      long availableSeats,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static DetailResponse from(Showtime showtime, long totalSeats, long availableSeats) {
      return new DetailResponse(
          showtime.getId(),
          showtime.getMovie().getId(),
          showtime.getMovie().getCode(),
          showtime.getMovie().getTitle(),
          showtime.getMovie().getDurationMinutes(),
          showtime.getMovie().getAgeRating(),
          showtime.getStudio().getCinema().getId(),
          showtime.getStudio().getCinema().getCode(),
          showtime.getStudio().getCinema().getName(),
          showtime.getStudio().getCinema().getCity(),
          showtime.getStudio().getId(),
          showtime.getStudio().getCode(),
          showtime.getStudio().getName(),
          showtime.getStudio().getStudioType(),
          showtime.getStartTime(),
          showtime.getEndTime(),
          showtime.getBasePrice(),
          showtime.getStatus(),
          totalSeats,
          availableSeats,
          showtime.getCreatedAt(),
          showtime.getUpdatedAt());
    }
  }
}