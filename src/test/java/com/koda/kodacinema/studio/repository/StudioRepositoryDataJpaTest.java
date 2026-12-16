package com.koda.kodacinema.studio.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.cinema.repository.CinemaRepository;
import com.koda.kodacinema.config.PostgresTestContainerConfig;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;

import jakarta.persistence.EntityManagerFactory;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestContainerConfig.class)
class StudioRepositoryDataJpaTest {

  @Autowired
  private CinemaRepository cinemaRepository;
  @Autowired
  private StudioRepository studioRepository;
  @Autowired
  private SeatRepository seatRepository;
  @Autowired
  private EntityManagerFactory entityManagerFactory;

  private Statistics statistics;
  private Studio savedStudio;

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

    seatRepository.saveAndFlush(Seat.builder()
        .studio(savedStudio)
        .rowLabel("A")
        .seatNumber("A1")
        .seatType(Seat.SeatType.REGULAR)
        .isActive(true)
        .build());
  }

  @Test
  @DisplayName("Derived Query + EntityGraph: mengambil daftar Studio beserta Cinema tanpa N+1 query")
  void findByCinemaId_ShouldAvoidNPlusOneQueries() {
    statistics.clear();

    var page = studioRepository.findByCinemaId(savedStudio.getCinema().getId(), PageRequest.of(0, 10));
    page.getContent().forEach(s -> assertThat(s.getCinema().getName()).isEqualTo("CGV Test"));

    assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(2L);
  }

  @Test
  @DisplayName("Database Unique Constraint: menolak duplikasi nomor kursi pada Studio yang sama di level DB")
  void duplicateSeatInSameStudio_ShouldTriggerUniqueConstraintViolation() {
    Seat duplicateSeat = Seat.builder()
        .studio(savedStudio)
        .rowLabel("A")
        .seatNumber("A1")
        .seatType(Seat.SeatType.VIP)
        .isActive(true)
        .build();

    assertThatThrownBy(() -> seatRepository.saveAndFlush(duplicateSeat))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}