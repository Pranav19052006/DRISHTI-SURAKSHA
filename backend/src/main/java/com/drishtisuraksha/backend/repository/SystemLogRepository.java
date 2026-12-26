package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.SystemLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemLogRepository extends JpaRepository<SystemLog, Long> {
    Page<SystemLog> findByUserId(Long userId, Pageable pageable);
    Page<SystemLog> findByActionType(String actionType, Pageable pageable);
}
