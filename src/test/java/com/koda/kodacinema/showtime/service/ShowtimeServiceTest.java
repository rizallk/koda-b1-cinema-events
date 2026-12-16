package com.koda.kodacinema.showtime.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.koda.kodacinema.cinema.config.CinemaProperties;
import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.movie.service.MovieService;
import com.koda.kodacinema.showtime.dto.ShowtimeDto;
import com.koda.kodacinema.showtime.exception.ShowtimeRuleViolationException;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.showtime.repository.ShowtimeRepository;
import com.koda.kodacinema.showtime.repository.ShowtimeSeatRepository;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.repository.StudioRepository;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;

@ExtendWith(MockitoExtension.class)
class ShowtimeServiceTest {

  @Mock
  private ShowtimeRepository showtimeRepository;
  @Mock
  private ShowtimeSeatRepository showtimeSeatRepository;
  @Mock
  private MovieService movieService;
  @Mock
  private StudioRepository studioRepository;
  @Mock
  private SeatRepository seatRepository;
  @Mock
  private CinemaProperties cinemaProperties;

  @InjectMocks
  private ShowtimeService showtimeService;

  @Test
  @DisplayName("Create Showtime: berhasil membuat jadwal dan Seat Inventory otomatis secara @Transactional")
  void createShowtime_WhenValidAndNoOverlap_ShouldCreateShowtimeAndSeatInventory() {
    Movie movie = Movie.builder()
        .id(1L).code("MOV-01").title("Interstellar").durationMinutes(150)
        .ageRating(Movie.AgeRating.R13).status(Movie.MovieStatus.NOW_SHOWING).isActive(true)
        .build();
    Cinema cinema = Cinema.builder()
        .id(1L).code("CGV-GI").name("CGV GI").city("Jakarta Pusat").isActive(true)
        .build();
    Studio studio = Studio.builder()
        .id(10L).cinema(cinema).code("STD-1").name("Studio 1")
        .studioType(Studio.StudioType.REGULAR).capacity(100).isActive(true)
        .build();

    Seat seatA1 = Seat.builder().id(101L).studio(studio).rowLabel("A").seatNumber("A1")
        .seatType(Seat.SeatType.REGULAR).isActive(true).build();
    Seat seatB1 = Seat.builder().id(102L).studio(studio).rowLabel("B").seatNumber("B1")
        .seatType(Seat.SeatType.VIP).isActive(true).build();

    OffsetDateTime start = OffsetDateTime.of(2026, 12, 25, 14, 0, 0, 0, ZoneOffset.ofHours(7));

    when(movieService.getMovieEntity(1L)).thenReturn(movie);
    when(studioRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(studio));
    when(seatRepository.findByStudioIdAndIsActiveTrueOrderByRowLabelAscSeatNumberAsc(10L))
        .thenReturn(List.of(seatA1, seatB1));
    when(showtimeRepository.existsOverlappingShowtime(10L, start, start.plusMinutes(165))).thenReturn(false);
    when(showtimeRepository.save(any(Showtime.class))).thenAnswer(inv -> {
      Showtime s = inv.getArgument(0);
      s.setId(99L);
      return s;
    });
    when(showtimeSeatRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

    var response = showtimeService.create(
        new ShowtimeDto.CreateRequest(1L, 10L, start, null, BigDecimal.valueOf(50000)));

    assertThat(response.id()).isEqualTo(99L);
    assertThat(response.totalSeats()).isEqualTo(2L);
    assertThat(response.availableSeats()).isEqualTo(2L);
    assertThat(response.endTime()).isEqualTo(start.plusMinutes(165));
    verify(showtimeSeatRepository).saveAll(anyList());
  }

  @Test
  @DisplayName("Create Showtime: menolak jadwal yang bertabrakan pada Studio yang sama")
  void createShowtime_WhenOverlappingOnSameStudio_ShouldThrowRuleViolation() {
    Movie movie = Movie.builder()
        .id(1L).code("MOV-01").title("Interstellar").durationMinutes(150)
        .status(Movie.MovieStatus.NOW_SHOWING).isActive(true)
        .build();
    Cinema cinema = Cinema.builder().id(1L).code("CGV-GI").name("CGV GI").isActive(true).build();
    Studio studio = Studio.builder().id(10L).cinema(cinema).code("STD-1").name("Studio 1")
        .capacity(100).isActive(true).build();
    Seat seatA1 = Seat.builder().id(101L).studio(studio).rowLabel("A").seatNumber("A1")
        .seatType(Seat.SeatType.REGULAR).isActive(true).build();

    OffsetDateTime start = OffsetDateTime.of(2026, 12, 25, 14, 0, 0, 0, ZoneOffset.ofHours(7));

    when(movieService.getMovieEntity(1L)).thenReturn(movie);
    when(studioRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(studio));
    when(seatRepository.findByStudioIdAndIsActiveTrueOrderByRowLabelAscSeatNumberAsc(10L))
        .thenReturn(List.of(seatA1));
    when(showtimeRepository.existsOverlappingShowtime(10L, start, start.plusMinutes(165))).thenReturn(true);

    var request = new ShowtimeDto.CreateRequest(1L, 10L, start, null, BigDecimal.valueOf(50000));

    assertThatThrownBy(() -> showtimeService.create(request))
        .isInstanceOf(ShowtimeRuleViolationException.class)
        .hasMessageContaining("bertabrakan");
    verify(showtimeRepository, never()).save(any());
    verify(showtimeSeatRepository, never()).saveAll(anyList());
  }

  @Test
  @DisplayName("Create Showtime: menolak Film yang berstatus ENDED atau tidak aktif")
  void createShowtime_WhenMovieEnded_ShouldThrowRuleViolation() {
    Movie endedMovie = Movie.builder()
        .id(2L).code("MOV-02").title("Old Movie").durationMinutes(120)
        .status(Movie.MovieStatus.ENDED).isActive(true)
        .build();

    when(movieService.getMovieEntity(2L)).thenReturn(endedMovie);

    var request = new ShowtimeDto.CreateRequest(
        2L, 10L, OffsetDateTime.now().plusDays(1), null, BigDecimal.valueOf(45000));

    assertThatThrownBy(() -> showtimeService.create(request))
        .isInstanceOf(ShowtimeRuleViolationException.class)
        .hasMessageContaining("tidak tersedia");
    verify(studioRepository, never()).findByIdForUpdate(any());
  }
}