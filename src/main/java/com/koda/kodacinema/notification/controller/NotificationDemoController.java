package com.koda.kodacinema.notification.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodacinema.notification.client.BookingNotificationClient;
import com.koda.kodacinema.notification.dto.NotificationRequest;
import com.koda.kodacinema.notification.dto.NotificationStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

@Profile("dev")
@RestController
@RequestMapping("/api/v1/demo/notifications")
@RequiredArgsConstructor
public class NotificationDemoController {
  private final BookingNotificationClient client;

  @GetMapping("/{eventId}")
  public NotificationStatus status(
      @PathVariable("eventId") @Pattern(regexp = "EVT-[A-Z0-9]{1,48}") String eventId) {
    return client.getStatus(eventId);
  }

  @PostMapping
  public ResponseEntity<Void> send(
      @Valid @RequestBody NotificationRequest body) {
    client.send(body);
    return ResponseEntity.accepted().build();
  }
}