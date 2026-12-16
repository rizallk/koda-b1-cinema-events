package com.koda.kodacinema.movie.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.koda.kodacinema.movie.model.Movie;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class MovieDto {

  private MovieDto() {
  }

  public record CreateRequest(
      @NotBlank @Size(max = 50) String code,
      @NotBlank @Size(max = 200) String title,
      String synopsis,
      @NotBlank @Size(max = 100) String genre,
      @NotNull @Min(1) Integer durationMinutes,
      @NotNull Movie.AgeRating ageRating,
      LocalDate releaseDate,
      @Size(max = 500) String posterUrl,
      @NotNull Movie.MovieStatus status) {
  }

  public record UpdateRequest(
      @NotBlank @Size(max = 50) String code,
      @NotBlank @Size(max = 200) String title,
      String synopsis,
      @NotBlank @Size(max = 100) String genre,
      @NotNull @Min(1) Integer durationMinutes,
      @NotNull Movie.AgeRating ageRating,
      LocalDate releaseDate,
      @Size(max = 500) String posterUrl,
      @NotNull Movie.MovieStatus status) {
  }

  public record StatusRequest(
      @NotNull Movie.MovieStatus status,
      @NotNull Boolean isActive) {
  }

  public record Response(
      Long id,
      String code,
      String title,
      String synopsis,
      String genre,
      Integer durationMinutes,
      Movie.AgeRating ageRating,
      LocalDate releaseDate,
      String posterUrl,
      Movie.MovieStatus status,
      Boolean isActive,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static Response from(Movie movie) {
      return new Response(
          movie.getId(),
          movie.getCode(),
          movie.getTitle(),
          movie.getSynopsis(),
          movie.getGenre(),
          movie.getDurationMinutes(),
          movie.getAgeRating(),
          movie.getReleaseDate(),
          movie.getPosterUrl(),
          movie.getStatus(),
          movie.getIsActive(),
          movie.getCreatedAt(),
          movie.getUpdatedAt());
    }
  }
}