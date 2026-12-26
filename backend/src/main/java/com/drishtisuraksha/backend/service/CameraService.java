package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.request.CameraRequest;
import com.drishtisuraksha.backend.dto.response.CameraResponse;
import com.drishtisuraksha.backend.entity.Camera;
import com.drishtisuraksha.backend.enums.CameraStatus;
import com.drishtisuraksha.backend.exception.DuplicateResourceException;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.repository.CameraRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CameraService {

    private final CameraRepository cameraRepository;

    public CameraService(CameraRepository cameraRepository) {
        this.cameraRepository = cameraRepository;
    }

    @Transactional
    public CameraResponse registerCamera(CameraRequest request) {
        String normalizedCode = request.getCameraCode().trim().toUpperCase();
        if (cameraRepository.existsByCameraCode(normalizedCode)) {
            throw new DuplicateResourceException("Camera code already exists: " + normalizedCode);
        }

        Camera camera = new Camera();
        camera.setCameraName(request.getCameraName().trim());
        camera.setCameraCode(normalizedCode);
        camera.setLocationName(request.getLocationName().trim());
        camera.setLatitude(request.getLatitude());
        camera.setLongitude(request.getLongitude());
        camera.setStreamUrl(request.getStreamUrl());
        camera.setCameraStatus(CameraStatus.ONLINE);

        return CameraResponse.from(cameraRepository.save(camera));
    }

    @Transactional(readOnly = true)
    public Page<CameraResponse> getAllCameras(Pageable pageable) {
        return cameraRepository.findAll(pageable).map(CameraResponse::from);
    }

    @Transactional(readOnly = true)
    public CameraResponse getCameraById(Long id) {
        return CameraResponse.from(findEntityById(id));
    }

    @Transactional
    public CameraResponse updateCamera(Long id, CameraRequest request) {
        Camera camera = findEntityById(id);
        String newCode = request.getCameraCode().trim().toUpperCase();
        if (!camera.getCameraCode().equals(newCode) && cameraRepository.existsByCameraCode(newCode)) {
            throw new DuplicateResourceException("Camera code already exists: " + newCode);
        }

        camera.setCameraName(request.getCameraName().trim());
        camera.setCameraCode(newCode);
        camera.setLocationName(request.getLocationName().trim());
        camera.setLatitude(request.getLatitude());
        camera.setLongitude(request.getLongitude());
        camera.setStreamUrl(request.getStreamUrl());

        return CameraResponse.from(cameraRepository.save(camera));
    }

    @Transactional
    public CameraResponse updateCameraStatus(Long id, CameraStatus status) {
        Camera camera = findEntityById(id);
        camera.setCameraStatus(status);
        return CameraResponse.from(cameraRepository.save(camera));
    }

    @Transactional(readOnly = true)
    public Camera findEntityById(Long id) {
        return cameraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Camera not found with id: " + id));
    }
}
