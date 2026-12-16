package com.koda.kodacinema.studio.seat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.seat.dto.SeatDto;
import com.koda.kodacinema.studio.seat.exception.SeatRuleViolationException;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;
import com.koda.kodacinema.studio.service.StudioService;

@ExtendWith(MockitoExtension.class)
class SeatServiceTest {

  @Mock
  private SeatRepository seatRepository;
  @Mock
  private StudioService studioService;

  @InjectMocks
  private SeatService seatService;

  @Test
  @DisplayName("Create Seat: berhasil menambahkan kursi unik pada studio aktif")
  void createSeat_WhenUniqueInStudio_ShouldSucceed() {
    Cinema cinema = Cinema.builder().id(1L).code("CGV-GI").name("CGV GI").isActive(true).build();
    Studio studio = Studio.builder().id(10L).cinema(cinema).code("STD-1").name("Studio 1").capacity(100)
        .isActive(true).build();

    when(studioService.getStudioWithCinema(10L)).thenReturn(studio);
    when(seatRepository.countByStudioId(10L)).thenReturn(5L);
    when(seatRepository.existsByStudioIdAndSeatNumber(10L, "A1")).thenReturn(false);
    when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> {
      Seat s = inv.getArgument(0);
      s.setId(50L);
      return s;
    });

    var response = seatService.create(10L, new SeatDto.CreateRequest("a", "a1", Seat.SeatType.REGULAR));

    assertThat(response.id()).isEqualTo(50L);
    assertThat(response.seatNumber()).isEqualTo("A1");
    assertThat(response.studioId()).isEqualTo(10L);
  }

  @Test
  @DisplayName("Create Seat: menolak nomor kursi duplikat pada Studio yang sama")
  void createSeat_WhenDuplicateSeatNumberInSameStudio_ShouldThrowRuleViolation() {
    Cinema cinema = Cinema.builder().id(1L).code("CGV-GI").name("CGV GI").isActive(true).build();
    Studio studio = Studio.builder().id(10L).cinema(cinema).code("STD-1").name("Studio 1").capacity(100)
        .isActive(true).build();

    when(studioService.getStudioWithCinema(10L)).thenReturn(studio);
    when(seatRepository.countByStudioId(10L)).thenReturn(5L);
    when(seatRepository.existsByStudioIdAndSeatNumber(10L, "A1")).thenReturn(true);

    var request = new SeatDto.CreateRequest("A", "A1", Seat.SeatType.REGULAR);

    assertThatThrownBy(() -> seatService.create(10L, request))
        .isInstanceOf(SeatRuleViolationException.class);
    verify(seatRepository, never()).save(any());
  }
}