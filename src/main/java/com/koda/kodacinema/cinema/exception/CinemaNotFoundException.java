package com.koda.kodacinema.cinema.exception;

public class CinemaNotFoundException extends RuntimeException {
  public CinemaNotFoundException(String message) {
    super(message);
  }
}