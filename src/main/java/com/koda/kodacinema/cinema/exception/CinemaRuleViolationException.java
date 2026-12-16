package com.koda.kodacinema.cinema.exception;

public class CinemaRuleViolationException extends RuntimeException {
  public CinemaRuleViolationException(String message) {
    super(message);
  }
}