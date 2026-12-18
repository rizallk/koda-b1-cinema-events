package com.koda.kodacinema.notification.listener;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.koda.kodacinema.booking.event.BookingHeld;
import com.koda.kodacinema.notification.worker.NotificationWorker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingHeldEventListener {
  private final NotificationWorker notificationWorker;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onBookingHeld(BookingHeld event) {
    log.info("[BookingEvent] Transaksi commit untuk booking={} ({}), meneruskan {} ke NotificationWorker",
        event.bookingCode(), event.eventId(), event.template());
    notificationWorker.sendBookingHeldNotification(event.eventId());
  }
}