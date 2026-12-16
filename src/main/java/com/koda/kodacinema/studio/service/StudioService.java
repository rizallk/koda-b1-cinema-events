package com.koda.kodacinema.studio.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.cinema.config.CinemaProperties;
import com.koda.kodacinema.cinema.exception.CinemaNotFoundException;
import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.cinema.repository.CinemaRepository;
import com.koda.kodacinema.studio.dto.StudioDto;
import com.koda.kodacinema.studio.exception.StudioNotFoundException;
import com.koda.kodacinema.studio.exception.StudioRuleViolationException;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.repository.StudioRepository;
import com.koda.kodacinema.studio.seat.repository.SeatRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StudioService {

  private final StudioRepository studioRepository;
  private final CinemaRepository cinemaRepository;
  private final SeatRepository seatRepository;
  private final CinemaProperties cinemaProperties;

  @Transactional(readOnly = true)
  public Page<StudioDto.Response> findAll(
      Long cinemaId,
      Studio.StudioType studioType,
      String name,
      boolean activeOnly,
      Pageable pageable) {
    int maxPageSize = cinemaProperties != null ? cinemaProperties.maxPageSize() : 100;
    Pageable safePageable = PageRequest.of(
        pageable.getPageNumber(),
        Math.min(pageable.getPageSize(), maxPageSize),
        pageable.getSort());

    Page<Studio> page;
    if (cinemaId != null && studioType != null) {
      page = activeOnly
          ? studioRepository.findByCinemaIdAndStudioTypeAndIsActiveTrue(cinemaId, studioType, safePageable)
          : studioRepository.findByCinemaIdAndStudioType(cinemaId, studioType, safePageable);
    } else if (cinemaId != null) {
      page = activeOnly
          ? studioRepository.findByCinemaIdAndIsActiveTrue(cinemaId, safePageable)
          : studioRepository.findByCinemaId(cinemaId, safePageable);
    } else if (studioType != null) {
      page = studioRepository.findByStudioType(studioType, safePageable);
    } else if (name != null && !name.isBlank()) {
      page = studioRepository.findByNameContainingIgnoreCase(name.trim(), safePageable);
    } else {
      page = activeOnly
          ? studioRepository.findByIsActiveTrue(safePageable)
          : studioRepository.findAll(safePageable);
    }

    return page.map(StudioDto.Response::from);
  }

  @Transactional(readOnly = true)
  public StudioDto.Response findById(Long id) {
    return StudioDto.Response.from(getStudioWithCinema(id));
  }

  @Transactional
  public StudioDto.Response create(StudioDto.CreateRequest request) {
    Cinema cinema = resolveActiveCinema(request.cinemaId());
    String normalizedCode = request.code().trim().toUpperCase();

    if (studioRepository.existsByCinemaIdAndCode(cinema.getId(), normalizedCode)) {
      throw new StudioRuleViolationException(
          "Kode studio " + normalizedCode + " sudah digunakan pada cinema " + cinema.getName());
    }

    Studio studio = Studio.builder()
        .cinema(cinema)
        .code(normalizedCode)
        .name(request.name().trim())
        .studioType(request.studioType())
        .capacity(request.capacity())
        .isActive(true)
        .build();

    return StudioDto.Response.from(studioRepository.save(studio));
  }

  @Transactional
  public StudioDto.Response update(Long id, StudioDto.UpdateRequest request) {
    Studio studio = getStudioWithCinema(id);
    Cinema cinema = resolveActiveCinema(request.cinemaId());
    String normalizedCode = request.code().trim().toUpperCase();

    if (studioRepository.existsByCinemaIdAndCodeAndIdNot(cinema.getId(), normalizedCode, id)) {
      throw new StudioRuleViolationException(
          "Kode studio " + normalizedCode + " sudah digunakan pada cinema " + cinema.getName());
    }

    long currentSeatCount = seatRepository.countByStudioId(id);
    if (request.capacity() < currentSeatCount) {
      throw new StudioRuleViolationException(
          "Kapasitas studio tidak boleh lebih kecil dari jumlah kursi terdaftar (" + currentSeatCount + ")");
    }

    studio.setCinema(cinema);
    studio.setCode(normalizedCode);
    studio.setName(request.name().trim());
    studio.setStudioType(request.studioType());
    studio.setCapacity(request.capacity());

    return StudioDto.Response.from(studioRepository.save(studio));
  }

  @Transactional
  public StudioDto.Response updateStatus(Long id, StudioDto.StatusRequest request) {
    Studio studio = getStudioWithCinema(id);
    studio.setIsActive(request.isActive());
    return StudioDto.Response.from(studioRepository.save(studio));
  }

  @Transactional
  public void delete(Long id) {
    Studio studio = studioRepository.findById(id)
        .orElseThrow(() -> new StudioNotFoundException("Studio dengan ID " + id + " tidak ditemukan"));
    if (seatRepository.existsByStudioId(id)) {
      throw new StudioRuleViolationException("Studio tidak dapat dihapus karena masih memiliki kursi terdaftar");
    }
    studioRepository.delete(studio);
  }

  public Studio getStudioWithCinema(Long id) {
    return studioRepository.findWithCinemaById(id)
        .orElseThrow(() -> new StudioNotFoundException("Studio dengan ID " + id + " tidak ditemukan"));
  }

  private Cinema resolveActiveCinema(Long cinemaId) {
    Cinema cinema = cinemaRepository.findById(cinemaId)
        .orElseThrow(() -> new CinemaNotFoundException("Cinema dengan ID " + cinemaId + " tidak ditemukan"));
    if (!Boolean.TRUE.equals(cinema.getIsActive())) {
      throw new StudioRuleViolationException("Cinema tujuan sedang tidak aktif");
    }
    return cinema;
  }
}