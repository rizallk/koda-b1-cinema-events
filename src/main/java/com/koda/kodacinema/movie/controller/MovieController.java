package com.koda.kodacinema.movie.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodacinema.movie.dto.MovieDto;
import com.koda.kodacinema.movie.model.Movie;
import com.koda.kodacinema.movie.service.MovieService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Movies", description = "Manajemen katalog film (CRUD, filter status/judul/genre, dan pagination)")
@RestController
@RequestMapping("/api/v1/movies")
@RequiredArgsConstructor
public class MovieController {

  private final MovieService movieService;

  @Operation(summary = "Get Daftar Film (Pagination & Filter)")
  @GetMapping
  public ResponseEntity<Page<MovieDto.Response>> findAll(
      @RequestParam(required = false) Movie.MovieStatus status,
      @RequestParam(required = false) String title,
      @RequestParam(required = false) String genre,
      @RequestParam(defaultValue = "false") boolean activeOnly,
      @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(movieService.findAll(status, title, genre, activeOnly, pageable));
  }

  @Operation(summary = "Get Detail Film by ID")
  @GetMapping("/{id}")
  public ResponseEntity<MovieDto.Response> findById(@PathVariable Long id) {
    return ResponseEntity.ok(movieService.findById(id));
  }

  @Operation(summary = "Buat Film Baru (ADMIN)")
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<MovieDto.Response> create(@Valid @RequestBody MovieDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(movieService.create(request));
  }

  @Operation(summary = "Update Data Film (ADMIN)")
  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<MovieDto.Response> update(
      @PathVariable Long id,
      @Valid @RequestBody MovieDto.UpdateRequest request) {
    return ResponseEntity.ok(movieService.update(id, request));
  }

  @Operation(summary = "Update Status Film (ADMIN)")
  @PatchMapping("/{id}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<MovieDto.Response> updateStatus(
      @PathVariable Long id,
      @Valid @RequestBody MovieDto.StatusRequest request) {
    return ResponseEntity.ok(movieService.updateStatus(id, request));
  }

  @Operation(summary = "Hapus Film (ADMIN)")
  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    movieService.delete(id);
    return ResponseEntity.noContent().build();
  }
}