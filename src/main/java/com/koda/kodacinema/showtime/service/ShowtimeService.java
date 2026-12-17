// src/main/java/com/koda/kodacinema/showtime/service/ShowtimeService.java
package com.koda.kodacinema.showtime.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.cinema.config.CinemaProperties;
import com.koda.kodacinema.common.aspect.TrackExecutionTime;
import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.movie.service.MovieService;
import com.koda.kodacinema.showtime.dto.ShowtimeDto;
import com.koda.kodacinema.showtime.dto.ShowtimeSeatDto;
import com.koda.kodacinema.showtime.exception.ShowtimeNotFoundException;
import com.koda.kodacinema.showtime.exception.ShowtimeRuleViolationException;
import com.koda.kodacinema.showtime.exception.ShowtimeSeatNotFoundException;
import com.koda.kodacinema.showtime.exception.ShowtimeSeatRuleViolationException;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.showtime.repository.ShowtimeRepository;
import com.koda.kodacinema.showtime.repository.ShowtimeSeatRepository;
import com.koda.kodacinema.studio.exception.StudioNotFoundException;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.repository.StudioRepository;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShowtimeService {

  private static final int DEFAULT_CLEANING_BUFFER_MINUTES = 15;
  private static final int DEFAULT_HOLD_MINUTES = 10;
  private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
      "id", "startTime", "endTime", "basePrice", "status", "createdAt");

  private final ShowtimeRepository showtimeRepository;
  private final ShowtimeSeatRepository showtimeSeatRepository;
  private final MovieService movieService;
  private final StudioRepository studioRepository;
  private final SeatRepository seatRepository;
  private final CinemaProperties cinemaProperties;

  @TrackExecutionTime
  @Transactional(readOnly = true)
  public Page<ShowtimeDto.SummaryProjection> findAll(
      Long movieId,
      Long cinemaId,
      Long studioId,
      String city,
      Studio.StudioType studioType,
      Showtime.ShowtimeStatus status,
      OffsetDateTime fromTime,
      OffsetDateTime toTime,
      Pageable pageable) {
    validateSortFields(pageable.getSort());
    int maxPageSize = cinemaProperties != null ? cinemaProperties.maxPageSize() : 100;
    Pageable safePageable = PageRequest.of(
        pageable.getPageNumber(),
        Math.min(pageable.getPageSize(), maxPageSize),
        pageable.getSort());

    String normalizedCity = (city != null && !city.isBlank()) ? city.trim().toLowerCase() : null;
    OffsetDateTime effectiveFrom = fromTime != null
        ? fromTime
        : OffsetDateTime.of(1970, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
    OffsetDateTime effectiveTo = toTime != null
        ? toTime
        : OffsetDateTime.of(2999, 12, 31, 23, 59, 59, 0, ZoneOffset.UTC);

    if (effectiveFrom.isAfter(effectiveTo)) {
      throw new ShowtimeRuleViolationException("Parameter fromTime tidak boleh melebihi toTime");
    }

    return showtimeRepository.searchShowtimeSummaries(
        movieId,
        cinemaId,
        studioId,
        normalizedCity,
        studioType,
        status,
        effectiveFrom,
        effectiveTo,
        safePageable);
  }

  @Transactional(readOnly = true)
  public ShowtimeDto.DetailResponse findById(Long id) {
    Showtime showtime = getShowtimeWithDetails(id);
    long totalSeats = showtimeSeatRepository.countByShowtimeId(id);
    long availableSeats = showtimeSeatRepository.countByShowtimeIdAndStatus(
        id, ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
    return ShowtimeDto.DetailResponse.from(showtime, totalSeats, availableSeats);
  }

  @TrackExecutionTime
  @Transactional
  public ShowtimeDto.DetailResponse create(ShowtimeDto.CreateRequest request) {
    // 1. Pastikan Movie tersedia dan aktif
    Movie movie = resolveAvailableMovie(request.movieId());

    // 2. Kunci row Studio (pessimistic write) & pastikan Studio + Cinema aktif
    Studio studio = resolveAvailableStudioWithLock(request.studioId());

    // 3. Pastikan Studio memiliki kursi aktif untuk dijadikan Seat Inventory
    List<Seat> activeSeats = seatRepository
        .findByStudioIdAndIsActiveTrueOrderByRowLabelAscSeatNumberAsc(studio.getId());
    if (activeSeats.isEmpty()) {
      throw new ShowtimeRuleViolationException(
          "Studio " + studio.getName() + " belum memiliki kursi aktif untuk dijadwalkan");
    }

    // 4. Validasi durasi & pastikan jadwal tidak bertabrakan di Studio yang sama
    OffsetDateTime resolvedEndTime = resolveAndValidateEndTime(request.startTime(), request.endTime(), movie);
    if (showtimeRepository.existsOverlappingShowtime(studio.getId(), request.startTime(), resolvedEndTime)) {
      throw new ShowtimeRuleViolationException(
          "Jadwal tayang bertabrakan dengan jadwal lain yang sudah ada pada studio " + studio.getName());
    }

    // 5. Simpan Showtime
    Showtime showtime = Showtime.builder()
        .movie(movie)
        .studio(studio)
        .startTime(request.startTime())
        .endTime(resolvedEndTime)
        .basePrice(request.basePrice())
        .status(Showtime.ShowtimeStatus.SCHEDULED)
        .build();
    Showtime savedShowtime = showtimeRepository.save(showtime);

    // 6. Generate Seat Inventory untuk semua kursi aktif studio secara atomik dalam
    // @Transactional
    List<ShowtimeSeat> seatInventory = activeSeats.stream()
        .map(seat -> ShowtimeSeat.builder()
            .showtime(savedShowtime)
            .seat(seat)
            .price(calculateSeatPrice(request.basePrice(), seat.getSeatType()))
            .status(ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE)
            .build())
        .toList();

    showtimeSeatRepository.saveAll(seatInventory);

    return ShowtimeDto.DetailResponse.from(savedShowtime, seatInventory.size(), seatInventory.size());
  }

  @Transactional
  public ShowtimeDto.DetailResponse reschedule(Long id, ShowtimeDto.RescheduleRequest request) {
    Showtime showtime = getShowtimeWithDetails(id);
    if (showtime.getStatus() == Showtime.ShowtimeStatus.CANCELLED
        || showtime.getStatus() == Showtime.ShowtimeStatus.COMPLETED) {
      throw new ShowtimeRuleViolationException(
          "Jadwal dengan status " + showtime.getStatus() + " tidak dapat dijadwalkan ulang");
    }

    Movie movie = resolveAvailableMovie(request.movieId());
    Studio targetStudio = resolveAvailableStudioWithLock(request.studioId());

    if (!showtime.getStudio().getId().equals(targetStudio.getId())) {
      long nonAvailableCount = showtimeSeatRepository.countByShowtimeId(id)
          - showtimeSeatRepository.countByShowtimeIdAndStatus(id, ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
      if (nonAvailableCount > 0) {
        throw new ShowtimeRuleViolationException(
            "Studio tidak dapat dipindahkan karena sudah ada kursi yang dipesan/direservasi");
      }
    }

    OffsetDateTime resolvedEndTime = resolveAndValidateEndTime(request.startTime(), request.endTime(), movie);
    if (showtimeRepository.existsOverlappingShowtimeExcludingId(
        targetStudio.getId(), id, request.startTime(), resolvedEndTime)) {
      throw new ShowtimeRuleViolationException(
          "Jadwal tayang bertabrakan dengan jadwal lain yang sudah ada pada studio " + targetStudio.getName());
    }

    showtime.setMovie(movie);
    showtime.setStudio(targetStudio);
    showtime.setStartTime(request.startTime());
    showtime.setEndTime(resolvedEndTime);
    showtime.setBasePrice(request.basePrice());

    Showtime updated = showtimeRepository.save(showtime);
    long totalSeats = showtimeSeatRepository.countByShowtimeId(id);
    long availableSeats = showtimeSeatRepository.countByShowtimeIdAndStatus(
        id, ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
    return ShowtimeDto.DetailResponse.from(updated, totalSeats, availableSeats);
  }

  @Transactional
  public ShowtimeDto.DetailResponse updateStatus(Long id, ShowtimeDto.StatusRequest request) {
    Showtime showtime = getShowtimeWithDetails(id);
    showtime.setStatus(request.status());
    Showtime updated = showtimeRepository.save(showtime);

    long totalSeats = showtimeSeatRepository.countByShowtimeId(id);
    long availableSeats = showtimeSeatRepository.countByShowtimeIdAndStatus(
        id, ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
    return ShowtimeDto.DetailResponse.from(updated, totalSeats, availableSeats);
  }

  @Transactional(readOnly = true)
  public ShowtimeSeatDto.AvailabilitySummaryResponse getSeatAvailability(
      Long showtimeId,
      ShowtimeSeat.SeatAvailabilityStatus status,
      Seat.SeatType seatType) {
    getShowtimeWithDetails(showtimeId);

    List<ShowtimeSeatDto.SeatAvailabilityProjection> seats = showtimeSeatRepository
        .findSeatAvailabilityByShowtimeId(showtimeId, status, seatType);

    long total = showtimeSeatRepository.countByShowtimeId(showtimeId);
    long available = showtimeSeatRepository.countByShowtimeIdAndStatus(
        showtimeId, ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE);
    long reserved = showtimeSeatRepository.countByShowtimeIdAndStatus(
        showtimeId, ShowtimeSeat.SeatAvailabilityStatus.RESERVED);
    long booked = showtimeSeatRepository.countByShowtimeIdAndStatus(
        showtimeId, ShowtimeSeat.SeatAvailabilityStatus.BOOKED);
    long blocked = showtimeSeatRepository.countByShowtimeIdAndStatus(
        showtimeId, ShowtimeSeat.SeatAvailabilityStatus.BLOCKED);

    return new ShowtimeSeatDto.AvailabilitySummaryResponse(
        showtimeId, total, available, reserved, booked, blocked, seats);
  }

  @Transactional
  public List<ShowtimeSeatDto.SeatAvailabilityProjection> reserveSeats(
      Long showtimeId,
      ShowtimeSeatDto.ReserveSeatsRequest request) {
    Showtime showtime = getShowtimeWithDetails(showtimeId);
    if (showtime.getStatus() != Showtime.ShowtimeStatus.SCHEDULED) {
      throw new ShowtimeSeatRuleViolationException(
          "Reservasi kursi hanya dapat dilakukan untuk jadwal berstatus SCHEDULED");
    }

    List<ShowtimeSeat> targetSeats = showtimeSeatRepository.findByShowtimeIdAndIdIn(
        showtimeId, request.showtimeSeatIds());
    if (targetSeats.size() != request.showtimeSeatIds().stream().distinct().count()) {
      throw new ShowtimeSeatNotFoundException(
          "Sebagian atau seluruh ID kursi tidak ditemukan pada jadwal tayang " + showtimeId);
    }

    int holdMinutes = request.holdMinutes() != null ? request.holdMinutes() : DEFAULT_HOLD_MINUTES;
    OffsetDateTime reservedUntil = OffsetDateTime.now().plusMinutes(holdMinutes);

    for (ShowtimeSeat seat : targetSeats) {
      if (seat.getStatus() != ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE) {
        throw new ShowtimeSeatRuleViolationException(
            "Kursi " + seat.getSeat().getSeatNumber() + " tidak tersedia (status: " + seat.getStatus() + ")");
      }
      seat.setStatus(ShowtimeSeat.SeatAvailabilityStatus.RESERVED);
      seat.setReservedUntil(reservedUntil);
    }

    List<ShowtimeSeat> saved = showtimeSeatRepository.saveAll(targetSeats);
    return saved.stream()
        .map(ss -> new ShowtimeSeatDto.SeatAvailabilityProjection(
            ss.getId(),
            ss.getSeat().getId(),
            ss.getSeat().getRowLabel(),
            ss.getSeat().getSeatNumber(),
            ss.getSeat().getSeatType(),
            ss.getPrice(),
            ss.getStatus(),
            ss.getReservedUntil()))
        .toList();
  }

  @Transactional
  public ShowtimeSeatDto.SeatAvailabilityProjection updateSeatStatus(
      Long showtimeId,
      Long showtimeSeatId,
      ShowtimeSeatDto.UpdateStatusRequest request) {
    ShowtimeSeat showtimeSeat = showtimeSeatRepository.findWithSeatByIdAndShowtimeId(showtimeSeatId, showtimeId)
        .orElseThrow(() -> new ShowtimeSeatNotFoundException(
            "Kursi jadwal dengan ID " + showtimeSeatId + " tidak ditemukan pada showtime " + showtimeId));

    showtimeSeat.setStatus(request.status());
    if (request.status() != ShowtimeSeat.SeatAvailabilityStatus.RESERVED) {
      showtimeSeat.setReservedUntil(null);
    } else if (showtimeSeat.getReservedUntil() == null) {
      showtimeSeat.setReservedUntil(OffsetDateTime.now().plusMinutes(DEFAULT_HOLD_MINUTES));
    }

    ShowtimeSeat saved = showtimeSeatRepository.save(showtimeSeat);
    return new ShowtimeSeatDto.SeatAvailabilityProjection(
        saved.getId(),
        saved.getSeat().getId(),
        saved.getSeat().getRowLabel(),
        saved.getSeat().getSeatNumber(),
        saved.getSeat().getSeatType(),
        saved.getPrice(),
        saved.getStatus(),
        saved.getReservedUntil());
  }

  public Showtime getShowtimeWithDetails(Long id) {
    return showtimeRepository.findWithDetailsById(id)
        .orElseThrow(() -> new ShowtimeNotFoundException("Showtime dengan ID " + id + " tidak ditemukan"));
  }

  private Movie resolveAvailableMovie(Long movieId) {
    Movie movie = movieService.getMovieEntity(movieId);
    if (!movie.isAvailableForScheduling()) {
      throw new ShowtimeRuleViolationException(
          "Film '" + movie.getTitle() + "' tidak tersedia untuk dijadwalkan (status: " + movie.getStatus() + ")");
    }
    return movie;
  }

  private Studio resolveAvailableStudioWithLock(Long studioId) {
    Studio studio = studioRepository.findByIdForUpdate(studioId)
        .orElseThrow(() -> new StudioNotFoundException("Studio dengan ID " + studioId + " tidak ditemukan"));
    if (!Boolean.TRUE.equals(studio.getIsActive())) {
      throw new ShowtimeRuleViolationException("Studio tujuan sedang tidak aktif");
    }
    if (!Boolean.TRUE.equals(studio.getCinema().getIsActive())) {
      throw new ShowtimeRuleViolationException("Cinema dari studio tujuan sedang tidak aktif");
    }
    return studio;
  }

  private OffsetDateTime resolveAndValidateEndTime(
      OffsetDateTime startTime,
      OffsetDateTime requestedEndTime,
      Movie movie) {
    OffsetDateTime minimumEndTime = startTime.plusMinutes(movie.getDurationMinutes());
    if (requestedEndTime == null) {
      return minimumEndTime.plusMinutes(DEFAULT_CLEANING_BUFFER_MINUTES);
    }
    if (!requestedEndTime.isAfter(startTime)) {
      throw new ShowtimeRuleViolationException("Waktu selesai tayang (endTime) harus setelah waktu mulai (startTime)");
    }
    if (requestedEndTime.isBefore(minimumEndTime)) {
      throw new ShowtimeRuleViolationException(
          "Durasi jadwal tayang lebih singkat dari durasi film (" + movie.getDurationMinutes() + " menit)");
    }
    return requestedEndTime;
  }

  private BigDecimal calculateSeatPrice(BigDecimal basePrice, Seat.SeatType seatType) {
    return switch (seatType) {
      case VIP -> basePrice.add(BigDecimal.valueOf(25000));
      case SWEETBOX -> basePrice.multiply(BigDecimal.valueOf(2));
      case REGULAR, DISABLED_ACCESS -> basePrice;
    };
  }

  private void validateSortFields(Sort sort) {
    for (Sort.Order order : sort) {
      if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
        throw new ShowtimeRuleViolationException(
            "Field sorting tidak didukung: " + order.getProperty() + ". Pilihan valid: " + ALLOWED_SORT_FIELDS);
      }
    }
  }
}