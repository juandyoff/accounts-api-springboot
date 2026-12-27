package io.github.juandyoff.accounts.error;

import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Every error leaves the API as an RFC 9457 problem document with a stable {@code code}. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  public record FieldProblem(String field, String message) {}

  @ExceptionHandler
  ProblemDetail handle(NotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "NOT_FOUND", e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail handle(BusinessRuleException e) {
    log.atInfo().addKeyValue("code", e.getCode()).log("Request rejected");
    return problem(HttpStatus.UNPROCESSABLE_CONTENT, e.getCode(), e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail handle(PessimisticLockingFailureException e) {
    log.warn("Gave up waiting for an account lock", e);
    return problem(
        HttpStatus.SERVICE_UNAVAILABLE,
        "ACCOUNT_BUSY",
        "Another operation is using the account; nothing was changed, try again");
  }

  @ExceptionHandler
  ResponseEntity<ProblemDetail> handle(AuthenticationException e) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"accounts-api\"")
        .body(problem(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Valid credentials are required"));
  }

  @ExceptionHandler
  ProblemDetail handle(Exception e) {
    log.error("Unhandled error", e);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "The request could not be processed");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException e,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    Stream<FieldProblem> fields =
        e.getBindingResult().getFieldErrors().stream()
            .map(error -> new FieldProblem(error.getField(), error.getDefaultMessage()));
    Stream<FieldProblem> globals =
        e.getBindingResult().getGlobalErrors().stream()
            .map(error -> new FieldProblem(null, error.getDefaultMessage()));
    return validationProblem(e, Stream.concat(fields, globals).toList(), headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(
      HandlerMethodValidationException e,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<FieldProblem> errors =
        e.getParameterValidationResults().stream()
            .flatMap(
                result ->
                    result.getResolvableErrors().stream()
                        .map(
                            error ->
                                new FieldProblem(
                                    result.getMethodParameter().getParameterName(),
                                    error.getDefaultMessage())))
            .toList();
    return validationProblem(e, errors, headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException e,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail body =
        problem(
            status, "MALFORMED_REQUEST", "The body is not valid JSON or a field has a wrong type");
    return handleExceptionInternal(e, body, headers, status, request);
  }

  /** Errors raised by the framework itself (405, 415...) get a code named after the status. */
  @Override
  protected ResponseEntity<Object> createResponseEntity(
      Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    if (body instanceof ProblemDetail problem
        && (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
      HttpStatus known = HttpStatus.resolve(status.value());
      problem.setProperty("code", known == null ? "HTTP_" + status.value() : known.name());
    }
    return super.createResponseEntity(body, headers, status, request);
  }

  private ResponseEntity<Object> validationProblem(
      Exception e,
      List<FieldProblem> errors,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail body = problem(status, "VALIDATION_FAILED", "The request has invalid fields");
    body.setProperty("errors", errors);
    return handleExceptionInternal(e, body, headers, status, request);
  }

  private static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }
}
