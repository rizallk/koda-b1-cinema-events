package com.koda.kodacinema.studio.seat.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.seat.dto.SeatDto;
import com.koda.kodacinema.studio.seat.exception.SeatNotFoundException;
import com.koda.kodacinema.studio.seat.exception.SeatRuleViolationException;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;
import com.koda.kodacinema.studio.service.StudioService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SeatService {

  private final SeatRepository seatRepository;
  private final StudioService studioService;

  @Transactional(readOnly = true)
  public List<SeatDto.Response> findByStudio(
      Long studioId,
      Seat.SeatType seatType,
      String rowLabel,
      String seatNumber,
      boolean activeOnly) {
    studioService.getStudioWithCinema(studioId);

    List<Seat> seats;
    if (seatType != null) {
      seats = activeOnly
          ? seatRepository.findByStudioIdAndSeatTypeAndIsActiveTrueOrderByRowLabelAscSeatNumberAsc(studioId, seatType)
          : seatRepository.findByStudioIdAndSeatTypeOrderByRowLabelAscSeatNumberAsc(studioId, seatType);
    } else if (rowLabel != null && !rowLabel.isBlank()) {
      seats = seatRepository.findByStudioIdAndRowLabelIgnoreCaseOrderBySeatNumberAsc(studioId, rowLabel.trim());
    } else if (seatNumber != null && !seatNumber.isBlank()) {
      seats = seatRepository.findByStudioIdAndSeatNumberContainingIgnoreCaseOrderBySeatNumberAsc(
          studioId, seatNumber.trim());
    } else {
      seats = activeOnly
          ? seatRepository.findByStudioIdAndIsActiveTrueOrderByRowLabelAscSeatNumberAsc(studioId)
          : seatRepository.findByStudioIdOrderByRowLabelAscSeatNumberAsc(studioId);
    }

    return seats.stream().map(SeatDto.Response::from).toList();
  }

  @Transactional
  public SeatDto.Response create(Long studioId, SeatDto.CreateRequest request) {
    Studio studio = resolveActiveStudio(studioId);
    long existingCount = seatRepository.countByStudioId(studioId);
    if (existingCount + 1 > studio.getCapacity()) {
      throw new SeatRuleViolationException(
          "Penambahan kursi melebihi kapasitas maksimal studio (" + studio.getCapacity() + ")");
    }

    String normalizedRow = request.rowLabel().trim().toUpperCase();
    String normalizedSeatNumber = request.seatNumber().trim().toUpperCase();

    if (seatRepository.existsByStudioIdAndSeatNumber(studioId, normalizedSeatNumber)) {
      throw new SeatRuleViolationException(
          "Nomor kursi " + normalizedSeatNumber + " sudah terdaftar pada studio " + studio.getName());
    }

    Seat seat = Seat.builder()
        .studio(studio)
        .rowLabel(normalizedRow)
        .seatNumber(normalizedSeatNumber)
        .seatType(request.seatType())
        .isActive(true)
        .build();

    return SeatDto.Response.from(seatRepository.save(seat));
  }

  @Transactional
  public List<SeatDto.Response> createBulk(Long studioId, SeatDto.BulkCreateRequest request) {
    Studio studio = resolveActiveStudio(studioId);
    long existingCount = seatRepository.countByStudioId(studioId);
    if (existingCount + request.seats().size() > studio.getCapacity()) {
      throw new SeatRuleViolationException(
          "Total kursi melebihi kapasitas maksimal studio (" + studio.getCapacity() + ")");
    }

    Set<String> seenInPayload = new HashSet<>();
    List<Seat> toSave = new ArrayList<>();

    for (SeatDto.CreateRequest item : request.seats()) {
      String normalizedRow = item.rowLabel().trim().toUpperCase();
      String normalizedSeatNumber = item.seatNumber().trim().toUpperCase();

      if (!seenInPayload.add(normalizedSeatNumber)) {
        throw new SeatRuleViolationException(
            "Terdapat nomor kursi duplikat dalam payload request: " + normalizedSeatNumber);
      }
      if (seatRepository.existsByStudioIdAndSeatNumber(studioId, normalizedSeatNumber)) {
        throw new SeatRuleViolationException(
            "Nomor kursi " + normalizedSeatNumber + " sudah terdaftar pada studio " + studio.getName());
      }

      toSave.add(Seat.builder()
          .studio(studio)
          .rowLabel(normalizedRow)
          .seatNumber(normalizedSeatNumber)
          .seatType(item.seatType())
          .isActive(true)
          .build());
    }

    return seatRepository.saveAll(toSave).stream()
        .map(SeatDto.Response::from)
        .toList();
  }

  @Transactional
  public SeatDto.Response updateStatus(Long studioId, Long seatId, SeatDto.StatusRequest request) {
    Seat seat = seatRepository.findWithStudioByIdAndStudioId(seatId, studioId)
        .orElseThrow(() -> new SeatNotFoundException(
            "Kursi dengan ID " + seatId + " tidak ditemukan pada studio " + studioId));
    seat.setIsActive(request.isActive());
    return SeatDto.Response.from(seatRepository.save(seat));
  }

  @Transactional
  public void delete(Long studioId, Long seatId) {
    Seat seat = seatRepository.findWithStudioByIdAndStudioId(seatId, studioId)
        .orElseThrow(() -> new SeatNotFoundException(
            "Kursi dengan ID " + seatId + " tidak ditemukan pada studio " + studioId));
    seatRepository.delete(seat);
  }

  private Studio resolveActiveStudio(Long studioId) {
    Studio studio = studioService.getStudioWithCinema(studioId);
    if (!Boolean.TRUE.equals(studio.getIsActive())) {
      throw new SeatRuleViolationException("Studio tujuan sedang tidak aktif");
    }
    return studio;
  }
}