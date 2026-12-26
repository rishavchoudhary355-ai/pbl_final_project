package com.aquasense.ml;

import com.aquasense.ml.dto.DemandPredictRequest;
import com.aquasense.ml.dto.DemandPredictResponse;
import com.aquasense.ml.dto.DemandTrainRequest;
import com.aquasense.ml.dto.DemandTrainResponse;
import com.aquasense.ml.dto.FloodClassifyResponse;
import com.aquasense.ml.dto.MlErrorBody;
import com.aquasense.ml.dto.MlHealthResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.io.InputStream;
import java.util.function.Supplier;

/**
 * The ONLY class that talks to the Python ML service. Contract: docs/api-contract-ml.md.
 * Spring Boot owns users, data and authorization; Python only does ML.
 */
@Component
public class MlClient {

    private final RestClient rest;
    private final ObjectMapper objectMapper;

    public MlClient(RestClient mlRestClient, ObjectMapper objectMapper) {
        this.rest = mlRestClient;
        this.objectMapper = objectMapper;
    }

    public MlHealthResponse health() {
        return execute(() -> rest.get().uri("/health")
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::throwMlException)
                .body(MlHealthResponse.class));
    }

    public DemandPredictResponse predictDemand(DemandPredictRequest request) {
        DemandPredictResponse response = execute(() -> rest.post().uri("/v1/demand/predict")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::throwMlException)
                .body(DemandPredictResponse.class));
        // an empty or half-filled answer must not be shown as a forecast of 0.00
        if (response == null || response.modelName() == null || response.modelVersion() == null) {
            throw new MlServiceException(HttpStatus.BAD_GATEWAY, "ML_INVALID_RESPONSE",
                    "The prediction service sent an incomplete answer.");
        }
        return response;
    }

    public DemandTrainResponse trainDemand(DemandTrainRequest request) {
        return execute(() -> rest.post().uri("/v1/demand/train")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::throwMlException)
                .body(DemandTrainResponse.class));
    }

    public FloodClassifyResponse classifyFlood(byte[] imageBytes, String filename, String contentType) {
        ByteArrayResource resource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(contentType));
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", new HttpEntity<>(resource, partHeaders));

        return execute(() -> rest.post().uri("/v1/flood/classify")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::throwMlException)
                .body(FloodClassifyResponse.class));
    }

    // ---------------- helpers ----------------

    private <T> T execute(Supplier<T> call) {
        try {
            return call.get();
        } catch (ResourceAccessException e) {
            throw new MlServiceUnavailableException("The ML service is not reachable", e);
        } catch (RestClientException e) {
            // answered, but with a body we cannot read
            throw new MlServiceException(HttpStatus.BAD_GATEWAY, "ML_INVALID_RESPONSE",
                    "The prediction service sent an unreadable answer.");
        }
    }

    private void throwMlException(org.springframework.http.HttpRequest request,
                                  org.springframework.http.client.ClientHttpResponse response) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        String code = "ML_ERROR";
        String message = "The ML service returned an error";
        try (InputStream body = response.getBody()) {
            MlErrorBody parsed = objectMapper.readValue(body, MlErrorBody.class);
            if (parsed.code() != null) code = parsed.code();
            if (parsed.message() != null) message = parsed.message();
        } catch (Exception ignored) {
            // body was empty or not our error format: keep the generic message
        }
        throw new MlServiceException(status, code, message);
    }
}
