package com.koda.kodacinema.booking.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import com.koda.kodacinema.booking.dto.BookingDto;
import com.koda.kodacinema.booking.model.Booking;
import com.koda.kodacinema.booking.repository.BookingRepository;
import com.koda.kodacinema.booking.service.BookingService;
import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.cinema.repository.CinemaRepository;
import com.koda.kodacinema.config.PostgresTestContainerConfig;
import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.movie.repository.MovieRepository;
import com.koda.kodacinema.notification.client.BookingNotificationClient;
import com.koda.kodacinema.notification.dto.NotificationRequest;
import com.koda.kodacinema.notification.exception.NotificationException;
import com.koda.kodacinema.notification.job.NotificationStatusJob;
import com.koda.kodacinema.notification.model.BookingNotification;
import com.koda.kodacinema.notification.model.BookingNotification.NotificationDeliveryStatus;
import com.koda.kodacinema.notification.repository.BookingNotificationRepository;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.showtime.repository.ShowtimeRepository;
import com.koda.kodacinema.showtime.repository.ShowtimeSeatRepository;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.repository.StudioRepository;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;
import com.koda.kodacinema.user.model.Role;
import com.koda.kodacinema.user.model.User;
import com.koda.kodacinema.user.repository.RoleRepository;
import com.koda.kodacinema.user.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestContainerConfig.class)
class BookingEventIntegrationTest {

  @Autowired
  private BookingService bookingService;
  @Autowired
  private BookingRepository bookingRepository;
  @Autowired
  private BookingNotificationRepository bookingNotificationRepository;
  @Autowired
  private UserRepository userRepository;
  @Autowired
  private RoleRepository roleRepository;
  @Autowired
  private CinemaRepository cinemaRepository;
  @Autowired
  private StudioRepository studioRepository;
  @Autowired
  private SeatRepository seatRepository;
  @Autowired
  private MovieRepository movieRepository;
  @Autowired
  private ShowtimeRepository showtimeRepository;
  @Autowired
  private ShowtimeSeatRepository showtimeSeatRepository;
  @Autowired
  private TransactionTemplate transactionTemplate;

  @MockitoBean
  private BookingNotificationClient bookingNotificationClient;

  @MockitoBean
  private NotificationStatusJob notificationStatusJob;

  private User customer;
  private Showtime showtime;
  private ShowtimeSeat showtimeSeat;

  @BeforeEach
  void setUp() {
    bookingNotificationRepository.deleteAll();
    bookingRepository.deleteAll();
    showtimeSeatRepository.deleteAll();
    showtimeRepository.deleteAll();
    seatRepository.deleteAll();
    studioRepository.deleteAll();
    cinemaRepository.deleteAll();
    movieRepository.deleteAll();
    userRepository.deleteAll();

    String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    Role customerRole = roleRepository.findByCode(Role.RoleCode.CUSTOMER).orElseThrow();

    customer = userRepository.save(User.builder()
        .username("cust." + suffix.toLowerCase())
        .fullName("Customer Test")
        .email("cust." + suffix.toLowerCase() + "@kodacinema.test")
        .passwordHash("$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG")
        .isActive(true)
        .roles(Set.of(customerRole))
        .build());

    Cinema cinema = cinemaRepository.save(Cinema.builder()
        .code("CN-" + suffix)
        .name("Cinema Test")
        .city("Jakarta")
        .address("Jl. Test Event No. 1")
        .isActive(true)
        .build());

    Studio studio = studioRepository.save(Studio.builder()
        .cinema(cinema)
        .code("ST-" + suffix)
        .name("Studio 1")
        .studioType(Studio.StudioType.REGULAR)
        .capacity(20)
        .isActive(true)
        .build());

    Seat seat = seatRepository.save(Seat.builder()
        .studio(studio)
        .rowLabel("A")
        .seatNumber("A1")
        .seatType(Seat.SeatType.REGULAR)
        .isActive(true)
        .build());

    Movie movie = movieRepository.save(Movie.builder()
        .code("MV-" + suffix)
        .title("Test Event Movie")
        .genre("Sci-Fi")
        .durationMinutes(120)
        .ageRating(Movie.AgeRating.R13)
        .status(Movie.MovieStatus.NOW_SHOWING)
        .isActive(true)
        .build());

    OffsetDateTime start = OffsetDateTime.of(2026, 12, 25, 19, 0, 0, 0, ZoneOffset.ofHours(7));
    showtime = showtimeRepository.save(Showtime.builder()
        .movie(movie)
        .studio(studio)
        .startTime(start)
        .endTime(start.plusMinutes(135))
        .basePrice(BigDecimal.valueOf(50000))
        .status(Showtime.ShowtimeStatus.SCHEDULED)
        .build());

    showtimeSeat = showtimeSeatRepository.save(ShowtimeSeat.builder()
        .showtime(showtime)
        .seat(seat)
        .price(BigDecimal.valueOf(50000))
        .status(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE)
        .build());
  }

  @Test
  @DisplayName("Commit: booking berhasil memicu pengiriman BOOKING_HELD setelah commit dan berubah menjadi QUEUED")
  void createBooking_WhenCommitted_ShouldTriggerNotificationAndMarkQueued() throws InterruptedException {
    BookingDto.Response response = bookingService.createBooking(
        new BookingDto.CreateRequest(showtime.getId(), List.of(showtimeSeat.getId())),
        customer.getUsername());

    assertThat(response.status()).isEqualTo(Booking.BookingStatus.PENDING_PAYMENT);

    ArgumentCaptor<NotificationRequest> requestCaptor = ArgumentCaptor.forClass(NotificationRequest.class);
    verify(bookingNotificationClient, timeout(3000).times(1)).send(requestCaptor.capture());

    NotificationRequest sent = requestCaptor.getValue();
    assertThat(sent.template()).isEqualTo("BOOKING_HELD");
    assertThat(sent.recipientRef()).isEqualTo("User-" + customer.getId());
    assertThat(sent.eventId()).matches("EVT-[A-Z0-9]{1,48}");

    BookingNotification notification = waitForStatus(sent.eventId(), NotificationDeliveryStatus.QUEUED);
    assertThat(notification.getQueuedAt()).isNotNull();
    assertThat(notification.getAttemptCount()).isEqualTo(1);

    ShowtimeSeat reloadedSeat = showtimeSeatRepository.findById(showtimeSeat.getId()).orElseThrow();
    assertThat(reloadedSeat.getStatus()).isEqualTo(ShowtimeSeat.SeatAvailabilityStatus.HELD);
  }

  @Test
  @DisplayName("Rollback: event yang sudah dipublish dalam transaksi TIDAK memicu pengiriman notifikasi")
  void createBooking_WhenTransactionRollsBackAfterPublish_ShouldNotSendNotification() {
    assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
      bookingService.createBooking(
          new BookingDto.CreateRequest(showtime.getId(), List.of(showtimeSeat.getId())),
          customer.getUsername());
      throw new IllegalStateException("Simulasi kegagalan transaksi sebelum commit");
    }))
        .isInstanceOf(IllegalStateException.class);

    // Pastikan listener AFTER_COMMIT tidak pernah berjalan
    verify(bookingNotificationClient, after(500).never()).send(any(NotificationRequest.class));

    // Pastikan DB bersih akibat rollback
    assertThat(bookingRepository.count()).isZero();
    assertThat(bookingNotificationRepository.count()).isZero();
    ShowtimeSeat reloadedSeat = showtimeSeatRepository.findById(showtimeSeat.getId()).orElseThrow();
    assertThat(reloadedSeat.getStatus()).isEqualTo(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
  }

  @Test
  @DisplayName("Timeout: worker menyimpan status UNKNOWN saat hasil pengiriman belum pasti")
  void createBooking_WhenNotificationTimesOut_ShouldMarkUnknown() throws InterruptedException {
    doThrow(new NotificationException(HttpStatus.GATEWAY_TIMEOUT, "Waktu tunggu habis"))
        .when(bookingNotificationClient).send(any(NotificationRequest.class));

    bookingService.createBooking(
        new BookingDto.CreateRequest(showtime.getId(), List.of(showtimeSeat.getId())),
        customer.getUsername());

    ArgumentCaptor<NotificationRequest> requestCaptor = ArgumentCaptor.forClass(NotificationRequest.class);
    verify(bookingNotificationClient, timeout(3000).times(1)).send(requestCaptor.capture());

    BookingNotification notification = waitForStatus(
        requestCaptor.getValue().eventId(),
        NotificationDeliveryStatus.UNKNOWN);
    assertThat(notification.getLastError()).contains("504");
  }

  private BookingNotification waitForStatus(String eventId, NotificationDeliveryStatus expected)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + 3000L;
    BookingNotification latest = null;
    while (System.currentTimeMillis() < deadline) {
      latest = bookingNotificationRepository.findByEventId(eventId).orElse(null);
      if (latest != null && latest.getStatus() == expected) {
        return latest;
      }
      Thread.sleep(50);
    }
    throw new AssertionError("Status notifikasi " + eventId + " tidak mencapai " + expected + ", terakhir: "
        + (latest != null ? latest.getStatus() : "null"));
  }
}