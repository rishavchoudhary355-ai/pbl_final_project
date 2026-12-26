package com.aquasense.ml;

import com.aquasense.domain.MlModel;
import com.aquasense.domain.MlPrediction;
import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.MlModelType;
import com.aquasense.ml.dto.DemandPredictRequest;
import com.aquasense.ml.dto.DemandPredictResponse;
import com.aquasense.repository.CityRepository;
import com.aquasense.repository.LocalityRepository;
import com.aquasense.repository.MlModelRepository;
import com.aquasense.repository.MlPredictionRepository;
import com.aquasense.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Stores each successful demand forecast in ml_models / ml_predictions. */
@Service
public class PredictionRecorder {

    private final MlModelRepository models;
    private final MlPredictionRepository predictions;
    private final CityRepository cities;
    private final LocalityRepository localities;
    private final UserRepository users;
    private final ObjectMapper json;
    private final EntityManager em;

    public PredictionRecorder(MlModelRepository models, MlPredictionRepository predictions, CityRepository cities,
                              LocalityRepository localities, UserRepository users, ObjectMapper json,
                              EntityManager em) {
        this.models = models;
        this.predictions = predictions;
        this.cities = cities;
        this.localities = localities;
        this.users = users;
        this.json = json;
        this.em = em;
    }

    @Transactional
    public void recordDemand(Long userId, DemandPredictRequest request, DemandPredictResponse response)
            throws JsonProcessingException {
        MlModel model = findOrCreate(response);
        MlPrediction row = new MlPrediction();
        row.setPredictionType(MlModelType.WATER_DEMAND);
        row.setModel(model);
        cities.findByCode("bengaluru")
                .flatMap(city -> localities.findByCityIdAndCode(city.getId(), request.localityCode()))
                .ifPresent(row::setLocality);
        row.setRequestedBy(users.getReferenceById(userId));
        row.setTargetDate(request.targetDate());
        row.setInputJson(json.writeValueAsString(request));
        row.setPredictedValue(BigDecimal.valueOf(response.predictedDemandMl()).setScale(4, RoundingMode.HALF_UP));
        predictions.save(row);
    }

    private MlModel findOrCreate(DemandPredictResponse response) throws JsonProcessingException {
        var existing = em.createQuery(
                        "select m from MlModel m where m.modelType = :type and m.version = :version", MlModel.class)
                .setParameter("type", MlModelType.WATER_DEMAND)
                .setParameter("version", response.modelVersion())
                .getResultList();
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        MlModel model = new MlModel();
        model.setModelType(MlModelType.WATER_DEMAND);
        model.setModelName(response.modelName());
        model.setVersion(response.modelVersion());
        model.setTrainedAt(response.modelTrainedAt());
        model.setTrainingDataOrigin(DataOrigin.valueOf(response.trainingDataOrigin()));
        model.setMetricsJson(json.writeValueAsString(response.evaluationMetrics()));
        return models.save(model);
    }
}
