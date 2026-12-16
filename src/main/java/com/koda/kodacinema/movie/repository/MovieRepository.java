package com.koda.kodacinema.movie.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodacinema.movie.model.Movie;

public interface MovieRepository extends JpaRepository<Movie, Long> {

  boolean existsByCode(String code);

  boolean existsByCodeAndIdNot(String code, Long id);

  Page<Movie> findByIsActiveTrue(Pageable pageable);

  Page<Movie> findByStatus(Movie.MovieStatus status, Pageable pageable);

  Page<Movie> findByStatusAndIsActiveTrue(Movie.MovieStatus status, Pageable pageable);

  Page<Movie> findByTitleContainingIgnoreCase(String title, Pageable pageable);

  Page<Movie> findByGenreIgnoreCase(String genre, Pageable pageable);
}