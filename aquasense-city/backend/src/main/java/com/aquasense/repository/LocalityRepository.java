package com.aquasense.repository;

import com.aquasense.domain.Locality;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalityRepository extends JpaRepository<Locality, Long> {
    List<Locality> findByCityIdOrderByNameAsc(Long cityId);

    Optional<Locality> findByCityIdAndCode(Long cityId, String code);
}
