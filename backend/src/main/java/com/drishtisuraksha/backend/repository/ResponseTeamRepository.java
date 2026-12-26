package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.ResponseTeam;
import com.drishtisuraksha.backend.enums.TeamAvailability;
import com.drishtisuraksha.backend.enums.TeamType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResponseTeamRepository extends JpaRepository<ResponseTeam, Long> {
    List<ResponseTeam> findByAvailabilityStatusAndTeamType(TeamAvailability availabilityStatus, TeamType teamType);
    List<ResponseTeam> findByAvailabilityStatus(TeamAvailability availabilityStatus);
    Page<ResponseTeam> findByAvailabilityStatus(TeamAvailability availabilityStatus, Pageable pageable);
    long countByAvailabilityStatus(TeamAvailability availabilityStatus);
}
