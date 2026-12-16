package com.koda.kodacinema.studio.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.koda.kodacinema.studio.model.Studio;

import jakarta.persistence.LockModeType;

public interface StudioRepository extends JpaRepository<Studio, Long> {

  @Override
  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findAll(Pageable pageable);

  @EntityGraph(attributePaths = "cinema")
  Optional<Studio> findWithCinemaById(Long id);

  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findByIsActiveTrue(Pageable pageable);

  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findByCinemaId(Long cinemaId, Pageable pageable);

  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findByCinemaIdAndIsActiveTrue(Long cinemaId, Pageable pageable);

  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findByStudioType(Studio.StudioType studioType, Pageable pageable);

  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findByCinemaIdAndStudioType(Long cinemaId, Studio.StudioType studioType, Pageable pageable);

  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findByCinemaIdAndStudioTypeAndIsActiveTrue(
      Long cinemaId,
      Studio.StudioType studioType,
      Pageable pageable);

  @EntityGraph(attributePaths = "cinema")
  Page<Studio> findByNameContainingIgnoreCase(String name, Pageable pageable);

  boolean existsByCinemaId(Long cinemaId);

  boolean existsByCinemaIdAndCode(Long cinemaId, String code);

  boolean existsByCinemaIdAndCodeAndIdNot(Long cinemaId, String code, Long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT s FROM Studio s JOIN FETCH s.cinema WHERE s.id = :id")
  Optional<Studio> findByIdForUpdate(@Param("id") Long id);
}