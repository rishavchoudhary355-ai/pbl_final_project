package com.aquasense.ml;

import org.springframework.http.HttpStatusCode;

/** The Python service answered with an error (4xx/5xx). Carries its error code and message. */
public class MlServiceException extends RuntimeException {
    private final HttpStatusCode upstreamStatus;
    private final String code;

    public MlServiceException(HttpStatusCode upstreamStatus, String code, String message) {
        super(message);
        this.upstreamStatus = upstreamStatus;
        this.code = code;
    }

    public HttpStatusCode getUpstreamStatus() { return upstreamStatus; }
    public String getCode() { return code; }
}
