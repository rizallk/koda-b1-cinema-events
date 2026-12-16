// src/main/java/com/koda/kodacinema/showtime/controller/ShowtimeController.java
package com.koda.kodacinema.showtime.controller;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodacinema.showtime.dto.ShowtimeDto;
import com.koda.kodacinema.showtime.dto.ShowtimeSeatDto;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.showtime.service.ShowtimeService;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.seat.model.Seat;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Showtimes & Seat Availability", description = "Penjadwalan tayang film (Movie Scheduling) dan ketersediaan kursi per jadwal")
@RestController
@RequestMapping("/api/v1/showtimes")
@RequiredArgsConstructor
public class ShowtimeController {

  private final ShowtimeService showtimeService;

  @Operation(summary = "Get Daftar Jadwal Tayang (JPQL Filter, Pagination, Sorting & DTO Projection)")
  @GetMapping
  public ResponseEntity<Page<ShowtimeDto.SummaryProjection>> findAll(
      @RequestParam(required = false) Long movieId,
      @RequestParam(required = false) Long cinemaId,
      @RequestParam(required = false) Long studioId,
      @RequestParam(required = false) String city,
      @RequestParam(required = false) Studio.StudioType studioType,
      @RequestParam(required = false) Showtime.ShowtimeStatus status,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fromTime,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime toTime,
      @PageableDefault(size = 10, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(showtimeService.findAll(
        movieId, cinemaId, studioId, city, studioType, status, fromTime, toTime, pageable));
  }

  @Operation(summary = "Get Detail Jadwal Tayang by ID")
  @GetMapping("/{id}")
  public ResponseEntity<ShowtimeDto.DetailResponse> findById(@PathVariable Long id) {
    return ResponseEntity.ok(showtimeService.findById(id));
  }

  @Operation(summary = "Buat Jadwal Tayang Baru + Generate Seat Inventory (ADMIN)")
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<ShowtimeDto.DetailResponse> create(@Valid @RequestBody ShowtimeDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(showtimeService.create(request));
  }

  @Operation(summary = "Reschedule / Update Jadwal Tayang (ADMIN)")
  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<ShowtimeDto.DetailResponse> reschedule(
      @PathVariable Long id,
      @Valid @RequestBody ShowtimeDto.RescheduleRequest request) {
    return ResponseEntity.ok(showtimeService.reschedule(id, request));
  }

  @Operation(summary = "Update Status Jadwal Tayang (ADMIN)")
  @PatchMapping("/{id}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<ShowtimeDto.DetailResponse> updateStatus(
      @PathVariable Long id,
      @Valid @RequestBody ShowtimeDto.StatusRequest request) {
    return ResponseEntity.ok(showtimeService.updateStatus(id, request));
  }

  @Operation(summary = "Get Denah & Status Ketersediaan Kursi pada Jadwal Tayang")
  @GetMapping("/{id}/seats")
  public ResponseEntity<ShowtimeSeatDto.AvailabilitySummaryResponse> getSeatAvailability(
      @PathVariable Long id,
      @RequestParam(required = false) ShowtimeSeat.SeatAvailabilityStatus status,
      @RequestParam(required = false) Seat.SeatType seatType) {
    return ResponseEntity.ok(showtimeService.getSeatAvailability(id, status, seatType));
  }

  @Operation(summary = "Reservasi Sementara Kursi pada Jadwal Tayang (CUSTOMER / ADMIN)")
  @PostMapping("/{id}/seats/reserve")
  @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
  public ResponseEntity<List<ShowtimeSeatDto.SeatAvailabilityProjection>> reserveSeats(
      @PathVariable Long id,
      @Valid @RequestBody ShowtimeSeatDto.ReserveSeatsRequest request) {
    return ResponseEntity.ok(showtimeService.reserveSeats(id, request));
  }

  @Operation(summary = "Update Status Ketersediaan Satu Kursi (ADMIN)")
  @PatchMapping("/{id}/seats/{showtimeSeatId}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<ShowtimeSeatDto.SeatAvailabilityProjection> updateSeatStatus(
      @PathVariable Long id,
      @PathVariable Long showtimeSeatId,
      @Valid @RequestBody ShowtimeSeatDto.UpdateStatusRequest request) {
    return ResponseEntity.ok(showtimeService.updateSeatStatus(id, showtimeSeatId, request));
  }
}