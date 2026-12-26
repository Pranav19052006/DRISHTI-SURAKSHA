package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.Camera;
import com.drishtisuraksha.backend.enums.CameraStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CameraRepository extends JpaRepository<Camera, Long> {
    Optional<Camera> findByCameraCode(String cameraCode);
    boolean existsByCameraCode(String cameraCode);
    Page<Camera> findByCameraStatus(CameraStatus cameraStatus, Pageable pageable);
    long countByCameraStatus(CameraStatus cameraStatus);
}
