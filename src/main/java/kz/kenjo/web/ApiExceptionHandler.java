package kz.kenjo.web;

import kz.kenjo.service.exception.AuthenticationFailedException;
import kz.kenjo.service.exception.ConflictException;
import kz.kenjo.service.exception.InsufficientFundsException;
import kz.kenjo.service.exception.NotFoundException;
import kz.kenjo.web.dto.Views;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {

  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<Views.ApiError> notFound(NotFoundException e) {
    return error(HttpStatus.NOT_FOUND, "not_found", e.getMessage());
  }

  @ExceptionHandler(AuthenticationFailedException.class)
  public ResponseEntity<Views.ApiError> authFailed(AuthenticationFailedException e) {
    return error(HttpStatus.UNAUTHORIZED, "authentication_failed", e.getMessage());
  }

  /** Аутентифицирован, но лезет к чужим данным. */
  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<Views.ApiError> accessDenied(AccessDeniedException e) {
    return error(HttpStatus.FORBIDDEN, "access_denied", "not allowed");
  }

  /** 402: не ошибка запроса, а именно нехватка денег — клиенту стоит предложить пополнить. */
  @ExceptionHandler(InsufficientFundsException.class)
  public ResponseEntity<Views.ApiError> insufficientFunds(InsufficientFundsException e) {
    return error(HttpStatus.PAYMENT_REQUIRED, "insufficient_funds", e.getMessage());
  }

  @ExceptionHandler(ConflictException.class)
  public ResponseEntity<Views.ApiError> conflict(ConflictException e) {
    return error(HttpStatus.CONFLICT, "conflict", e.getMessage());
  }

  /** Кто-то изменил ту же запись параллельно — повтор запроса обычно проходит. */
  @ExceptionHandler(OptimisticLockingFailureException.class)
  public ResponseEntity<Views.ApiError> locked(OptimisticLockingFailureException e) {
    return error(HttpStatus.CONFLICT, "concurrent_modification", "please retry");
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Views.ApiError> invalid(MethodArgumentNotValidException e) {
    String details =
        e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + " " + f.getDefaultMessage())
            .reduce((a, b) -> a + "; " + b)
            .orElse("invalid request");
    return error(HttpStatus.BAD_REQUEST, "validation_failed", details);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Views.ApiError> illegalArgument(IllegalArgumentException e) {
    return error(HttpStatus.BAD_REQUEST, "bad_request", e.getMessage());
  }

  /** Тело не разобралось: битый JSON или значение, не подходящее под enum. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Views.ApiError> unreadable(HttpMessageNotReadableException e) {
    return error(HttpStatus.BAD_REQUEST, "malformed_request", "request body is malformed");
  }

  /** В пути или параметре пришло не то: например, /api/sessions/abc вместо числа. */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<Views.ApiError> typeMismatch(MethodArgumentTypeMismatchException e) {
    return error(HttpStatus.BAD_REQUEST, "bad_parameter", "invalid value for '" + e.getName() + "'");
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<Views.ApiError> missingParam(MissingServletRequestParameterException e) {
    return error(HttpStatus.BAD_REQUEST, "missing_parameter", "'" + e.getParameterName() + "' is required");
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Views.ApiError> unexpected(Exception e) {
    // Штатные исключения Spring MVC (405, 415, не найден обработчик) несут свой статус.
    // Без этой ветки catch-all превращал бы их все в 500 и писал в лог как аварию,
    // хотя виноват клиент.
    if (e instanceof ErrorResponse errorResponse) {
      HttpStatus status = HttpStatus.valueOf(errorResponse.getStatusCode().value());
      return error(status, status.is4xxClientError() ? "bad_request" : "internal_error", status.getReasonPhrase());
    }
    // Наружу — ничего внутреннего: текст исключения может содержать детали схемы.
    log.error("unhandled exception", e);
    return error(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "unexpected error");
  }

  private static ResponseEntity<Views.ApiError> error(HttpStatus status, String code, String message) {
    return ResponseEntity.status(status).body(new Views.ApiError(code, message));
  }
}
