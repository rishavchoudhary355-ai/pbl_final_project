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
@Table(name = "water_records")
public class WaterRecord extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "locality_id", nullable = false)
    private Locality locality;

    @NotNull
    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    @DecimalMin("0")
    @Column(name = "demand_ml", nullable = true, precision = 10, scale = 3)
    private BigDecimal demandMl;

    @DecimalMin("0")
    @Column(name = "supply_ml", nullable = true, precision = 10, scale = 3)
    private BigDecimal supplyMl;

    @Column(name = "population_estimate", nullable = true)
    private Integer populationEstimate;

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

    public BigDecimal getDemandMl() { return demandMl; }
    public void setDemandMl(BigDecimal demandMl) { this.demandMl = demandMl; }

    public BigDecimal getSupplyMl() { return supplyMl; }
    public void setSupplyMl(BigDecimal supplyMl) { this.supplyMl = supplyMl; }

    public Integer getPopulationEstimate() { return populationEstimate; }
    public void setPopulationEstimate(Integer populationEstimate) { this.populationEstimate = populationEstimate; }

    public DataOrigin getDataOrigin() { return dataOrigin; }
    public void setDataOrigin(DataOrigin dataOrigin) { this.dataOrigin = dataOrigin; }

    public DataSourceInfo getDataSource() { return dataSource; }
    public void setDataSource(DataSourceInfo dataSource) { this.dataSource = dataSource; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
