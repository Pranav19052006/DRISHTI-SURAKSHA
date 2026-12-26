package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.request.ResponseTeamRequest;
import com.drishtisuraksha.backend.dto.response.DispatchResponse;
import com.drishtisuraksha.backend.dto.response.ResponseTeamResponse;
import com.drishtisuraksha.backend.entity.ResponseTeam;
import com.drishtisuraksha.backend.enums.TeamAvailability;
import com.drishtisuraksha.backend.enums.TeamType;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.repository.DispatchRequestRepository;
import com.drishtisuraksha.backend.repository.ResponseTeamRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ResponseTeamService {

    private final ResponseTeamRepository responseTeamRepository;
    private final DispatchRequestRepository dispatchRequestRepository;

    public ResponseTeamService(
            ResponseTeamRepository responseTeamRepository,
            DispatchRequestRepository dispatchRequestRepository
    ) {
        this.responseTeamRepository = responseTeamRepository;
        this.dispatchRequestRepository = dispatchRequestRepository;
    }

    @Transactional
    public ResponseTeamResponse registerTeam(ResponseTeamRequest request) {
        ResponseTeam team = new ResponseTeam();
        team.setTeamName(request.getTeamName().trim());
        team.setTeamType(request.getTeamType());
        team.setContactNumber(request.getContactNumber().trim());
        team.setAvailabilityStatus(TeamAvailability.AVAILABLE);
        team.setCurrentLatitude(request.getCurrentLatitude());
        team.setCurrentLongitude(request.getCurrentLongitude());

        return ResponseTeamResponse.from(responseTeamRepository.save(team));
    }

    @Transactional(readOnly = true)
    public Page<ResponseTeamResponse> getAllTeams(Pageable pageable) {
        return responseTeamRepository.findAll(pageable).map(ResponseTeamResponse::from);
    }

    @Transactional(readOnly = true)
    public List<ResponseTeamResponse> getAvailableTeams(TeamType teamType) {
        List<ResponseTeam> teams = teamType != null
                ? responseTeamRepository.findByAvailabilityStatusAndTeamType(TeamAvailability.AVAILABLE, teamType)
                : responseTeamRepository.findByAvailabilityStatus(TeamAvailability.AVAILABLE);
        return teams.stream().map(ResponseTeamResponse::from).toList();
    }

    @Transactional
    public ResponseTeamResponse updateAvailability(Long id, TeamAvailability availability) {
        ResponseTeam team = findEntityById(id);
        team.setAvailabilityStatus(availability);
        return ResponseTeamResponse.from(responseTeamRepository.save(team));
    }

    @Transactional
    public ResponseTeamResponse updateTeam(Long id, ResponseTeamRequest request) {
        ResponseTeam team = findEntityById(id);
        team.setTeamName(request.getTeamName().trim());
        team.setTeamType(request.getTeamType());
        team.setContactNumber(request.getContactNumber().trim());
        team.setCurrentLatitude(request.getCurrentLatitude());
        team.setCurrentLongitude(request.getCurrentLongitude());
        return ResponseTeamResponse.from(responseTeamRepository.save(team));
    }

    @Transactional(readOnly = true)
    public Page<DispatchResponse> getTeamHistory(Long teamId, Pageable pageable) {
        findEntityById(teamId);
        return dispatchRequestRepository.findByTeamId(teamId, pageable).map(DispatchResponse::from);
    }

    @Transactional(readOnly = true)
    public ResponseTeam findEntityById(Long id) {
        return responseTeamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Response team not found with id: " + id));
    }
}
