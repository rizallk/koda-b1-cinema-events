package com.koda.kodacinema.movie.model;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "movies", uniqueConstraints = @UniqueConstraint(name = "uq_movies_code", columnNames = "code"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Movie {

  public enum AgeRating {
    SU,
    R13,
    D17,
    D21
  }

  public enum MovieStatus {
    COMING_SOON,
    NOW_SHOWING,
    ENDED
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "code", nullable = false, length = 50)
  private String code;

  @Column(name = "title", nullable = false, length = 200)
  private String title;

  @Column(name = "synopsis", columnDefinition = "text")
  private String synopsis;

  @Column(name = "genre", nullable = false, length = 100)
  private String genre;

  @Column(name = "duration_minutes", nullable = false)
  private Integer durationMinutes;

  @Enumerated(EnumType.STRING)
  @Column(name = "age_rating", nullable = false, length = 20)
  @Builder.Default
  private AgeRating ageRating = AgeRating.SU;

  @Column(name = "release_date")
  private LocalDate releaseDate;

  @Column(name = "poster_url", length = 500)
  private String posterUrl;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 30)
  @Builder.Default
  private MovieStatus status = MovieStatus.NOW_SHOWING;

  @Column(name = "is_active", nullable = false)
  @Builder.Default
  private Boolean isActive = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  public boolean isAvailableForScheduling() {
    return Boolean.TRUE.equals(this.isActive) && this.status != MovieStatus.ENDED;
  }

  @PrePersist
  protected void onCreate() {
    OffsetDateTime now = OffsetDateTime.now();
    if (this.createdAt == null) {
      this.createdAt = now;
    }
    this.updatedAt = now;
    if (this.isActive == null) {
      this.isActive = true;
    }
    if (this.ageRating == null) {
      this.ageRating = AgeRating.SU;
    }
    if (this.status == null) {
      this.status = MovieStatus.NOW_SHOWING;
    }
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = OffsetDateTime.now();
  }
}