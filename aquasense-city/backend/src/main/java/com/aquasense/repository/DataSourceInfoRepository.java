package com.aquasense.repository;

import com.aquasense.domain.DataSourceInfo;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DataSourceInfoRepository extends JpaRepository<DataSourceInfo, Long> {
    Optional<DataSourceInfo> findByCode(String code);
}
