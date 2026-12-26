package com.aquasense.domain;

import com.aquasense.domain.enums.DataOrigin;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "weather_records")
public class WeatherRecord extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "locality_id", nullable = false)
    private Locality locality;

    @NotNull
    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    @DecimalMin("0")
    @Column(name = "rainfall_mm", nullable = true, precision = 7, scale = 2)
    private BigDecimal rainfallMm;

    @DecimalMin("0")
    @Column(name = "max_intensity_mm_hr", nullable = true, precision = 7, scale = 2)
    private BigDecimal maxIntensityMmHr;

    @DecimalMin("-10")
    @DecimalMax("55")
    @Column(name = "temperature_c", nullable = true, precision = 4, scale = 1)
    private BigDecimal temperatureC;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "data_origin", nullable = false, length = 30)
    private DataOrigin dataOrigin;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id", nullable = false)
    private DataSourceInfo dataSource;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) { createdAt = Instant.now(); }
    }

    public Locality getLocality() { return locality; }
    public void setLocality(Locality locality) { this.locality = locality; }

    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }

    public BigDecimal getRainfallMm() { return rainfallMm; }
    public void setRainfallMm(BigDecimal rainfallMm) { this.rainfallMm = rainfallMm; }

    public BigDecimal getMaxIntensityMmHr() { return maxIntensityMmHr; }
    public void setMaxIntensityMmHr(BigDecimal maxIntensityMmHr) { this.maxIntensityMmHr = maxIntensityMmHr; }

    public BigDecimal getTemperatureC() { return temperatureC; }
    public void setTemperatureC(BigDecimal temperatureC) { this.temperatureC = temperatureC; }

    public DataOrigin getDataOrigin() { return dataOrigin; }
    public void setDataOrigin(DataOrigin dataOrigin) { this.dataOrigin = dataOrigin; }

    public DataSourceInfo getDataSource() { return dataSource; }
    public void setDataSource(DataSourceInfo dataSource) { this.dataSource = dataSource; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
