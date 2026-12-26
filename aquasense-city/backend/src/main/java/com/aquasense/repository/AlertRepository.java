package com.aquasense.repository;

import com.aquasense.domain.Alert;
import com.aquasense.domain.enums.AlertStatus;
import com.aquasense.domain.enums.Severity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    Optional<Alert> findByPublicId(String publicId);

    List<Alert> findByStatusOrderByCreatedAtDesc(AlertStatus status);

    List<Alert> findByStatusAndSeverity(AlertStatus status, Severity severity);

    /** Alerts that are linked to a report submitted by this user. */
    @Query("select a from Alert a join a.relatedReport r "
            + "where r.user.id = :userId and a.status in :statuses order by a.createdAt desc")
    List<Alert> findForUserReports(@Param("userId") Long userId, @Param("statuses") Collection<AlertStatus> statuses);

    /** Alerts for one locality at or above the given severities. */
    List<Alert> findByLocalityIdAndSeverityInAndStatusInOrderByCreatedAtDesc(
            Long localityId, Collection<Severity> severities, Collection<AlertStatus> statuses);
}
