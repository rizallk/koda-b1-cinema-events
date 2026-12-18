package com.koda.kodacinema.booking.controller;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodacinema.booking.dto.BookingDto;
import com.koda.kodacinema.booking.service.BookingService;
import com.koda.kodacinema.notification.dto.BookingNotificationDto;
import com.koda.kodacinema.notification.dto.NotificationStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

@Tag(name = "Bookings", description = "Manajemen pemesanan tiket bioskop (Booking & Transaction Management)")
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

  private final BookingService bookingService;

  @Operation(summary = "Pesan Tiket (Satu atau Beberapa Kursi sekaligus)")
  @PostMapping
  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<BookingDto.Response> createBooking(
      @Valid @RequestBody BookingDto.CreateRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(bookingService.createBooking(request, jwt.getSubject()));
  }

  @Operation(summary = "Get Daftar Booking (Customer: milik sendiri, Admin: semua)")
  @GetMapping
  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<Page<BookingDto.Response>> findAll(
      @AuthenticationPrincipal Jwt jwt,
      @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
    Set<String> roles = getRolesFromJwt(jwt);
    return ResponseEntity.ok(bookingService.findAll(jwt.getSubject(), roles, pageable));
  }

  @Operation(summary = "Get Detail Booking berdasarkan ID (Resource Ownership Validation)")
  @GetMapping("/{id}")
  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<BookingDto.Response> findById(
      @PathVariable Long id,
      @AuthenticationPrincipal Jwt jwt) {
    Set<String> roles = getRolesFromJwt(jwt);
    return ResponseEntity.ok(bookingService.findById(id, jwt.getSubject(), roles));
  }

  @Operation(summary = "Bayar Booking (Set status PAID dan kursi BOOKED)")
  @PostMapping("/{id}/pay")
  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<BookingDto.Response> payBooking(
      @PathVariable Long id,
      @AuthenticationPrincipal Jwt jwt) {
    Set<String> roles = getRolesFromJwt(jwt);
    return ResponseEntity.ok(bookingService.payBooking(id, jwt.getSubject(), roles));
  }

  @Operation(summary = "Batalkan Booking (Kembalikan status kursi ke AVAILABLE)")
  @PostMapping("/{id}/cancel")
  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<BookingDto.Response> cancelBooking(
      @PathVariable Long id,
      @AuthenticationPrincipal Jwt jwt) {
    Set<String> roles = getRolesFromJwt(jwt);
    return ResponseEntity.ok(bookingService.cancelBooking(id, jwt.getSubject(), roles));
  }

  @Operation(summary = "Pembersihan Booking Kedaluwarsa (Admin Only)")
  @PostMapping("/expire-cleanup")
  @PreAuthorize("hasAnyRole('CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<BookingDto.CleanupResponse> cleanupExpiredBookings() {
    int count = bookingService.cleanupExpiredBookings();
    return ResponseEntity.ok(new BookingDto.CleanupResponse(count));
  }

  @SuppressWarnings("unchecked")
  private Set<String> getRolesFromJwt(Jwt jwt) {
    java.util.Collection<String> roles = jwt.getClaim("roles");
    if (roles == null) {
      return Set.of();
    }
    return roles.stream()
        .map(r -> r.startsWith("ROLE_") ? r : "ROLE_" + r)
        .collect(Collectors.toUnmodifiableSet());
  }

  @Operation(summary = "Cek Status Notifikasi Booking (Read-only, tidak mengubah status booking/kursi)")
  @GetMapping("/{id}/notifications/{eventId}")
  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<NotificationStatus> getNotificationStatus(
      @PathVariable Long id,
      @PathVariable @Pattern(regexp = "EVT-[A-Z0-9]{1,48}") String eventId,
      @AuthenticationPrincipal Jwt jwt) {
    Set<String> roles = getRolesFromJwt(jwt);
    return ResponseEntity.ok(bookingService.getNotificationStatus(id, eventId, jwt.getSubject(), roles));
  }

  @Operation(summary = "Get Daftar Catatan Notifikasi Lokal Booking")
  @GetMapping("/{id}/notifications")
  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  public ResponseEntity<List<BookingNotificationDto.Response>> getBookingNotifications(
      @PathVariable Long id,
      @AuthenticationPrincipal Jwt jwt) {
    Set<String> roles = getRolesFromJwt(jwt);
    return ResponseEntity.ok(bookingService.getBookingNotifications(id, jwt.getSubject(), roles));
  }
}