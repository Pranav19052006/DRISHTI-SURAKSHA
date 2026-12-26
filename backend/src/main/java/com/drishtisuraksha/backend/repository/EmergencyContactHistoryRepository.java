package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.EmergencyContactHistory;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmergencyContactHistoryRepository extends JpaRepository<EmergencyContactHistory, Long> {
    List<EmergencyContactHistory> findByContactCategoryOrderByUpdatedAtDesc(EmergencyContactCategory category);
}
