package com.aquasense.domain;

import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.WaterPointStatus;
import com.aquasense.domain.enums.WaterPointType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "water_points")
public class WaterPoint extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "locality_id", nullable = false)
    private Locality locality;

    @NotBlank
    @Size(max = 200)
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "point_type", nullable = false, length = 30)
    private WaterPointType pointType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 30)
    private WaterPointStatus status = WaterPointStatus.UNKNOWN;

    @NotNull
    @DecimalMin("-90")
    @DecimalMax("90")
    @Column(name = "latitude", nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @NotNull
    @DecimalMin("-180")
    @DecimalMax("180")
    @Column(name = "longitude", nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Size(max = 300)
    @Column(name = "address", nullable = true, length = 300)
    private String address;

    @DecimalMin("0")
    @Column(name = "capacity_kl", nullable = true, precision = 8, scale = 2)
    private BigDecimal capacityKl;

    @Column(name = "status_updated_at", nullable = true)
    private Instant statusUpdatedAt;

    @Column(name = "is_verified", nullable = false)
    private boolean verified = false;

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

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) { createdAt = Instant.now(); }
        if (updatedAt == null) { updatedAt = Instant.now(); }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Locality getLocality() { return locality; }
    public void setLocality(Locality locality) { this.locality = locality; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public WaterPointType getPointType() { return pointType; }
    public void setPointType(WaterPointType pointType) { this.pointType = pointType; }

    public WaterPointStatus getStatus() { return status; }
    public void setStatus(WaterPointStatus status) { this.status = status; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public BigDecimal getCapacityKl() { return capacityKl; }
    public void setCapacityKl(BigDecimal capacityKl) { this.capacityKl = capacityKl; }

    public Instant getStatusUpdatedAt() { return statusUpdatedAt; }
    public void setStatusUpdatedAt(Instant statusUpdatedAt) { this.statusUpdatedAt = statusUpdatedAt; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public DataOrigin getDataOrigin() { return dataOrigin; }
    public void setDataOrigin(DataOrigin dataOrigin) { this.dataOrigin = dataOrigin; }

    public DataSourceInfo getDataSource() { return dataSource; }
    public void setDataSource(DataSourceInfo dataSource) { this.dataSource = dataSource; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
