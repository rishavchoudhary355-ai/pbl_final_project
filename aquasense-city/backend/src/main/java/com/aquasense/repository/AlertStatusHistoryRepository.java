package com.aquasense.repository;

import com.aquasense.domain.AlertStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertStatusHistoryRepository extends JpaRepository<AlertStatusHistory, Long> {
    List<AlertStatusHistory> findByAlertIdOrderByChangedAtAsc(Long alertId);
}
