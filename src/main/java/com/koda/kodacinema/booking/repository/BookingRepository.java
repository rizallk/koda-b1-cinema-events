package com.koda.kodacinema.booking.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodacinema.booking.model.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {

  @EntityGraph(attributePaths = { "user", "showtime", "showtime.movie", "showtime.studio", "showtime.studio.cinema",
      "bookingItems", "bookingItems.showtimeSeat", "bookingItems.showtimeSeat.seat" })
  Optional<Booking> findWithDetailsById(Long id);

  @EntityGraph(attributePaths = { "user", "showtime", "showtime.movie", "showtime.studio", "showtime.studio.cinema",
      "bookingItems", "bookingItems.showtimeSeat", "bookingItems.showtimeSeat.seat" })
  Optional<Booking> findWithDetailsByBookingCode(String bookingCode);

  @EntityGraph(attributePaths = { "user", "showtime", "showtime.movie" })
  Page<Booking> findByUserId(Long userId, Pageable pageable);

  @EntityGraph(attributePaths = { "user", "showtime", "showtime.movie", "bookingItems" })
  List<Booking> findAllByStatusAndExpiresAtBefore(Booking.BookingStatus status, OffsetDateTime time);

  boolean existsByBookingCode(String bookingCode);
}