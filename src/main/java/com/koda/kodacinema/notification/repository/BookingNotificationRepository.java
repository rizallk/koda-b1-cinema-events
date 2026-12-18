package com.koda.kodacinema.notification.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodacinema.notification.model.BookingNotification;

public interface BookingNotificationRepository extends JpaRepository<BookingNotification, Long> {

  Optional<BookingNotification> findByEventId(String eventId);

  List<BookingNotification> findByBookingIdOrderByCreatedAtDesc(Long bookingId);

  List<BookingNotification> findTop50ByStatusAndCheckCountLessThanOrderByUpdatedAtAsc(
      BookingNotification.NotificationDeliveryStatus status,
      int maxChecks);
}