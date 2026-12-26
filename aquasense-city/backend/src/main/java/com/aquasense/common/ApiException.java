package com.aquasense.common;

import org.springframework.http.HttpStatus;

import java.util.List;

/** An error we raise on purpose; GlobalExceptionHandler turns it into a JSON response. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<String> errors;

    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, List.of());
    }

    public ApiException(HttpStatus status, String code, String message, List<String> errors) {
        super(message);
        this.status = status;
        this.code = code;
        this.errors = errors;
    }

    public static ApiException validation(List<String> problems) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Please fix the highlighted problems.", problems);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public List<String> getErrors() { return errors; }
}
