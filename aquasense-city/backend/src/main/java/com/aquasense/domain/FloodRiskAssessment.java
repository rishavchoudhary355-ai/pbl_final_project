package com.aquasense.domain;

import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.Severity;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "flood_risk_assessments")
public class FloodRiskAssessment extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "locality_id", nullable = false)
    private Locality locality;

    @NotNull
    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "risk_level", nullable = false, length = 20)
    private Severity riskLevel;

    @NotNull
    @DecimalMin("0")
    @DecimalMax("100")
    @Column(name = "risk_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal riskScore;

    @NotBlank
    @Size(max = 40)
    @Column(name = "method", nullable = false, length = 40)
    private String method;

    @DecimalMin("0")
    @Column(name = "rainfall_24h_mm", nullable = true, precision = 7, scale = 2)
    private BigDecimal rainfall24hMm;

    @NotBlank
    @Column(name = "factors_json", nullable = false, columnDefinition = "LONGTEXT")
    private String factorsJson;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "data_origin", nullable = false, length = 30)
    private DataOrigin dataOrigin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id", nullable = true)
    private DataSourceInfo dataSource;

    public Locality getLocality() { return locality; }
    public void setLocality(Locality locality) { this.locality = locality; }

    public Instant getAssessedAt() { return assessedAt; }
    public void setAssessedAt(Instant assessedAt) { this.assessedAt = assessedAt; }

    public Severity getRiskLevel() { return riskLevel; }
    public void setRiskLevel(Severity riskLevel) { this.riskLevel = riskLevel; }

    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public BigDecimal getRainfall24hMm() { return rainfall24hMm; }
    public void setRainfall24hMm(BigDecimal rainfall24hMm) { this.rainfall24hMm = rainfall24hMm; }

    public String getFactorsJson() { return factorsJson; }
    public void setFactorsJson(String factorsJson) { this.factorsJson = factorsJson; }

    public DataOrigin getDataOrigin() { return dataOrigin; }
    public void setDataOrigin(DataOrigin dataOrigin) { this.dataOrigin = dataOrigin; }

    public DataSourceInfo getDataSource() { return dataSource; }
    public void setDataSource(DataSourceInfo dataSource) { this.dataSource = dataSource; }
}
