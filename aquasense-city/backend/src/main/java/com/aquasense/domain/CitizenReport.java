package com.aquasense.domain;

import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.ReportCategory;
import com.aquasense.domain.enums.ReportSource;
import com.aquasense.domain.enums.ReportStatus;
import com.aquasense.domain.enums.Severity;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "citizen_reports")
public class CitizenReport extends BaseEntity {

    @Column(name = "public_id", nullable = false, columnDefinition = "CHAR(36)")
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = true)
    private User user;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "category", nullable = false, length = 30)
    private ReportCategory category;

    @NotBlank
    @Size(max = 2000)
    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "severity", nullable = false, length = 20)
    private Severity severity = Severity.MODERATE;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private ReportStatus status = ReportStatus.SUBMITTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "locality_id", nullable = true)
    private Locality locality;

    @Size(max = 255)
    @Column(name = "location_text", nullable = true, length = 255)
    private String locationText;

    @DecimalMin("-90")
    @DecimalMax("90")
    @Column(name = "latitude", nullable = true, precision = 9, scale = 6)
    private BigDecimal latitude;

    @DecimalMin("-180")
    @DecimalMax("180")
    @Column(name = "longitude", nullable = true, precision = 9, scale = 6)
    private BigDecimal longitude;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "water_point_id", nullable = true)
    private WaterPoint waterPoint;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "image_upload_id", nullable = true)
    private ImageUpload imageUpload;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "source", nullable = false, length = 20)
    private ReportSource source = ReportSource.WEB;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "data_origin", nullable = false, length = 30)
    private DataOrigin dataOrigin = DataOrigin.CITIZEN_SUBMITTED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at", nullable = true)
    private Instant resolvedAt;

    @PrePersist
    void onCreate() {
        if (publicId == null) { publicId = UUID.randomUUID().toString(); }
        if (createdAt == null) { createdAt = Instant.now(); }
        if (updatedAt == null) { updatedAt = Instant.now(); }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public String getPublicId() { return publicId; }
    public void setPublicId(String publicId) { this.publicId = publicId; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public ReportCategory getCategory() { return category; }
    public void setCategory(ReportCategory category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }

    public ReportStatus getStatus() { return status; }
    public void setStatus(ReportStatus status) { this.status = status; }

    public Locality getLocality() { return locality; }
    public void setLocality(Locality locality) { this.locality = locality; }

    public String getLocationText() { return locationText; }
    public void setLocationText(String locationText) { this.locationText = locationText; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

    public WaterPoint getWaterPoint() { return waterPoint; }
    public void setWaterPoint(WaterPoint waterPoint) { this.waterPoint = waterPoint; }

    public ImageUpload getImageUpload() { return imageUpload; }
    public void setImageUpload(ImageUpload imageUpload) { this.imageUpload = imageUpload; }

    public ReportSource getSource() { return source; }
    public void setSource(ReportSource source) { this.source = source; }

    public DataOrigin getDataOrigin() { return dataOrigin; }
    public void setDataOrigin(DataOrigin dataOrigin) { this.dataOrigin = dataOrigin; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
