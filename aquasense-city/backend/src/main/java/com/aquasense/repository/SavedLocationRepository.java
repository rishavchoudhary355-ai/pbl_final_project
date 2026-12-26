package com.aquasense.repository;

import com.aquasense.domain.SavedLocation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedLocationRepository extends JpaRepository<SavedLocation, Long> {
    List<SavedLocation> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** Ownership-safe lookup: returns empty if the location belongs to someone else. */
    Optional<SavedLocation> findByIdAndUserId(Long id, Long userId);
}
