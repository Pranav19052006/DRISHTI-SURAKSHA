package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.EmergencyAlert;
import com.drishtisuraksha.backend.enums.AlertStatus;
import com.drishtisuraksha.backend.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmergencyAlertRepository extends JpaRepository<EmergencyAlert, Long> {
    Page<EmergencyAlert> findByAlertStatus(AlertStatus alertStatus, Pageable pageable);
    Page<EmergencyAlert> findByIncidentId(Long incidentId, Pageable pageable);
    Page<EmergencyAlert> findByRecipientRoleOrderByCreatedAtDesc(UserRole recipientRole, Pageable pageable);
    Page<EmergencyAlert> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByRecipientRoleAndAlertStatusNot(UserRole recipientRole, AlertStatus alertStatus);
    long countByAlertStatusNot(AlertStatus alertStatus);
    List<EmergencyAlert> findByRecipientRoleAndAlertStatusNot(UserRole recipientRole, AlertStatus alertStatus);
    List<EmergencyAlert> findByAlertStatusNot(AlertStatus alertStatus);
}
