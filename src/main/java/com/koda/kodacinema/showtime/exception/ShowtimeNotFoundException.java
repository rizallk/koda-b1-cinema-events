package com.koda.kodacinema.showtime.exception;

public class ShowtimeNotFoundException extends RuntimeException {
  public ShowtimeNotFoundException(String message) {
    super(message);
  }
}