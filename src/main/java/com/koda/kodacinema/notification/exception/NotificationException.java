package com.koda.kodacinema.notification.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;

@Getter
public class NotificationException extends RuntimeException {
  private final HttpStatus status;

  public NotificationException(HttpStatus status, String message) {
    super(message);
    this.status = status;
  }
}
