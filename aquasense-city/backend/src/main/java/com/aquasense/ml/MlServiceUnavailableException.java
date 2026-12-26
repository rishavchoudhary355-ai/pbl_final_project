package com.aquasense.ml;

/** The Python service could not be reached (not running, wrong URL, timeout). */
public class MlServiceUnavailableException extends RuntimeException {
    public MlServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
