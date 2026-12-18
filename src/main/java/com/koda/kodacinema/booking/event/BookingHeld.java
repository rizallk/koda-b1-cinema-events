package com.koda.kodacinema.booking.event;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record BookingHeld(
    Long bookingId,
    String bookingCode,
    String eventId,
    String recipientRef,
    String template,
    BigDecimal totalAmount,
    OffsetDateTime expiresAt,
    int seatCount) {

}
