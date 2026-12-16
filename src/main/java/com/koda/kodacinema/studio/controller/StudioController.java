package com.koda.kodacinema.studio.controller;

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

import com.koda.kodacinema.studio.dto.StudioDto;
import com.koda.kodacinema.studio.model.Studio;
import com.koda.kodacinema.studio.service.StudioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Studios", description = "Manajemen studio per bioskop (CRUD, derived query filtering, dan pagination)")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudioController {

  private final StudioService studioService;

  @Operation(summary = "Get Daftar Semua Studio (Pagination & Derived Query Filter)")
  @GetMapping("/studios")
  public ResponseEntity<Page<StudioDto.Response>> findAll(
      @RequestParam(required = false) Long cinemaId,
      @RequestParam(required = false) Studio.StudioType studioType,
      @RequestParam(required = false) String name,
      @RequestParam(defaultValue = "false") boolean activeOnly,
      @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(studioService.findAll(cinemaId, studioType, name, activeOnly, pageable));
  }

  @Operation(summary = "Get Daftar Studio Berdasarkan Cinema ID")
  @GetMapping("/cinemas/{cinemaId}/studios")
  public ResponseEntity<Page<StudioDto.Response>> findByCinema(
      @PathVariable Long cinemaId,
      @RequestParam(required = false) Studio.StudioType studioType,
      @RequestParam(defaultValue = "false") boolean activeOnly,
      @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(studioService.findAll(cinemaId, studioType, null, activeOnly, pageable));
  }

  @Operation(summary = "Get Detail Studio by ID")
  @GetMapping("/studios/{id}")
  public ResponseEntity<StudioDto.Response> findById(@PathVariable Long id) {
    return ResponseEntity.ok(studioService.findById(id));
  }

  @Operation(summary = "Buat Studio Baru (ADMIN)")
  @PostMapping("/studios")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<StudioDto.Response> create(@Valid @RequestBody StudioDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(studioService.create(request));
  }

  @Operation(summary = "Update Data Studio (ADMIN)")
  @PutMapping("/studios/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<StudioDto.Response> update(
      @PathVariable Long id,
      @Valid @RequestBody StudioDto.UpdateRequest request) {
    return ResponseEntity.ok(studioService.update(id, request));
  }

  @Operation(summary = "Update Status Aktif Studio (ADMIN)")
  @PatchMapping("/studios/{id}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<StudioDto.Response> updateStatus(
      @PathVariable Long id,
      @Valid @RequestBody StudioDto.StatusRequest request) {
    return ResponseEntity.ok(studioService.updateStatus(id, request));
  }

  @Operation(summary = "Hapus Studio (ADMIN)")
  @DeleteMapping("/studios/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    studioService.delete(id);
    return ResponseEntity.noContent().build();
  }
}