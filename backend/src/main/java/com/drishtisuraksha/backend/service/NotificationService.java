package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.response.AlertResponse;
import com.drishtisuraksha.backend.entity.EmergencyAlert;
import com.drishtisuraksha.backend.enums.AlertStatus;
import com.drishtisuraksha.backend.enums.UserRole;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.repository.EmergencyAlertRepository;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private final EmergencyAlertRepository alertRepository;

    public NotificationService(EmergencyAlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> getNotificationsForUser(CustomUserDetails user, Pageable pageable) {
        if (user.getRole() == UserRole.ADMIN) {
            return alertRepository.findAllByOrderByCreatedAtDesc(pageable).map(AlertResponse::from);
        }
        return alertRepository.findByRecipientRoleOrderByCreatedAtDesc(user.getRole(), pageable).map(AlertResponse::from);
    }

    @Transactional(readOnly = true)
    public long getUnreadCountForUser(CustomUserDetails user) {
        if (user.getRole() == UserRole.ADMIN) {
            return alertRepository.countByAlertStatusNot(AlertStatus.ACKNOWLEDGED);
        }
        return alertRepository.countByRecipientRoleAndAlertStatusNot(user.getRole(), AlertStatus.ACKNOWLEDGED);
    }

    @Transactional(readOnly = true)
    public AlertResponse getNotificationById(Long id, CustomUserDetails user) {
        EmergencyAlert alert = findAndAuthorize(id, user);
        return AlertResponse.from(alert);
    }

    @Transactional
    public AlertResponse markAsRead(Long id, CustomUserDetails user) {
        EmergencyAlert alert = findAndAuthorize(id, user);
        alert.setAlertStatus(AlertStatus.ACKNOWLEDGED);
        if (alert.getAcknowledgedAt() == null) {
            alert.setAcknowledgedAt(Instant.now());
        }
        return AlertResponse.from(alertRepository.save(alert));
    }

    @Transactional
    public int markAllAsRead(CustomUserDetails user) {
        List<EmergencyAlert> unread = user.getRole() == UserRole.ADMIN
                ? alertRepository.findByAlertStatusNot(AlertStatus.ACKNOWLEDGED)
                : alertRepository.findByRecipientRoleAndAlertStatusNot(user.getRole(), AlertStatus.ACKNOWLEDGED);

        Instant now = Instant.now();
        for (EmergencyAlert alert : unread) {
            alert.setAlertStatus(AlertStatus.ACKNOWLEDGED);
            alert.setAcknowledgedAt(now);
        }
        alertRepository.saveAll(unread);
        return unread.size();
    }

    private EmergencyAlert findAndAuthorize(Long id, CustomUserDetails user) {
        EmergencyAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
        if (user.getRole() != UserRole.ADMIN && alert.getRecipientRole() != user.getRole()) {
            throw new AccessDeniedException("You do not have permission to access this notification.");
        }
        return alert;
    }
}
