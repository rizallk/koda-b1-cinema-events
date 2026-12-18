package com.koda.kodacinema.notification.dto;

import java.time.OffsetDateTime;

import com.koda.kodacinema.notification.model.BookingNotification;

public final class BookingNotificationDto {

  private BookingNotificationDto() {
  }

  public record DispatchPayload(
      String eventId,
      String recipientRef,
      String template) {
  }

  public record Response(
      Long id,
      Long bookingId,
      String eventId,
      String recipientRef,
      String template,
      BookingNotification.NotificationDeliveryStatus status,
      Integer attemptCount,
      Integer checkCount,
      String lastError,
      OffsetDateTime lastCheckedAt,
      OffsetDateTime queuedAt,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {

    public static Response from(BookingNotification notification) {
      return new Response(
          notification.getId(),
          notification.getBooking().getId(),
          notification.getEventId(),
          notification.getRecipientRef(),
          notification.getTemplate(),
          notification.getStatus(),
          notification.getAttemptCount(),
          notification.getCheckCount(),
          notification.getLastError(),
          notification.getLastCheckedAt(),
          notification.getQueuedAt(),
          notification.getCreatedAt(),
          notification.getUpdatedAt());
    }
  }
}