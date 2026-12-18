package com.koda.kodacinema.notification.job;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.koda.kodacinema.notification.client.BookingNotificationClient;
import com.koda.kodacinema.notification.config.NotificationProperties;
import com.koda.kodacinema.notification.dto.NotificationStatus;
import com.koda.kodacinema.notification.exception.NotificationException;
import com.koda.kodacinema.notification.model.BookingNotification;
import com.koda.kodacinema.notification.model.BookingNotification.NotificationDeliveryStatus;
import com.koda.kodacinema.notification.repository.BookingNotificationRepository;
import com.koda.kodacinema.notification.service.BookingNotificationStateService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "kodacinema.notification", name = "reconciliation-enabled", havingValue = "true", matchIfMissing = true)
public class NotificationStatusJob {

  private final BookingNotificationRepository notificationRepository;
  private final BookingNotificationClient notificationClient;
  private final BookingNotificationStateService stateService;
  private final NotificationProperties notificationProperties;

  @Scheduled(fixedDelayString = "${kodacinema.notification.reconciliation-delay-ms:30000}")
  public void reconcileUnknownNotifications() {
    List<BookingNotification> unknowns = notificationRepository
        .findTop50ByStatusAndCheckCountLessThanOrderByUpdatedAtAsc(
            NotificationDeliveryStatus.UNKNOWN,
            notificationProperties.maxReconciliationAttempts());

    for (BookingNotification notif : unknowns) {
      String eventId = notif.getEventId();
      try {
        NotificationStatus remote = notificationClient.getStatus(eventId);
        if ("QUEUED".equalsIgnoreCase(remote.status())) {
          stateService.markQueuedFromReconciliation(eventId);
          log.info("[NotificationStatusJob] Rekonsiliasi selesai: {} terkonfirmasi QUEUED", eventId);
        } else if ("FAILED".equalsIgnoreCase(remote.status())) {
          stateService.markFailedFromReconciliation(eventId, "Provider melaporkan status FAILED");
          log.warn("[NotificationStatusJob] Rekonsiliasi: {} dilaporkan FAILED oleh provider", eventId);
        } else {
          stateService.recordReconciliationCheck(eventId, "Status provider saat ini: " + remote.status());
        }
      } catch (NotificationException ex) {
        stateService.recordReconciliationCheck(eventId, ex.getStatus().value() + " - " + ex.getMessage());
        log.warn("[NotificationStatusJob] Rekonsiliasi {} belum berhasil: {}", eventId, ex.getMessage());
      } catch (RuntimeException ex) {
        stateService.recordReconciliationCheck(eventId, ex.getMessage());
        log.warn("[NotificationStatusJob] Error tak terduga saat rekonsiliasi {}", eventId, ex);
      }
    }
  }
}