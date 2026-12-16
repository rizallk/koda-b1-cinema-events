package com.koda.kodacinema.studio.seat.model;

import java.time.OffsetDateTime;

import com.koda.kodacinema.studio.model.Studio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
@Table(name = "seats", uniqueConstraints = @UniqueConstraint(name = "uq_seats_studio_seat_number", columnNames = {
    "studio_id", "seat_number" }))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Seat {
  public enum SeatType {
    REGULAR,
    VIP,
    SWEETBOX,
    DISABLED_ACCESS
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "studio_id", nullable = false)
  private Studio studio;

  @Column(name = "row_label", nullable = false, length = 10)
  private String rowLabel;

  @Column(name = "seat_number", nullable = false, length = 20)
  private String seatNumber;

  @Enumerated(EnumType.STRING)
  @Column(name = "seat_type", nullable = false, length = 30)
  @Builder.Default
  private SeatType seatType = SeatType.REGULAR;

  @Column(name = "is_active", nullable = false)
  @Builder.Default
  private Boolean isActive = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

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
    if (this.seatType == null) {
      this.seatType = SeatType.REGULAR;
    }
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = OffsetDateTime.now();
  }
}