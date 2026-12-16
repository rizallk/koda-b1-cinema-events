package com.koda.kodacinema.user.exception;

public class UserRuleViolationException extends RuntimeException {
  public UserRuleViolationException(String message) {
    super(message);
  }
}