package com.aquasense.repository;

import com.aquasense.domain.ImageUpload;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImageUploadRepository extends JpaRepository<ImageUpload, Long> {
    Optional<ImageUpload> findByPublicId(String publicId);

    /** Ownership-safe lookup: only the uploader gets a result. */
    Optional<ImageUpload> findByPublicIdAndUploadedById(String publicId, Long userId);
}
