package com.koda.kodacinema.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import com.koda.kodacinema.booking.dto.BookingDto;
import com.koda.kodacinema.booking.event.BookingHeld;
import com.koda.kodacinema.booking.exception.BookingRuleViolationException;
import com.koda.kodacinema.booking.model.Booking;
import com.koda.kodacinema.booking.repository.BookingRepository;
import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.notification.client.BookingNotificationClient;
import com.koda.kodacinema.notification.model.BookingNotification;
import com.koda.kodacinema.notification.repository.BookingNotificationRepository;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.showtime.repository.ShowtimeRepository;
import com.koda.kodacinema.showtime.repository.ShowtimeSeatRepository;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.user.model.User;
import com.koda.kodacinema.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

  @Mock
  private BookingRepository bookingRepository;
  @Mock
  private ShowtimeRepository showtimeRepository;
  @Mock
  private ShowtimeSeatRepository showtimeSeatRepository;
  @Mock
  private UserRepository userRepository;
  @Mock
  private BookingNotificationClient bookingNotificationClient;
  @Mock
  private BookingNotificationRepository bookingNotificationRepository;
  @Mock
  private ApplicationEventPublisher eventPublisher;

  @InjectMocks
  private BookingService bookingService;

  @Test
  @DisplayName("Create Booking: simpan notifikasi PENDING dan terbitkan event BookingHeld")
  void createBooking_ShouldSucceed_WhenAvailable() {
    User user = User.builder().id(1L).username("cust.rizal").fullName("Rizal").build();
    Movie movie = Movie.builder().id(1L).title("Interstellar").build();
    Cinema cinema = Cinema.builder().id(1L).name("CGV Grand Indonesia").build();
    Studio studio = Studio.builder().id(1L).cinema(cinema).name("Studio 1").build();

    Showtime showtime = Showtime.builder()
        .id(10L)
        .movie(movie)
        .studio(studio)
        .startTime(OffsetDateTime.now().plusDays(1))
        .status(Showtime.ShowtimeStatus.SCHEDULED)
        .build();

    Seat seat1 = Seat.builder().id(101L).seatNumber("A1").seatType(Seat.SeatType.REGULAR).build();
    Seat seat2 = Seat.builder().id(102L).seatNumber("A2").seatType(Seat.SeatType.REGULAR).build();

    ShowtimeSeat sSeat1 = ShowtimeSeat.builder().id(201L).seat(seat1).price(BigDecimal.valueOf(50000))
        .status(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE).build();
    ShowtimeSeat sSeat2 = ShowtimeSeat.builder().id(202L).seat(seat2).price(BigDecimal.valueOf(50000))
        .status(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE).build();

    when(userRepository.findByUsername("cust.rizal")).thenReturn(Optional.of(user));
    when(showtimeRepository.findById(10L)).thenReturn(Optional.of(showtime));
    when(showtimeSeatRepository.findWithLockByIdInAndShowtimeId(List.of(201L, 202L), 10L))
        .thenReturn(List.of(sSeat1, sSeat2));
    when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
      Booking b = inv.getArgument(0);
      b.setId(1001L);
      return b;
    });

    BookingDto.CreateRequest request = new BookingDto.CreateRequest(10L, List.of(201L, 202L));
    BookingDto.Response response = bookingService.createBooking(request, "cust.rizal");

    assertThat(response.id()).isEqualTo(1001L);
    assertThat(response.status()).isEqualTo(Booking.BookingStatus.PENDING_PAYMENT);
    assertThat(response.totalAmount()).isEqualByComparingTo("100000");
    assertThat(sSeat1.getStatus()).isEqualTo(ShowtimeSeat.SeatAvailabilityStatus.HELD);
    assertThat(sSeat2.getStatus()).isEqualTo(ShowtimeSeat.SeatAvailabilityStatus.HELD);

    ArgumentCaptor<BookingNotification> notifCaptor = ArgumentCaptor.forClass(BookingNotification.class);
    verify(bookingNotificationRepository).save(notifCaptor.capture());
    assertThat(notifCaptor.getValue().getStatus()).isEqualTo(BookingNotification.NotificationDeliveryStatus.PENDING);
    assertThat(notifCaptor.getValue().getTemplate()).isEqualTo("BOOKING_HELD");
    assertThat(notifCaptor.getValue().getEventId()).matches("EVT-[A-Z0-9]{1,48}");

    ArgumentCaptor<BookingHeld> eventCaptor = ArgumentCaptor.forClass(BookingHeld.class);
    verify(eventPublisher).publishEvent(eventCaptor.capture());
    assertThat(eventCaptor.getValue().bookingId()).isEqualTo(1001L);
    assertThat(eventCaptor.getValue().template()).isEqualTo("BOOKING_HELD");
    assertThat(eventCaptor.getValue().eventId()).isEqualTo(notifCaptor.getValue().getEventId());
  }

  @Test
  @DisplayName("Create Booking: gagal jika kursi sudah HELD dan tidak menerbitkan event maupun notifikasi")
  void createBooking_ShouldFail_WhenSeatNotAvailable() {
    User user = User.builder().id(1L).username("cust.rizal").build();
    Showtime showtime = Showtime.builder().id(10L).status(Showtime.ShowtimeStatus.SCHEDULED).build();
    Seat seat1 = Seat.builder().id(101L).seatNumber("A1").build();
    ShowtimeSeat sSeat1 = ShowtimeSeat.builder().id(201L).seat(seat1).status(ShowtimeSeat.SeatAvailabilityStatus.HELD)
        .build();

    when(userRepository.findByUsername("cust.rizal")).thenReturn(Optional.of(user));
    when(showtimeRepository.findById(10L)).thenReturn(Optional.of(showtime));
    when(showtimeSeatRepository.findWithLockByIdInAndShowtimeId(List.of(201L), 10L)).thenReturn(List.of(sSeat1));

    BookingDto.CreateRequest request = new BookingDto.CreateRequest(10L, List.of(201L));

    assertThatThrownBy(() -> bookingService.createBooking(request, "cust.rizal"))
        .isInstanceOf(BookingRuleViolationException.class)
        .hasMessageContaining("tidak tersedia");

    verifyNoInteractions(bookingNotificationRepository, eventPublisher);
  }

  @Test
  @DisplayName("Resource Ownership: Customer lain tidak bisa mengakses booking orang lain")
  void validateOwnership_ShouldThrowAccessDenied_WhenAccessingOtherUserBooking() {
    User user = User.builder().id(1L).username("cust.rizal").build();
    Booking booking = Booking.builder().id(1001L).user(user).build();

    when(bookingRepository.findWithDetailsById(1001L)).thenReturn(Optional.of(booking));

    assertThatThrownBy(() -> bookingService.findById(1001L, "cust.nadia", Set.of("ROLE_CUSTOMER")))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessageContaining("tidak memiliki akses");
  }
}