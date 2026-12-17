package com.koda.kodacinema.booking.exception;

public class BookingRuleViolationException extends RuntimeException {
  public BookingRuleViolationException(String message) {
    super(message);
  }
}