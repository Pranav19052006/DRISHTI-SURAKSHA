package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.ResponseHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResponseHistoryRepository extends JpaRepository<ResponseHistory, Long> {
    List<ResponseHistory> findByIncidentIdOrderByUpdatedAtAsc(Long incidentId);
}
