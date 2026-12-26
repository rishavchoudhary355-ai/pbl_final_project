package com.aquasense.ml;

import com.aquasense.ml.dto.DemandPredictRequest;
import com.aquasense.ml.dto.DemandPredictResponse;
import com.aquasense.security.UserPrincipal;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Signed-in user endpoint that exposes the trained demand model through Spring Boot. */
@RestController
@RequestMapping("/api/ml/demand")
public class DemandPredictionController {
    private static final Logger log = LoggerFactory.getLogger(DemandPredictionController.class);

    private final MlClient mlClient;
    private final PredictionRecorder recorder;

    public DemandPredictionController(MlClient mlClient, PredictionRecorder recorder) {
        this.mlClient = mlClient;
        this.recorder = recorder;
    }

    @PostMapping("/predict")
    public DemandPredictResponse predict(@Valid @RequestBody DemandPredictRequest request,
                                         @AuthenticationPrincipal UserPrincipal me) {
        DemandPredictResponse response = mlClient.predictDemand(request);
        try {
            recorder.recordDemand(me.getId(), request, response);
        } catch (Exception e) {
            // history is secondary: the user still gets the forecast
            log.warn("Could not save the demand prediction: {}", e.toString());
        }
        return response;
    }
}
