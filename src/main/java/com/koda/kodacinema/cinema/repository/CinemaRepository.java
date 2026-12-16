package com.koda.kodacinema.cinema.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodacinema.cinema.model.Cinema;

public interface CinemaRepository extends JpaRepository<Cinema, Long> {

  boolean existsByCode(String code);

  boolean existsByCodeAndIdNot(String code, Long id);

  Page<Cinema> findAllByIsActiveTrue(Pageable pageable);

  Page<Cinema> findByCityIgnoreCase(String city, Pageable pageable);

  Page<Cinema> findByCityIgnoreCaseAndIsActiveTrue(String city, Pageable pageable);

  Page<Cinema> findByNameContainingIgnoreCase(String name, Pageable pageable);

  Page<Cinema> findByCityIgnoreCaseAndNameContainingIgnoreCase(String city, String name, Pageable pageable);
}