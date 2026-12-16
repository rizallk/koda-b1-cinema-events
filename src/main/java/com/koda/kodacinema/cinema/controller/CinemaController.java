package com.koda.kodacinema.cinema.controller;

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

import com.koda.kodacinema.cinema.dto.CinemaDto;
import com.koda.kodacinema.cinema.service.CinemaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Cinemas", description = "Manajemen cabang bioskop (CRUD, filter kota/nama, dan pagination)")
@RestController
@RequestMapping("/api/v1/cinemas")
@RequiredArgsConstructor
public class CinemaController {

  private final CinemaService cinemaService;

  @Operation(summary = "Get Daftar Cinema (Pagination & Filter)")
  @GetMapping
  public ResponseEntity<Page<CinemaDto.Response>> findAll(
      @RequestParam(required = false) String city,
      @RequestParam(required = false) String name,
      @RequestParam(defaultValue = "false") boolean activeOnly,
      @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(cinemaService.findAll(city, name, activeOnly, pageable));
  }

  @Operation(summary = "Get Detail Cinema by ID")
  @GetMapping("/{id}")
  public ResponseEntity<CinemaDto.Response> findById(@PathVariable Long id) {
    return ResponseEntity.ok(cinemaService.findById(id));
  }

  @Operation(summary = "Buat Cinema Baru (ADMIN)")
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<CinemaDto.Response> create(@Valid @RequestBody CinemaDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(cinemaService.create(request));
  }

  @Operation(summary = "Update Data Cinema (ADMIN)")
  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<CinemaDto.Response> update(
      @PathVariable Long id,
      @Valid @RequestBody CinemaDto.UpdateRequest request) {
    return ResponseEntity.ok(cinemaService.update(id, request));
  }

  @Operation(summary = "Update Status Aktif Cinema (ADMIN)")
  @PatchMapping("/{id}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<CinemaDto.Response> updateStatus(
      @PathVariable Long id,
      @Valid @RequestBody CinemaDto.StatusRequest request) {
    return ResponseEntity.ok(cinemaService.updateStatus(id, request));
  }

  @Operation(summary = "Hapus Cinema (ADMIN)")
  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    cinemaService.delete(id);
    return ResponseEntity.noContent().build();
  }
}