package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.EmergencyContact;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmergencyContactRepository extends JpaRepository<EmergencyContact, Long> {
    Optional<EmergencyContact> findByContactCategory(EmergencyContactCategory contactCategory);
}
