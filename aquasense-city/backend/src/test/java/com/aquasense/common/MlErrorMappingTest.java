package com.aquasense.common;

import com.aquasense.ml.MlServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MlErrorMappingTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void wrongMlApiKeyIsNotReportedAsTheUsersSessionExpiring() {
        var result = handler.mlError(new MlServiceException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "bad key"));
        assertEquals(502, result.getStatusCode().value());
        assertEquals("ML_SERVICE_MISCONFIGURED", result.getBody().getProperties().get("code"));
    }

    @Test
    void untrainedModelKeepsStatusAndCode() {
        var result = handler.mlError(new MlServiceException(HttpStatus.SERVICE_UNAVAILABLE, "MODEL_NOT_TRAINED", "x"));
        assertEquals(503, result.getStatusCode().value());
        assertEquals("MODEL_NOT_TRAINED", result.getBody().getProperties().get("code"));
    }

    @Test
    void upstreamTextIsNeverForwarded() {
        for (int status : new int[] {400, 422, 500, 503}) {
            var result = handler.mlError(new MlServiceException(HttpStatus.valueOf(status), "X",
                    "Traceback /srv/models/secret.joblib"));
            org.junit.jupiter.api.Assertions.assertFalse(result.getBody().toString().contains("secret"));
        }
    }
}
