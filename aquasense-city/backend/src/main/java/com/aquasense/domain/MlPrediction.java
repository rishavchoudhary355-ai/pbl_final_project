package com.aquasense.domain;

import com.aquasense.domain.enums.MlModelType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ml_predictions")
public class MlPrediction extends BaseEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "prediction_type", nullable = false, length = 30)
    private MlModelType predictionType;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ml_model_id", nullable = false)
    private MlModel model;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "locality_id", nullable = true)
    private Locality locality;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "image_upload_id", nullable = true)
    private ImageUpload imageUpload;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_user_id", nullable = true)
    private User requestedBy;

    @Column(name = "target_date", nullable = true)
    private LocalDate targetDate;

    @Column(name = "input_json", nullable = true, columnDefinition = "LONGTEXT")
    private String inputJson;

    @Column(name = "predicted_value", nullable = true, precision = 12, scale = 4)
    private BigDecimal predictedValue;

    @Size(max = 40)
    @Column(name = "predicted_label", nullable = true, length = 40)
    private String predictedLabel;

    @DecimalMin("0")
    @DecimalMax("1")
    @Column(name = "confidence", nullable = true, precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) { createdAt = Instant.now(); }
    }

    public MlModelType getPredictionType() { return predictionType; }
    public void setPredictionType(MlModelType predictionType) { this.predictionType = predictionType; }

    public MlModel getModel() { return model; }
    public void setModel(MlModel model) { this.model = model; }

    public Locality getLocality() { return locality; }
    public void setLocality(Locality locality) { this.locality = locality; }

    public ImageUpload getImageUpload() { return imageUpload; }
    public void setImageUpload(ImageUpload imageUpload) { this.imageUpload = imageUpload; }

    public User getRequestedBy() { return requestedBy; }
    public void setRequestedBy(User requestedBy) { this.requestedBy = requestedBy; }

    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }

    public String getInputJson() { return inputJson; }
    public void setInputJson(String inputJson) { this.inputJson = inputJson; }

    public BigDecimal getPredictedValue() { return predictedValue; }
    public void setPredictedValue(BigDecimal predictedValue) { this.predictedValue = predictedValue; }

    public String getPredictedLabel() { return predictedLabel; }
    public void setPredictedLabel(String predictedLabel) { this.predictedLabel = predictedLabel; }

    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
