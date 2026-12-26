package com.aquasense.domain;

import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.MlModelType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ml_models")
public class MlModel extends BaseEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "model_type", nullable = false, length = 30)
    private MlModelType modelType;

    @NotBlank
    @Size(max = 80)
    @Column(name = "model_name", nullable = false, length = 80)
    private String modelName;

    @NotBlank
    @Size(max = 40)
    @Column(name = "version", nullable = false, length = 40)
    private String version;

    @NotNull
    @Column(name = "trained_at", nullable = false)
    private Instant trainedAt;

    @Column(name = "training_rows", nullable = true)
    private Integer trainingRows;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "training_data_origin", nullable = false, length = 30)
    private DataOrigin trainingDataOrigin;

    @Column(name = "metrics_json", nullable = true, columnDefinition = "LONGTEXT")
    private String metricsJson;

    @Column(name = "features_json", nullable = true, columnDefinition = "LONGTEXT")
    private String featuresJson;

    @Column(name = "is_active", nullable = false)
    private boolean active = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) { createdAt = Instant.now(); }
    }

    public MlModelType getModelType() { return modelType; }
    public void setModelType(MlModelType modelType) { this.modelType = modelType; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public Instant getTrainedAt() { return trainedAt; }
    public void setTrainedAt(Instant trainedAt) { this.trainedAt = trainedAt; }

    public Integer getTrainingRows() { return trainingRows; }
    public void setTrainingRows(Integer trainingRows) { this.trainingRows = trainingRows; }

    public DataOrigin getTrainingDataOrigin() { return trainingDataOrigin; }
    public void setTrainingDataOrigin(DataOrigin trainingDataOrigin) { this.trainingDataOrigin = trainingDataOrigin; }

    public String getMetricsJson() { return metricsJson; }
    public void setMetricsJson(String metricsJson) { this.metricsJson = metricsJson; }

    public String getFeaturesJson() { return featuresJson; }
    public void setFeaturesJson(String featuresJson) { this.featuresJson = featuresJson; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
