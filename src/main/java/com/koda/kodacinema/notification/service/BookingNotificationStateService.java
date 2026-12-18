package com.koda.kodacinema.notification.service;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.notification.dto.BookingNotificationDto;
import com.koda.kodacinema.notification.model.BookingNotification.NotificationDeliveryStatus;
import com.koda.kodacinema.notification.repository.BookingNotificationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingNotificationStateService {

  private static final int MAX_ERROR_LENGTH = 1000;

  private final BookingNotificationRepository notificationRepository;

  @Transactional(readOnly = true)
  public Optional<BookingNotificationDto.DispatchPayload> findPendingForDispatch(String eventId) {
    return notificationRepository.findByEventId(eventId)
        .filter(n -> n.getStatus() == NotificationDeliveryStatus.PENDING)
        .map(n -> new BookingNotificationDto.DispatchPayload(
            n.getEventId(), n.getRecipientRef(), n.getTemplate()));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void markQueued(String eventId) {
    notificationRepository.findByEventId(eventId).ifPresent(n -> {
      if (n.getStatus() == NotificationDeliveryStatus.QUEUED) {
        return;
      }
      n.setAttemptCount(n.getAttemptCount() + 1);
      n.setStatus(NotificationDeliveryStatus.QUEUED);
      n.setQueuedAt(OffsetDateTime.now());
      n.setLastError(null);
      notificationRepository.save(n);
    });
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void markUnknown(String eventId, String error) {
    notificationRepository.findByEventId(eventId).ifPresent(n -> {
      if (n.getStatus() == NotificationDeliveryStatus.QUEUED) {
        return;
      }
      n.setAttemptCount(n.getAttemptCount() + 1);
      n.setStatus(NotificationDeliveryStatus.UNKNOWN);
      n.setLastError(truncateError(error));
      notificationRepository.save(n);
    });
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void markFailed(String eventId, String error) {
    notificationRepository.findByEventId(eventId).ifPresent(n -> {
      if (n.getStatus() == NotificationDeliveryStatus.QUEUED) {
        return;
      }
      n.setAttemptCount(n.getAttemptCount() + 1);
      n.setStatus(NotificationDeliveryStatus.FAILED);
      n.setLastError(truncateError(error));
      notificationRepository.save(n);
    });
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void markQueuedFromReconciliation(String eventId) {
    notificationRepository.findByEventId(eventId).ifPresent(n -> {
      if (n.getStatus() != NotificationDeliveryStatus.UNKNOWN) {
        return;
      }
      OffsetDateTime now = OffsetDateTime.now();
      n.setCheckCount(n.getCheckCount() + 1);
      n.setStatus(NotificationDeliveryStatus.QUEUED);
      n.setQueuedAt(now);
      n.setLastCheckedAt(now);
      n.setLastError(null);
      notificationRepository.save(n);
    });
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void markFailedFromReconciliation(String eventId, String error) {
    notificationRepository.findByEventId(eventId).ifPresent(n -> {
      if (n.getStatus() != NotificationDeliveryStatus.UNKNOWN) {
        return;
      }
      n.setCheckCount(n.getCheckCount() + 1);
      n.setStatus(NotificationDeliveryStatus.FAILED);
      n.setLastCheckedAt(OffsetDateTime.now());
      n.setLastError(truncateError(error));
      notificationRepository.save(n);
    });
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void recordReconciliationCheck(String eventId, String error) {
    notificationRepository.findByEventId(eventId).ifPresent(n -> {
      if (n.getStatus() != NotificationDeliveryStatus.UNKNOWN) {
        return;
      }
      n.setCheckCount(n.getCheckCount() + 1);
      n.setLastCheckedAt(OffsetDateTime.now());
      n.setLastError(truncateError(error));
      notificationRepository.save(n);
    });
  }

  private String truncateError(String message) {
    if (message == null) {
      return null;
    }
    return message.length() <= MAX_ERROR_LENGTH
        ? message
        : message.substring(0, MAX_ERROR_LENGTH);
  }
}