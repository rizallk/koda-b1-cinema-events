package com.koda.kodacinema.studio.seat.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodacinema.studio.seat.dto.SeatDto;
import com.koda.kodacinema.studio.seat.model.Seat;
import com.koda.kodacinema.studio.seat.service.SeatService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Seats", description = "Pembuatan dan pengambilan kursi berdasarkan Studio")
@RestController
@RequestMapping("/api/v1/studios/{studioId}/seats")
@RequiredArgsConstructor
public class SeatController {

  private final SeatService seatService;

  @Operation(summary = "Get Daftar Kursi Berdasarkan Studio (Derived Query Filter)")
  @GetMapping
  public ResponseEntity<List<SeatDto.Response>> findByStudio(
      @PathVariable Long studioId,
      @RequestParam(required = false) Seat.SeatType seatType,
      @RequestParam(required = false) String rowLabel,
      @RequestParam(required = false) String seatNumber,
      @RequestParam(defaultValue = "false") boolean activeOnly) {
    return ResponseEntity.ok(seatService.findByStudio(studioId, seatType, rowLabel, seatNumber, activeOnly));
  }

  @Operation(summary = "Tambah Satu Kursi ke Studio (ADMIN)")
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SeatDto.Response> create(
      @PathVariable Long studioId,
      @Valid @RequestBody SeatDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(seatService.create(studioId, request));
  }

  @Operation(summary = "Tambah Banyak Kursi Sekaligus ke Studio (ADMIN)")
  @PostMapping("/bulk")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<List<SeatDto.Response>> createBulk(
      @PathVariable Long studioId,
      @Valid @RequestBody SeatDto.BulkCreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(seatService.createBulk(studioId, request));
  }

  @Operation(summary = "Update Status Aktif Kursi (ADMIN)")
  @PatchMapping("/{seatId}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SeatDto.Response> updateStatus(
      @PathVariable Long studioId,
      @PathVariable Long seatId,
      @Valid @RequestBody SeatDto.StatusRequest request) {
    return ResponseEntity.ok(seatService.updateStatus(studioId, seatId, request));
  }

  @Operation(summary = "Hapus Kursi dari Studio (ADMIN)")
  @DeleteMapping("/{seatId}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> delete(
      @PathVariable Long studioId,
      @PathVariable Long seatId) {
    seatService.delete(studioId, seatId);
    return ResponseEntity.noContent().build();
  }
}