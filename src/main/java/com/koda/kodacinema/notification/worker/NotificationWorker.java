package com.koda.kodacinema.notification.worker;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.koda.kodacinema.notification.client.BookingNotificationClient;
import com.koda.kodacinema.notification.dto.BookingNotificationDto;
import com.koda.kodacinema.notification.dto.NotificationRequest;
import com.koda.kodacinema.notification.exception.NotificationException;
import com.koda.kodacinema.notification.service.BookingNotificationStateService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWorker {

  private final BookingNotificationStateService stateService;
  private final BookingNotificationClient notificationClient;

  @Async("notificationTaskExecutor")
  public void sendBookingHeldNotification(String eventId) {
    Optional<BookingNotificationDto.DispatchPayload> payloadOpt = stateService.findPendingForDispatch(eventId);
    if (payloadOpt.isEmpty()) {
      log.debug("[NotificationWorker] Skip eventId={} karena tidak ditemukan atau bukan PENDING", eventId);
      return;
    }

    var payload = payloadOpt.get();
    try {
      notificationClient.send(new NotificationRequest(
          payload.eventId(),
          payload.recipientRef(),
          payload.template()));
      stateService.markQueued(payload.eventId());
      log.info("[NotificationWorker] Notifikasi {} berhasil masuk antrean provider (QUEUED)", payload.eventId());
    } catch (NotificationException ex) {
      HttpStatus status = ex.getStatus();
      if (status == HttpStatus.BAD_REQUEST
          || status == HttpStatus.NOT_FOUND
          || status == HttpStatus.CONFLICT) {
        stateService.markFailed(payload.eventId(), status.value() + " - " + ex.getMessage());
        log.error("[NotificationWorker] Notifikasi {} ditolak permanen ({}): {}",
            payload.eventId(), status, ex.getMessage());
      } else {
        stateService.markUnknown(payload.eventId(), status.value() + " - " + ex.getMessage());
        log.warn("[NotificationWorker] Status notifikasi {} belum pasti (UNKNOWN): {}",
            payload.eventId(), ex.getMessage());
      }
    } catch (RuntimeException ex) {
      stateService.markUnknown(payload.eventId(), ex.getMessage());
      log.warn("[NotificationWorker] Gagal mengirim notifikasi {}, ditandai UNKNOWN", payload.eventId(), ex);
    }
  }
}