package com.koda.kodacinema.notification.model;

import java.time.OffsetDateTime;

import com.koda.kodacinema.booking.model.Booking;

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
@Table(name = "booking_notifications", uniqueConstraints = @UniqueConstraint(name = "uq_booking_notifications_event_id", columnNames = "event_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingNotification {
  public enum NotificationDeliveryStatus {
    PENDING,
    QUEUED,
    UNKNOWN,
    FAILED
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "booking_id", nullable = false)
  private Booking booking;

  @Column(name = "event_id", nullable = false, length = 52)
  private String eventId;

  @Column(name = "recipient_ref", nullable = false, length = 150)
  private String recipientRef;

  @Column(name = "template", nullable = false, length = 100)
  private String template;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 30)
  @Builder.Default
  private NotificationDeliveryStatus status = NotificationDeliveryStatus.PENDING;

  @Column(name = "attempt_count", nullable = false)
  @Builder.Default
  private Integer attemptCount = 0;

  @Column(name = "check_count", nullable = false)
  @Builder.Default
  private Integer checkCount = 0;

  @Column(name = "last_error", columnDefinition = "text")
  private String lastError;

  @Column(name = "last_checked_at")
  private OffsetDateTime lastCheckedAt;

  @Column(name = "queued_at")
  private OffsetDateTime queuedAt;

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
    if (this.status == null) {
      this.status = NotificationDeliveryStatus.PENDING;
    }
    if (this.attemptCount == null) {
      this.attemptCount = 0;
    }
    if (this.checkCount == null) {
      this.checkCount = 0;
    }
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = OffsetDateTime.now();
  }
}
