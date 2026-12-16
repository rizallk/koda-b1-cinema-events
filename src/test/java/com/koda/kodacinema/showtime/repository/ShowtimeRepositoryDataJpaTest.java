package com.koda.kodacinema.showtime.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.cinema.repository.CinemaRepository;
import com.koda.kodacinema.config.PostgresTestContainerConfig;
import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.movie.repository.MovieRepository;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.repository.StudioRepository;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;

import jakarta.persistence.EntityManagerFactory;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestContainerConfig.class)
class ShowtimeRepositoryDataJpaTest {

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
  private EntityManagerFactory entityManagerFactory;

  private Statistics statistics;
  private Studio savedStudio;
  private OffsetDateTime baseStart;

  @BeforeEach
  void setUp() {
    statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);

    Cinema cinema = cinemaRepository.save(Cinema.builder()
        .code("CGV-TEST")
        .name("CGV Test")
        .city("Jakarta")
        .address("Jl. Test No. 1")
        .isActive(true)
        .build());

    savedStudio = studioRepository.save(Studio.builder()
        .cinema(cinema)
        .code("STD-01")
        .name("Studio 1")
        .studioType(Studio.StudioType.IMAX)
        .capacity(50)
        .isActive(true)
        .build());

    Seat seat1 = seatRepository.save(Seat.builder()
        .studio(savedStudio).rowLabel("A").seatNumber("A1")
        .seatType(Seat.SeatType.REGULAR).isActive(true).build());
    Seat seat2 = seatRepository.save(Seat.builder()
        .studio(savedStudio).rowLabel("A").seatNumber("A2")
        .seatType(Seat.SeatType.VIP).isActive(true).build());

    Movie movie = movieRepository.save(Movie.builder()
        .code("MOV-TEST")
        .title("Test Sci-Fi")
        .genre("Sci-Fi")
        .durationMinutes(140)
        .ageRating(Movie.AgeRating.R13)
        .status(Movie.MovieStatus.NOW_SHOWING)
        .isActive(true)
        .build());

    baseStart = OffsetDateTime.of(2026, 12, 25, 13, 0, 0, 0, ZoneOffset.ofHours(7));
    Showtime showtime = showtimeRepository.save(Showtime.builder()
        .movie(movie)
        .studio(savedStudio)
        .startTime(baseStart)
        .endTime(baseStart.plusMinutes(155))
        .basePrice(BigDecimal.valueOf(60000))
        .status(Showtime.ShowtimeStatus.SCHEDULED)
        .build());

    showtimeSeatRepository.saveAllAndFlush(List.of(
        ShowtimeSeat.builder().showtime(showtime).seat(seat1)
            .price(BigDecimal.valueOf(60000)).status(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE).build(),
        ShowtimeSeat.builder().showtime(showtime).seat(seat2)
            .price(BigDecimal.valueOf(85000)).status(ShowtimeSeat.SeatAvailabilityStatus.BOOKED).build()));
  }

  @Test
  @DisplayName("JPQL DTO Projection + Pagination: mengambil Showtime beserta jumlah kursi tersedia tanpa N+1 query")
  void searchShowtimeSummaries_ShouldExecuteWithoutNPlusOneQueries() {
    statistics.clear();

    var page = showtimeRepository.searchShowtimeSummaries(
        null,
        null,
        savedStudio.getId(),
        "jakarta",
        Studio.StudioType.IMAX,
        Showtime.ShowtimeStatus.SCHEDULED,
        baseStart.minusHours(1),
        baseStart.plusHours(5),
        PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "startTime")));

    assertThat(page.getTotalElements()).isEqualTo(1L);
    var summary = page.getContent().get(0);
    assertThat(summary.movieTitle()).isEqualTo("Test Sci-Fi");
    assertThat(summary.cinemaName()).isEqualTo("CGV Test");
    assertThat(summary.totalSeats()).isEqualTo(2L);
    assertThat(summary.availableSeats()).isEqualTo(1L);
    assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(2L);
  }

  @Test
  @DisplayName("JPQL Overlap Check: mendeteksi jadwal bertabrakan pada Studio yang sama")
  void existsOverlappingShowtime_ShouldDetectCollisionAccurately() {
    // Bertabrakan sebagian (14:30 - 17:00 vs 13:00 - 15:35)
    boolean overlaps = showtimeRepository.existsOverlappingShowtime(
        savedStudio.getId(),
        baseStart.plusMinutes(90),
        baseStart.plusMinutes(240));

    // Tidak bertabrakan (tepat setelah endTime: 15:35 - 18:00)
    boolean backToBack = showtimeRepository.existsOverlappingShowtime(
        savedStudio.getId(),
        baseStart.plusMinutes(155),
        baseStart.plusMinutes(300));

    assertThat(overlaps).isTrue();
    assertThat(backToBack).isFalse();
  }
}