package com.koda.kodacinema.exception;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.koda.kodacinema.booking.exception.BookingNotFoundException;
import com.koda.kodacinema.booking.exception.BookingRuleViolationException;
import com.koda.kodacinema.cinema.exception.CinemaNotFoundException;
import com.koda.kodacinema.cinema.exception.CinemaRuleViolationException;
import com.koda.kodacinema.movie.exception.MovieNotFoundException;
import com.koda.kodacinema.movie.exception.MovieRuleViolationException;
import com.koda.kodacinema.notification.exception.NotificationException;
import com.koda.kodacinema.showtime.exception.ShowtimeNotFoundException;
import com.koda.kodacinema.showtime.exception.ShowtimeRuleViolationException;
import com.koda.kodacinema.showtime.exception.ShowtimeSeatNotFoundException;
import com.koda.kodacinema.showtime.exception.ShowtimeSeatRuleViolationException;
import com.koda.kodacinema.studio.exception.StudioNotFoundException;
import com.koda.kodacinema.studio.exception.StudioRuleViolationException;
import com.koda.kodacinema.studio.seat.exception.SeatNotFoundException;
import com.koda.kodacinema.studio.seat.exception.SeatRuleViolationException;
import com.koda.kodacinema.user.exception.UserNotFoundException;
import com.koda.kodacinema.user.exception.UserRuleViolationException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler({
      CinemaNotFoundException.class,
      StudioNotFoundException.class,
      SeatNotFoundException.class,
      UserNotFoundException.class,
      MovieNotFoundException.class,
      ShowtimeNotFoundException.class,
      ShowtimeSeatNotFoundException.class,
      BookingNotFoundException.class
  })
  public ProblemDetail handleNotFound(RuntimeException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.NOT_FOUND, "Resource Not Found", ex.getMessage(), request);
  }

  @ExceptionHandler({
      HttpMessageNotReadableException.class,
      MethodArgumentTypeMismatchException.class,
      MissingServletRequestParameterException.class
  })
  public ProblemDetail handleBadRequest(Exception ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage(), request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
    String details = ex.getBindingResult().getFieldErrors().stream()
        .map(err -> err.getField() + ": " + err.getDefaultMessage())
        .collect(Collectors.joining("; "));
    return buildProblem(HttpStatus.BAD_REQUEST, "Validation Failed", details, request);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ProblemDetail handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.BAD_REQUEST, "Constraint Violation", ex.getMessage(), request);
  }

  @ExceptionHandler(AuthenticationException.class)
  public ProblemDetail handleUnauthorized(AuthenticationException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.UNAUTHORIZED, "Unauthorized", ex.getMessage(), request);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ProblemDetail handleForbidden(AccessDeniedException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.FORBIDDEN, "Access Denied", ex.getMessage(), request);
  }

  @ExceptionHandler({
      CinemaRuleViolationException.class,
      StudioRuleViolationException.class,
      SeatRuleViolationException.class,
      UserRuleViolationException.class,
      MovieRuleViolationException.class,
      ShowtimeRuleViolationException.class,
      ShowtimeSeatRuleViolationException.class,
      BookingRuleViolationException.class,
      ObjectOptimisticLockingFailureException.class,
      DataIntegrityViolationException.class
  })
  public ProblemDetail handleConflict(Exception ex, HttpServletRequest request) {
    String detail;
    if (ex instanceof DataIntegrityViolationException) {
      detail = "Pelanggaran integritas data database (duplikasi atau referensi relasi tidak valid)";
    } else if (ex instanceof ObjectOptimisticLockingFailureException) {
      detail = "Konflik pembaruan data bersamaan, silakan muat ulang status kursi terbaru";
    } else {
      detail = ex.getMessage();
    }
    return buildProblem(HttpStatus.CONFLICT, "Conflict", detail, request);
  }

  @ExceptionHandler(NotificationException.class)
  public ProblemDetail handleNotification(NotificationException ex, HttpServletRequest request) {
    return buildProblem(ex.getStatus(), "Notification Error", ex.getMessage(), request);
  }

  private ProblemDetail buildProblem(HttpStatus status, String title, String detail, HttpServletRequest request) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    problem.setInstance(URI.create(request.getRequestURI()));
    problem.setProperty("timestamp", OffsetDateTime.now());
    return problem;
  }
}