package com.koda.kodacinema.showtime.repository;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.koda.kodacinema.showtime.dto.ShowtimeDto;
import com.koda.kodacinema.showtime.model.Showtime;
import com.koda.kodacinema.studio.model.Studio;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

  @EntityGraph(attributePaths = { "movie", "studio", "studio.cinema" })
  Optional<Showtime> findWithDetailsById(Long id);

  boolean existsByMovieId(Long movieId);

  boolean existsByStudioId(Long studioId);

  // Derived Query untuk filtering langsung berdasarkan Studio & Status
  @EntityGraph(attributePaths = { "movie", "studio", "studio.cinema" })
  Page<Showtime> findByStudioIdAndStatus(Long studioId, Showtime.ShowtimeStatus status, Pageable pageable);

  // Derived Query untuk filtering berdasarkan Movie, Status, dan rentang waktu
  // tayang
  @EntityGraph(attributePaths = { "movie", "studio", "studio.cinema" })
  Page<Showtime> findByMovieIdAndStatusAndStartTimeBetween(
      Long movieId,
      Showtime.ShowtimeStatus status,
      OffsetDateTime startFrom,
      OffsetDateTime startTo,
      Pageable pageable);

  // Validasi jadwal tidak bertabrakan pada Studio yang sama: [startTime, endTime)
  @Query("""
      SELECT COUNT(s) > 0 FROM Showtime s
      WHERE s.studio.id = :studioId
        AND s.status <> com.koda.kodacinema.showtime.model.Showtime.ShowtimeStatus.CANCELLED
        AND s.startTime < :endTime
        AND s.endTime > :startTime
      """)
  boolean existsOverlappingShowtime(
      @Param("studioId") Long studioId,
      @Param("startTime") OffsetDateTime startTime,
      @Param("endTime") OffsetDateTime endTime);

  @Query("""
      SELECT COUNT(s) > 0 FROM Showtime s
      WHERE s.studio.id = :studioId
        AND s.id <> :excludeId
        AND s.status <> com.koda.kodacinema.showtime.model.Showtime.ShowtimeStatus.CANCELLED
        AND s.startTime < :endTime
        AND s.endTime > :startTime
      """)
  boolean existsOverlappingShowtimeExcludingId(
      @Param("studioId") Long studioId,
      @Param("excludeId") Long excludeId,
      @Param("startTime") OffsetDateTime startTime,
      @Param("endTime") OffsetDateTime endTime);

  // JPQL Filtering + Pagination + Sorting + DTO Projection (1 query tanpa N+1)
  @Query(value = """
      SELECT new com.koda.kodacinema.showtime.dto.ShowtimeDto$SummaryProjection(
          s.id,
          m.id,
          m.code,
          m.title,
          m.durationMinutes,
          m.ageRating,
          c.id,
          c.name,
          c.city,
          st.id,
          st.code,
          st.name,
          st.studioType,
          s.startTime,
          s.endTime,
          s.basePrice,
          s.status,
          COUNT(ss.id),
          COUNT(CASE WHEN ss.status = com.koda.kodacinema.showtime.model.ShowtimeSeat.SeatAvailabilityStatus.AVAILABLE THEN 1 ELSE NULL END)
      )
      FROM Showtime s
      JOIN s.movie m
      JOIN s.studio st
      JOIN st.cinema c
      LEFT JOIN s.showtimeSeats ss
      WHERE (:movieId IS NULL OR m.id = :movieId)
        AND (:cinemaId IS NULL OR c.id = :cinemaId)
        AND (:studioId IS NULL OR st.id = :studioId)
        AND (:city IS NULL OR LOWER(c.city) = :city)
        AND (:studioType IS NULL OR st.studioType = :studioType)
        AND (:status IS NULL OR s.status = :status)
        AND s.startTime >= :fromTime
        AND s.startTime <= :toTime
      GROUP BY s.id, m.id, m.code, m.title, m.durationMinutes, m.ageRating,
               c.id, c.name, c.city, st.id, st.code, st.name, st.studioType,
               s.startTime, s.endTime, s.basePrice, s.status
      """, countQuery = """
      SELECT COUNT(s.id)
      FROM Showtime s
      JOIN s.movie m
      JOIN s.studio st
      JOIN st.cinema c
      WHERE (:movieId IS NULL OR m.id = :movieId)
        AND (:cinemaId IS NULL OR c.id = :cinemaId)
        AND (:studioId IS NULL OR st.id = :studioId)
        AND (:city IS NULL OR LOWER(c.city) = :city)
        AND (:studioType IS NULL OR st.studioType = :studioType)
        AND (:status IS NULL OR s.status = :status)
        AND s.startTime >= :fromTime
        AND s.startTime <= :toTime
      """)
  Page<ShowtimeDto.SummaryProjection> searchShowtimeSummaries(
      @Param("movieId") Long movieId,
      @Param("cinemaId") Long cinemaId,
      @Param("studioId") Long studioId,
      @Param("city") String city,
      @Param("studioType") Studio.StudioType studioType,
      @Param("status") Showtime.ShowtimeStatus status,
      @Param("fromTime") OffsetDateTime fromTime,
      @Param("toTime") OffsetDateTime toTime,
      Pageable pageable);
}