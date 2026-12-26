package com.aquasense.common;

import com.aquasense.ml.MlServiceException;
import com.aquasense.ml.MlServiceUnavailableException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

/**
 * One place that turns exceptions into safe, consistent JSON errors (never leaks stack traces).
 * Every error has: status, detail (friendly text), code (stable machine-readable text), and
 * sometimes errors[] (a list of field problems). Standard Spring MVC errors (bad JSON, wrong method,
 * unknown URL...) are handled by the parent class and get a "code" added below.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> api(ApiException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(e.getStatus(), e.getMessage());
        pd.setProperty("code", e.getCode());
        if (!e.getErrors().isEmpty()) {
            pd.setProperty("errors", e.getErrors());
        }
        return ResponseEntity.status(e.getStatus()).body(pd);
    }

    @ExceptionHandler(MlServiceUnavailableException.class)
    public ResponseEntity<ProblemDetail> mlUnavailable(MlServiceUnavailableException e) {
        log.warn("ML service unreachable: {}", e.getCause() == null ? e.getMessage() : e.getCause().toString());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "ML_SERVICE_UNAVAILABLE",
                "The prediction service is not available right now.");
    }

    /**
     * Only fixed texts and codes reach the browser; the upstream message is logged, never forwarded.
     * 503 = try later (not reachable / not trained). 502 = the ML service misbehaved or is misconfigured.
     * Upstream 401/403 means OUR ML_API_KEY is wrong: it must never look like the user's session ending.
     */
    @ExceptionHandler(MlServiceException.class)
    public ResponseEntity<ProblemDetail> mlError(MlServiceException e) {
        int up = e.getUpstreamStatus().value();
        log.warn("ML service error {} {}: {}", up, e.getCode(), e.getMessage());
        if (up == 401 || up == 403) {
            return problem(HttpStatus.BAD_GATEWAY, "ML_SERVICE_MISCONFIGURED",
                    "The prediction service is not set up correctly.");
        }
        if (up == 503 && "MODEL_NOT_TRAINED".equals(e.getCode())) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE, "MODEL_NOT_TRAINED",
                    "No prediction model has been trained yet.");
        }
        if (up == 503) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE, "ML_SERVICE_UNAVAILABLE",
                    "The prediction service is not available right now.");
        }
        if (up == 501) {
            return problem(HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED", "This prediction is not available yet.");
        }
        if ("ML_INVALID_RESPONSE".equals(e.getCode())) {
            return problem(HttpStatus.BAD_GATEWAY, "ML_INVALID_RESPONSE",
                    "The prediction service sent an unreadable answer.");
        }
        if (up == 422) {
            return problem(HttpStatus.UNPROCESSABLE_ENTITY, "ML_REJECTED_INPUT",
                    "The prediction service could not use these values.");
        }
        return problem(HttpStatus.BAD_GATEWAY, "ML_ERROR", "The prediction service returned an error.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> accessDenied(AccessDeniedException e) {
        return problem(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have permission to do that.");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> unauthenticated(AuthenticationException e) {
        return problem(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue.");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> constraintViolation(ConstraintViolationException e) {
        List<String> errors = e.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage()).toList();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        pd.setProperty("code", "VALIDATION_ERROR");
        pd.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> unexpected(Exception e) {
        log.error("Unexpected error", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong on the server.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> errors = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).toList();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Please fix the highlighted problems.");
        pd.setProperty("code", "VALIDATION_ERROR");
        pd.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail pd
                && (pd.getProperties() == null || !pd.getProperties().containsKey("code"))) {
            pd.setProperty("code", codeFor(statusCode));
        }
        return response;
    }

    private static String codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "BAD_REQUEST";
            case 404 -> "NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 415 -> "UNSUPPORTED_MEDIA_TYPE";
            default -> "ERROR";
        };
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatusCode status, String code, String message) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, message);
        pd.setProperty("code", code);
        return ResponseEntity.status(status).body(pd);
    }
}
