package com.koda.kodacinema.cinema.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.studio.repository.StudioRepository;
import com.koda.kodacinema.cinema.config.CinemaProperties;
import com.koda.kodacinema.cinema.dto.CinemaDto;
import com.koda.kodacinema.cinema.exception.CinemaNotFoundException;
import com.koda.kodacinema.cinema.exception.CinemaRuleViolationException;
import com.koda.kodacinema.cinema.model.Cinema;
import com.koda.kodacinema.cinema.repository.CinemaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CinemaService {

  private final CinemaRepository cinemaRepository;
  private final StudioRepository studioRepository;
  private final CinemaProperties cinemaProperties;

  @Transactional(readOnly = true)
  public Page<CinemaDto.Response> findAll(String city, String name, boolean activeOnly, Pageable pageable) {
    int maxPageSize = cinemaProperties != null ? cinemaProperties.maxPageSize() : 100;
    Pageable safePageable = PageRequest.of(
        pageable.getPageNumber(),
        Math.min(pageable.getPageSize(), maxPageSize),
        pageable.getSort());

    boolean hasCity = city != null && !city.isBlank();
    boolean hasName = name != null && !name.isBlank();

    Page<Cinema> page;
    if (hasCity && hasName) {
      page = cinemaRepository.findByCityIgnoreCaseAndNameContainingIgnoreCase(city.trim(), name.trim(), safePageable);
    } else if (hasCity) {
      page = activeOnly
          ? cinemaRepository.findByCityIgnoreCaseAndIsActiveTrue(city.trim(), safePageable)
          : cinemaRepository.findByCityIgnoreCase(city.trim(), safePageable);
    } else if (hasName) {
      page = cinemaRepository.findByNameContainingIgnoreCase(name.trim(), safePageable);
    } else {
      page = activeOnly
          ? cinemaRepository.findAllByIsActiveTrue(safePageable)
          : cinemaRepository.findAll(safePageable);
    }

    return page.map(CinemaDto.Response::from);
  }

  @Transactional(readOnly = true)
  public CinemaDto.Response findById(Long id) {
    return CinemaDto.Response.from(getCinemaEntity(id));
  }

  @Transactional
  public CinemaDto.Response create(CinemaDto.CreateRequest request) {
    String normalizedCode = request.code().trim().toUpperCase();
    if (cinemaRepository.existsByCode(normalizedCode)) {
      throw new CinemaRuleViolationException("Kode cinema sudah digunakan: " + normalizedCode);
    }

    Cinema cinema = Cinema.builder()
        .code(normalizedCode)
        .name(request.name().trim())
        .city(request.city().trim())
        .address(request.address().trim())
        .phone(request.phone() != null ? request.phone().trim() : null)
        .isActive(true)
        .build();

    return CinemaDto.Response.from(cinemaRepository.save(cinema));
  }

  @Transactional
  public CinemaDto.Response update(Long id, CinemaDto.UpdateRequest request) {
    Cinema cinema = getCinemaEntity(id);
    String normalizedCode = request.code().trim().toUpperCase();
    if (cinemaRepository.existsByCodeAndIdNot(normalizedCode, id)) {
      throw new CinemaRuleViolationException("Kode cinema sudah digunakan: " + normalizedCode);
    }

    cinema.setCode(normalizedCode);
    cinema.setName(request.name().trim());
    cinema.setCity(request.city().trim());
    cinema.setAddress(request.address().trim());
    cinema.setPhone(request.phone() != null ? request.phone().trim() : null);

    return CinemaDto.Response.from(cinemaRepository.save(cinema));
  }

  @Transactional
  public CinemaDto.Response updateStatus(Long id, CinemaDto.StatusRequest request) {
    Cinema cinema = getCinemaEntity(id);
    cinema.setIsActive(request.isActive());
    return CinemaDto.Response.from(cinemaRepository.save(cinema));
  }

  @Transactional
  public void delete(Long id) {
    Cinema cinema = getCinemaEntity(id);
    if (studioRepository.existsByCinemaId(id)) {
      throw new CinemaRuleViolationException("Cinema tidak dapat dihapus karena masih memiliki studio terkait");
    }
    cinemaRepository.delete(cinema);
  }

  public Cinema getCinemaEntity(Long id) {
    return cinemaRepository.findById(id)
        .orElseThrow(() -> new CinemaNotFoundException("Cinema dengan ID " + id + " tidak ditemukan"));
  }
}