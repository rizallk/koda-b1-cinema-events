package com.koda.kodacinema.showtime.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.koda.kodacinema.showtime.dto.ShowtimeSeatDto;
import com.koda.kodacinema.showtime.model.ShowtimeSeat;
import com.koda.kodacinema.studio.seat.model.Seat;

import jakarta.persistence.LockModeType;

public interface ShowtimeSeatRepository extends JpaRepository<ShowtimeSeat, Long> {

  @EntityGraph(attributePaths = { "seat" })
  Optional<ShowtimeSeat> findWithSeatByIdAndShowtimeId(Long id, Long showtimeId);

  @EntityGraph(attributePaths = { "seat" })
  List<ShowtimeSeat> findByShowtimeIdAndIdIn(Long showtimeId, List<Long> ids);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT ss FROM ShowtimeSeat ss JOIN FETCH ss.seat WHERE ss.id IN :ids AND ss.showtime.id = :showtimeId")
  List<ShowtimeSeat> findWithLockByIdInAndShowtimeId(@Param("ids") List<Long> ids,
      @Param("showtimeId") Long showtimeId);

  long countByShowtimeId(Long showtimeId);

  long countByShowtimeIdAndStatus(Long showtimeId, ShowtimeSeat.SeatAvailabilityStatus status);

  boolean existsBySeatId(Long seatId);

  // JPQL DTO Projection untuk denah kursi & status ketersediaan tanpa N+1 query
  @Query("""
      SELECT new com.koda.kodacinema.showtime.dto.ShowtimeSeatDto$SeatAvailabilityProjection(
          ss.id,
          seat.id,
          seat.rowLabel,
          seat.seatNumber,
          seat.seatType,
      ss.price,
          ss.status,
          ss.reservedUntil
      )
      FROM ShowtimeSeat ss
      JOIN ss.seat seat
      WHERE ss.showtime.id = :showtimeId
        AND (:status IS NULL OR ss.status = :status)
        AND (:seatType IS NULL OR seat.seatType = :seatType)
      ORDER BY seat.rowLabel ASC, seat.seatNumber ASC
      """)
  List<ShowtimeSeatDto.SeatAvailabilityProjection> findSeatAvailabilityByShowtimeId(
      @Param("showtimeId") Long showtimeId,
      @Param("status") ShowtimeSeat.SeatAvailabilityStatus status,
      @Param("seatType") Seat.SeatType seatType);
}