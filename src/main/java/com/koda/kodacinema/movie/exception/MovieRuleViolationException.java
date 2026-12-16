package com.koda.kodacinema.movie.exception;

public class MovieRuleViolationException extends RuntimeException {
  public MovieRuleViolationException(String message) {
    super(message);
  }
}