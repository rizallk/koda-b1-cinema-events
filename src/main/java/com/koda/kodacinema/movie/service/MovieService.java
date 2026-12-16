package com.koda.kodacinema.movie.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodacinema.cinema.config.CinemaProperties;
import com.koda.kodacinema.movie.dto.MovieDto;
import com.koda.kodacinema.movie.exception.MovieNotFoundException;
import com.koda.kodacinema.movie.exception.MovieRuleViolationException;
import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.movie.repository.MovieRepository;
import com.koda.kodacinema.showtime.repository.ShowtimeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MovieService {

  private final MovieRepository movieRepository;
  private final ShowtimeRepository showtimeRepository;
  private final CinemaProperties cinemaProperties;

  @Transactional(readOnly = true)
  public Page<MovieDto.Response> findAll(
      Movie.MovieStatus status,
      String title,
      String genre,
      boolean activeOnly,
      Pageable pageable) {
    int maxPageSize = cinemaProperties != null ? cinemaProperties.maxPageSize() : 100;
    Pageable safePageable = PageRequest.of(
        pageable.getPageNumber(),
        Math.min(pageable.getPageSize(), maxPageSize),
        pageable.getSort());

    Page<Movie> page;
    if (status != null) {
      page = activeOnly
          ? movieRepository.findByStatusAndIsActiveTrue(status, safePageable)
          : movieRepository.findByStatus(status, safePageable);
    } else if (title != null && !title.isBlank()) {
      page = movieRepository.findByTitleContainingIgnoreCase(title.trim(), safePageable);
    } else if (genre != null && !genre.isBlank()) {
      page = movieRepository.findByGenreIgnoreCase(genre.trim(), safePageable);
    } else {
      page = activeOnly
          ? movieRepository.findByIsActiveTrue(safePageable)
          : movieRepository.findAll(safePageable);
    }

    return page.map(MovieDto.Response::from);
  }

  @Transactional(readOnly = true)
  public MovieDto.Response findById(Long id) {
    return MovieDto.Response.from(getMovieEntity(id));
  }

  @Transactional
  public MovieDto.Response create(MovieDto.CreateRequest request) {
    String normalizedCode = request.code().trim().toUpperCase();
    if (movieRepository.existsByCode(normalizedCode)) {
      throw new MovieRuleViolationException("Kode film sudah digunakan: " + normalizedCode);
    }

    Movie movie = Movie.builder()
        .code(normalizedCode)
        .title(request.title().trim())
        .synopsis(request.synopsis() != null ? request.synopsis().trim() : null)
        .genre(request.genre().trim())
        .durationMinutes(request.durationMinutes())
        .ageRating(request.ageRating())
        .releaseDate(request.releaseDate())
        .posterUrl(request.posterUrl() != null ? request.posterUrl().trim() : null)
        .status(request.status())
        .isActive(true)
        .build();

    return MovieDto.Response.from(movieRepository.save(movie));
  }

  @Transactional
  public MovieDto.Response update(Long id, MovieDto.UpdateRequest request) {
    Movie movie = getMovieEntity(id);
    String normalizedCode = request.code().trim().toUpperCase();
    if (movieRepository.existsByCodeAndIdNot(normalizedCode, id)) {
      throw new MovieRuleViolationException("Kode film sudah digunakan: " + normalizedCode);
    }

    movie.setCode(normalizedCode);
    movie.setTitle(request.title().trim());
    movie.setSynopsis(request.synopsis() != null ? request.synopsis().trim() : null);
    movie.setGenre(request.genre().trim());
    movie.setDurationMinutes(request.durationMinutes());
    movie.setAgeRating(request.ageRating());
    movie.setReleaseDate(request.releaseDate());
    movie.setPosterUrl(request.posterUrl() != null ? request.posterUrl().trim() : null);
    movie.setStatus(request.status());

    return MovieDto.Response.from(movieRepository.save(movie));
  }

  @Transactional
  public MovieDto.Response updateStatus(Long id, MovieDto.StatusRequest request) {
    Movie movie = getMovieEntity(id);
    movie.setStatus(request.status());
    movie.setIsActive(request.isActive());
    return MovieDto.Response.from(movieRepository.save(movie));
  }

  @Transactional
  public void delete(Long id) {
    Movie movie = getMovieEntity(id);
    if (showtimeRepository.existsByMovieId(id)) {
      throw new MovieRuleViolationException("Film tidak dapat dihapus karena sudah memiliki jadwal tayang");
    }
    movieRepository.delete(movie);
  }

  public Movie getMovieEntity(Long id) {
    return movieRepository.findById(id)
        .orElseThrow(() -> new MovieNotFoundException("Film dengan ID " + id + " tidak ditemukan"));
  }
}