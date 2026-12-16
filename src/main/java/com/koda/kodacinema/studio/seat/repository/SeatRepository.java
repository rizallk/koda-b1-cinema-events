package com.koda.kodacinema.studio.seat.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodacinema.studio.seat.model.Seat;

public interface SeatRepository extends JpaRepository<Seat, Long> {

  @EntityGraph(attributePaths = "studio")
  List<Seat> findByStudioIdOrderByRowLabelAscSeatNumberAsc(Long studioId);

  @EntityGraph(attributePaths = "studio")
  List<Seat> findByStudioIdAndIsActiveTrueOrderByRowLabelAscSeatNumberAsc(Long studioId);

  @EntityGraph(attributePaths = "studio")
  List<Seat> findByStudioIdAndSeatTypeOrderByRowLabelAscSeatNumberAsc(Long studioId, Seat.SeatType seatType);

  @EntityGraph(attributePaths = "studio")
  List<Seat> findByStudioIdAndSeatTypeAndIsActiveTrueOrderByRowLabelAscSeatNumberAsc(
      Long studioId,
      Seat.SeatType seatType);

  @EntityGraph(attributePaths = "studio")
  List<Seat> findByStudioIdAndRowLabelIgnoreCaseOrderBySeatNumberAsc(Long studioId, String rowLabel);

  @EntityGraph(attributePaths = "studio")
  List<Seat> findByStudioIdAndSeatNumberContainingIgnoreCaseOrderBySeatNumberAsc(Long studioId, String seatNumber);

  @EntityGraph(attributePaths = "studio")
  Optional<Seat> findWithStudioByIdAndStudioId(Long id, Long studioId);

  boolean existsByStudioId(Long studioId);

  boolean existsByStudioIdAndSeatNumber(Long studioId, String seatNumber);

  long countByStudioId(Long studioId);
}