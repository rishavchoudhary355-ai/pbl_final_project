package com.aquasense.domain;

import com.aquasense.domain.enums.Severity;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    /** Same value as users.id (shared primary key). Set it from the owning User before saving. */
    @Id
    @Column(name = "user_id")
    private Long userId;

    /** Read-only link to the owner; userId is the writable side. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    @NotBlank
    @Size(max = 80)
    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Size(max = 240)
    @Column(name = "bio", nullable = true, length = 240)
    private String bio;

    @Size(max = 300)
    @Column(name = "avatar_path", nullable = true, length = 300)
    private String avatarPath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preferred_locality_id", nullable = true)
    private Locality preferredLocality;

    @Column(name = "alert_email_enabled", nullable = false)
    private boolean alertEmailEnabled = false;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "alert_min_severity", nullable = false, length = 20)
    private Severity alertMinSeverity = Severity.MODERATE;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (updatedAt == null) { updatedAt = Instant.now(); }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public User getUser() { return user; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserProfile other)) return false;
        return userId != null && userId.equals(other.userId);
    }

    @Override
    public int hashCode() { return UserProfile.class.hashCode(); }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }

    public Locality getPreferredLocality() { return preferredLocality; }
    public void setPreferredLocality(Locality preferredLocality) { this.preferredLocality = preferredLocality; }

    public boolean isAlertEmailEnabled() { return alertEmailEnabled; }
    public void setAlertEmailEnabled(boolean alertEmailEnabled) { this.alertEmailEnabled = alertEmailEnabled; }

    public Severity getAlertMinSeverity() { return alertMinSeverity; }
    public void setAlertMinSeverity(Severity alertMinSeverity) { this.alertMinSeverity = alertMinSeverity; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
