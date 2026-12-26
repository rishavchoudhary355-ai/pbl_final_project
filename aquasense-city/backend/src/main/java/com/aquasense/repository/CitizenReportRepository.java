package com.aquasense.repository;

import com.aquasense.domain.CitizenReport;
import com.aquasense.domain.enums.ReportCategory;
import com.aquasense.domain.enums.ReportStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitizenReportRepository extends JpaRepository<CitizenReport, Long> {
    Optional<CitizenReport> findByPublicId(String publicId);

    List<CitizenReport> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** Ownership-safe lookup: returns empty if the report belongs to someone else. */
    Optional<CitizenReport> findByPublicIdAndUserId(String publicId, Long userId);

    List<CitizenReport> findByStatusOrderByCreatedAtDesc(ReportStatus status);

    List<CitizenReport> findByCategoryAndStatus(ReportCategory category, ReportStatus status);
}
