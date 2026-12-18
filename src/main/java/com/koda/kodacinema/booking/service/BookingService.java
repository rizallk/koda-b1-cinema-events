package com.koda.kodacinema.booking.service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.booking.dto.BookingDto;
import com.koda.kodacinema.booking.exception.BookingNotFoundException;
import com.koda.kodacinema.booking.exception.BookingRuleViolationException;
import com.koda.kodacinema.booking.model.Booking;
import com.koda.kodacinema.booking.model.BookingItem;
import com.koda.kodacinema.booking.repository.BookingRepository;
import com.koda.kodacinema.notification.client.BookingNotificationClient;
import com.koda.kodacinema.notification.dto.NotificationStatus;
import com.koda.kodacinema.showtime.exception.ShowtimeNotFoundException;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.showtime.repository.ShowtimeRepository;
import com.koda.kodacinema.showtime.repository.ShowtimeSeatRepository;
import com.koda.kodacinema.user.exception.UserNotFoundException;
import com.koda.kodacinema.user.model.User;
import com.koda.kodacinema.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

  private static final int EXPIRATION_MINUTES = 10;
  private static final SecureRandom RANDOM = new SecureRandom();

  private final BookingRepository bookingRepository;
  private final ShowtimeRepository showtimeRepository;
  private final ShowtimeSeatRepository showtimeSeatRepository;
  private final UserRepository userRepository;
  private final BookingNotificationClient bookingNotificationClient;

  @Transactional
  public BookingDto.Response createBooking(BookingDto.CreateRequest request, String username) {
    User user = userRepository.findByUsername(username)
        .orElseThrow(() -> new UserNotFoundException("Pengguna tidak ditemukan: " + username));

    Showtime showtime = showtimeRepository.findById(request.showtimeId())
        .orElseThrow(() -> new ShowtimeNotFoundException(
            "Jadwal tayang dengan ID " + request.showtimeId() + " tidak ditemukan"));

    if (showtime.getStatus() != Showtime.ShowtimeStatus.SCHEDULED) {
      throw new BookingRuleViolationException("Pemesanan hanya dapat dilakukan untuk jadwal berstatus SCHEDULED");
    }

    List<Long> seatIds = request.showtimeSeatIds();
    if (seatIds == null || seatIds.isEmpty()) {
      throw new BookingRuleViolationException("Harus memilih minimal satu kursi untuk dipesan");
    }

    // LOCKING: Gunakan PESSIMISTIC_WRITE lock pada baris kursi terpilih untuk
    // mencegah double booking
    List<ShowtimeSeat> seats = showtimeSeatRepository.findWithLockByIdInAndShowtimeId(seatIds, showtime.getId());

    if (seats.size() != seatIds.stream().distinct().count()) {
      throw new BookingRuleViolationException("Sebagian atau seluruh kursi tidak ditemukan pada jadwal tayang ini");
    }

    OffsetDateTime expiresAt = OffsetDateTime.now().plusMinutes(EXPIRATION_MINUTES);
    BigDecimal totalAmount = BigDecimal.ZERO;

    Booking booking = Booking.builder()
        .user(user)
        .showtime(showtime)
        .bookingCode(generateBookingCode())
        .status(Booking.BookingStatus.PENDING_PAYMENT)
        .expiresAt(expiresAt)
        .totalAmount(BigDecimal.ZERO)
        .build();

    List<BookingItem> items = new ArrayList<>();
    for (ShowtimeSeat seat : seats) {
      if (seat.getStatus() != ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE) {
        throw new BookingRuleViolationException(
            "Kursi " + seat.getSeat().getSeatNumber() + " tidak tersedia (status saat ini: " + seat.getStatus() + ")");
      }

      // Ubah status kursi dari AVAILABLE menjadi HELD
      seat.setStatus(ShowtimeSeat.SeatAvailabilityStatus.HELD);
      seat.setReservedUntil(expiresAt);
      showtimeSeatRepository.save(seat);

      BookingItem item = BookingItem.builder()
          .booking(booking)
          .showtimeSeat(seat)
          .price(seat.getPrice())
          .build();

      items.add(item);
      totalAmount = totalAmount.add(seat.getPrice());
    }

    booking.setTotalAmount(totalAmount);
    booking.setBookingItems(items);

    Booking savedBooking = bookingRepository.save(booking);
    log.info("[Booking] Berhasil membuat booking {} dengan total {} kursi, kode: {}",
        savedBooking.getId(), items.size(), savedBooking.getBookingCode());

    return BookingDto.Response.from(savedBooking);
  }

  @Transactional(readOnly = true)
  public Page<BookingDto.Response> findAll(String username, Set<String> roles, Pageable pageable) {
    if (roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_CINEMA_ADMIN")) {
      return bookingRepository.findAll(pageable).map(BookingDto.Response::from);
    }

    User user = userRepository.findByUsername(username)
        .orElseThrow(() -> new UserNotFoundException("Pengguna tidak ditemukan: " + username));
    return bookingRepository.findByUserId(user.getId(), pageable).map(BookingDto.Response::from);
  }

  @Transactional
  public BookingDto.Response findById(Long id, String username, Set<String> roles) {
    Booking booking = bookingRepository.findWithDetailsById(id)
        .orElseThrow(() -> new BookingNotFoundException("Booking dengan ID " + id + " tidak ditemukan"));

    // Resource Ownership Validation
    validateOwnership(booking, username, roles);

    // On-demand Booking Expiration Check
    checkAndHandleExpiration(booking);

    return BookingDto.Response.from(booking);
  }

  @Transactional
  public BookingDto.Response payBooking(Long id, String username, Set<String> roles) {
    Booking booking = bookingRepository.findWithDetailsById(id)
        .orElseThrow(() -> new BookingNotFoundException("Booking dengan ID " + id + " tidak ditemukan"));

    validateOwnership(booking, username, roles);

    if (checkAndHandleExpiration(booking)) {
      throw new BookingRuleViolationException("Pemesanan telah kedaluwarsa dan tidak dapat dibayar");
    }

    if (booking.getStatus() != Booking.BookingStatus.PENDING_PAYMENT) {
      throw new BookingRuleViolationException(
          "Booking tidak dalam status PENDING_PAYMENT (status saat ini: " + booking.getStatus() + ")");
    }

    booking.setStatus(Booking.BookingStatus.PAID);
    for (BookingItem item : booking.getBookingItems()) {
      ShowtimeSeat seat = item.getShowtimeSeat();
      seat.setStatus(ShowtimeSeat.SeatAvailabilityStatus.BOOKED);
      seat.setReservedUntil(null);
      showtimeSeatRepository.save(seat);
    }

    Booking saved = bookingRepository.save(booking);
    log.info("[Booking] Booking {} berhasil dibayar (PAID)", saved.getBookingCode());
    return BookingDto.Response.from(saved);
  }

  @Transactional
  public BookingDto.Response cancelBooking(Long id, String username, Set<String> roles) {
    Booking booking = bookingRepository.findWithDetailsById(id)
        .orElseThrow(() -> new BookingNotFoundException("Booking dengan ID " + id + " tidak ditemukan"));

    validateOwnership(booking, username, roles);

    if (booking.getStatus() == Booking.BookingStatus.PAID) {
      throw new BookingRuleViolationException("Booking yang sudah dibayar tidak dapat dibatalkan");
    }
    if (booking.getStatus() == Booking.BookingStatus.CANCELLED
        || booking.getStatus() == Booking.BookingStatus.EXPIRED) {
      throw new BookingRuleViolationException("Booking sudah dalam status selesai/batal (" + booking.getStatus() + ")");
    }

    booking.setStatus(Booking.BookingStatus.CANCELLED);
    for (BookingItem item : booking.getBookingItems()) {
      ShowtimeSeat seat = item.getShowtimeSeat();
      if (seat.getStatus() == ShowtimeSeat.SeatAvailabilityStatus.HELD) {
        seat.setStatus(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
        seat.setReservedUntil(null);
        showtimeSeatRepository.save(seat);
      }
    }

    Booking saved = bookingRepository.save(booking);
    log.info("[Booking] Booking {} dibatalkan oleh pengguna", saved.getBookingCode());
    return BookingDto.Response.from(saved);
  }

  /**
   * Booking Expiration Cleanup Task
   */
  @Transactional
  public int cleanupExpiredBookings() {
    OffsetDateTime now = OffsetDateTime.now();
    List<Booking> expiredBookings = bookingRepository.findAllByStatusAndExpiresAtBefore(
        Booking.BookingStatus.PENDING_PAYMENT, now);

    int count = 0;
    for (Booking booking : expiredBookings) {
      boolean expired = checkAndHandleExpiration(booking);
      if (expired) {
        count++;
      }
    }
    if (count > 0) {
      log.info("[Expiration] Berhasil membersihkan {} booking kedaluwarsa, kursi dikembalikan ke AVAILABLE", count);
    }
    return count;
  }

  /**
   * Resource Ownership Validation
   */
  private void validateOwnership(Booking booking, String currentUsername, Set<String> roles) {
    if (roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_CINEMA_ADMIN")) {
      return; // Admin memiliki hak akses penuh
    }
    if (!booking.getUser().getUsername().equals(currentUsername)) {
      throw new AccessDeniedException("Anda tidak memiliki akses ke data pemesanan ini");
    }
  }

  private boolean checkAndHandleExpiration(Booking booking) {
    if (booking.getStatus() == Booking.BookingStatus.PENDING_PAYMENT
        && OffsetDateTime.now().isAfter(booking.getExpiresAt())) {
      booking.setStatus(Booking.BookingStatus.EXPIRED);
      for (BookingItem item : booking.getBookingItems()) {
        ShowtimeSeat seat = item.getShowtimeSeat();
        if (seat.getStatus() == ShowtimeSeat.SeatAvailabilityStatus.HELD) {
          seat.setStatus(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
          seat.setReservedUntil(null);
          showtimeSeatRepository.save(seat);
        }
      }
      bookingRepository.save(booking);
      return true;
    }
    return false;
  }

  private String generateBookingCode() {
    String code;
    do {
      int num = 100000 + RANDOM.nextInt(900000);
      code = "BK-" + num;
    } while (bookingRepository.existsByBookingCode(code));
    return code;
  }

  public NotificationStatus getNotificationStatus(
      Long bookingId,
      String eventId,
      String username,
      Set<String> roles) {
    Booking booking = bookingRepository.findWithDetailsById(bookingId)
        .orElseThrow(() -> new BookingNotFoundException("Booking dengan ID " + bookingId + " tidak ditemukan"));

    validateOwnership(booking, username, roles);

    return bookingNotificationClient.getStatus(eventId);
  }
}