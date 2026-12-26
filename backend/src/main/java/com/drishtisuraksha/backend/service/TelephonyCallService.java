package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.CallStatus;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.exception.DuplicateResourceException;
import com.drishtisuraksha.backend.repository.EmergencyCallLogRepository;
import com.drishtisuraksha.backend.repository.SystemLogRepository;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Initiates outgoing emergency calls (TEST_MODE simulation by default, or Twilio REST API
 * when explicitly enabled via environment variables). Never triggers real calls for unverified incidents.
 */
@Service
public class TelephonyCallService {

    private static final int MAX_ATTEMPTS_PER_INCIDENT = 3;
    private static final List<CallStatus> NON_DUPLICATE_ACTIVE_OR_SUCCESS = List.of(
            CallStatus.INITIATED,
            CallStatus.SIMULATED_SUCCESS,
            CallStatus.RINGING,
            CallStatus.COMPLETED
    );

    private final EmergencyCallLogRepository callLogRepository;
    private final IncidentService incidentService;
    private final EmergencyClassificationService classificationService;
    private final EmergencyContactService contactService;
    private final UserService userService;
    private final SystemLogRepository systemLogRepository;

    @Value("${drishti.calling.enabled:false}")
    private boolean callingEnabled;

    @Value("${drishti.calling.auto-on-ai:false}")
    private boolean autoCallOnAi;

    @Value("${drishti.calling.mode:TEST_MODE}")
    private String callingMode;

    @Value("${drishti.calling.twilio.account-sid:}")
    private String twilioAccountSid;

    @Value("${drishti.calling.twilio.auth-token:}")
    private String twilioAuthToken;

    @Value("${drishti.calling.twilio.from-number:}")
    private String twilioFromNumber;

    public TelephonyCallService(
            EmergencyCallLogRepository callLogRepository,
            IncidentService incidentService,
            EmergencyClassificationService classificationService,
            EmergencyContactService contactService,
            UserService userService,
            SystemLogRepository systemLogRepository
    ) {
        this.callLogRepository = callLogRepository;
        this.incidentService = incidentService;
        this.classificationService = classificationService;
        this.contactService = contactService;
        this.userService = userService;
        this.systemLogRepository = systemLogRepository;
    }

    public Map<String, Object> getProviderStatus() {
        boolean twilioConfigured = twilioAccountSid != null && !twilioAccountSid.isBlank()
                && twilioAuthToken != null && !twilioAuthToken.isBlank()
                && twilioFromNumber != null && !twilioFromNumber.isBlank();

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("callingEnabled", callingEnabled);
        m.put("mode", callingEnabled && twilioConfigured ? "LIVE_TWILIO" : "TEST_MODE");
        m.put("twilioConfigured", twilioConfigured);
        return m;
    }

    @Transactional
    public Map<String, Object> initiateIncidentCall(Long incidentId, boolean retry, CustomUserDetails actor) {
        Incident incident = incidentService.findEntityById(incidentId);
        if (incident.getIncidentStatus() == IncidentStatus.DETECTED
                || incident.getIncidentStatus() == IncidentStatus.PENDING_VERIFICATION
                || incident.getIncidentStatus() == IncidentStatus.FALSE_ALARM) {
            throw new BadRequestException("Operator verification is required before initiating an outgoing call.");
        }

        if (!retry && callLogRepository.existsByIncidentIdAndCallStatusIn(incidentId, NON_DUPLICATE_ACTIVE_OR_SUCCESS)) {
            throw new DuplicateResourceException("An outgoing call has already been initiated or completed for this incident.");
        }

        long priorAttempts = callLogRepository.countByIncidentId(incidentId);
        if (priorAttempts >= MAX_ATTEMPTS_PER_INCIDENT) {
            throw new BadRequestException("Maximum call retry limit (" + MAX_ATTEMPTS_PER_INCIDENT + ") reached for incident.");
        }

        EmergencyContact contact = classificationService.resolveContactForIncident(incident);
        if (!contact.isActive()) {
            throw new BadRequestException("Target emergency contact is currently disabled: " + contact.getContactCategory());
        }

        User caller = actor != null ? userService.findEntityById(actor.getId()) : null;
        return executeAndLogCall(incident, incident.getIncidentType().name(), contact, (int) priorAttempts + 1, caller);
    }

    @Transactional
    public void initiateAutoAiCall(Incident incident) {
        if (!autoCallOnAi || !callingEnabled || incident == null || incident.getId() == null) {
            return;
        }
        if (callLogRepository.existsByIncidentIdAndCallStatusIn(incident.getId(), NON_DUPLICATE_ACTIVE_OR_SUCCESS)) {
            return;
        }
        EmergencyContact contact = classificationService.resolveContactForIncident(incident);
        if (!contact.isActive()) {
            return;
        }
        executeAndLogCall(incident, incident.getIncidentType().name(), contact, 1, null);
    }

    @Transactional
    public Map<String, Object> simulateTestCall(EmergencyContactCategory category, CustomUserDetails actor) {
        EmergencyContact contact = contactService.getByCategory(category);
        User caller = actor != null ? userService.findEntityById(actor.getId()) : null;
        return executeAndLogCall(null, "TEST_SIMULATION", contact, 1, caller);
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> getAllCallLogs(Pageable pageable) {
        return callLogRepository.findAllByOrderByAttemptedAtDesc(pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCallsForIncident(Long incidentId) {
        return callLogRepository.findByIncidentIdOrderByAttemptedAtDesc(incidentId).stream()
                .map(this::toDto)
                .toList();
    }

    private Map<String, Object> executeAndLogCall(
            Incident incident,
            String emergencyCategory,
            EmergencyContact contact,
            int attemptNumber,
            User caller
    ) {
        boolean canUseTwilio = callingEnabled
                && "LIVE_TWILIO".equalsIgnoreCase(callingMode)
                && twilioAccountSid != null && !twilioAccountSid.isBlank()
                && twilioAuthToken != null && !twilioAuthToken.isBlank()
                && twilioFromNumber != null && !twilioFromNumber.isBlank();

        EmergencyCallLog log = new EmergencyCallLog();
        log.setIncident(incident);
        log.setEmergencyCategory(emergencyCategory);
        log.setContactCategory(contact.getContactCategory());
        log.setContactNumber(contact.getPhoneNumber());
        log.setAttemptNumber(attemptNumber);
        log.setInitiatedBy(caller);

        if (!canUseTwilio || incident == null) {
            log.setCallProvider("DRISHTI_TEST_SIMULATOR");
            log.setCallMode("TEST_MODE");
            log.setCallStatus(CallStatus.SIMULATED_SUCCESS);
            log.setProviderReferenceId("SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        } else {
            invokeTwilioCall(log, incident, contact);
        }

        EmergencyCallLog saved = callLogRepository.save(log);

        String locationUrl = null;
        String locationShareStatus = "NO_COORDINATES";
        if (incident != null && incident.getLatitude() != null && incident.getLongitude() != null) {
            locationUrl = "https://www.google.com/maps?q="
                    + incident.getLatitude().toPlainString() + "," + incident.getLongitude().toPlainString();
            String smsBody = "DRISHTI SURAKSHA ALERT: Incident " + incident.getIncidentCode()
                    + " (" + incident.getIncidentType().name() + "). Location: " + locationUrl;
            locationShareStatus = canUseTwilio
                    ? sendTwilioLocationSms(contact.getPhoneNumber(), smsBody)
                    : "SIMULATED_LOCATION_SENT";
        }

        if (systemLogRepository != null) {
            SystemLog sysLog = new SystemLog();
            sysLog.setUser(caller);
            sysLog.setActionType("EMERGENCY_CALL_" + saved.getCallStatus().name());
            sysLog.setModuleName("EMERGENCY_CALLING");
            sysLog.setDescription("Call attempt #" + attemptNumber + " (" + saved.getCallMode() + ") to "
                    + contact.getContactCategory() + " | Location Share: " + locationShareStatus
                    + (locationUrl != null ? " (" + locationUrl + ")" : ""));
            systemLogRepository.save(sysLog);
        }

        Map<String, Object> dto = toDto(saved);
        dto.put("locationShareUrl", locationUrl);
        dto.put("locationShareStatus", locationShareStatus);
        dto.put("locationSharedTo", contact.getPhoneNumber());
        return dto;
    }

    private String sendTwilioLocationSms(String toNumber, String smsBody) {
        try {
            String auth = Base64.getEncoder().encodeToString(
                    (twilioAccountSid + ":" + twilioAuthToken).getBytes(StandardCharsets.UTF_8)
            );
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("To", toNumber);
            form.add("From", twilioFromNumber);
            form.add("Body", smsBody);

            RestClient client = RestClient.create("https://api.twilio.com");
            client.post()
                    .uri("/2010-04-01/Accounts/" + twilioAccountSid + "/Messages.json")
                    .header("Authorization", "Basic " + auth)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
            return "SENT_VIA_TWILIO_SMS";
        } catch (Exception ex) {
            return "SMS_FAILED_" + ex.getClass().getSimpleName();
        }
    }

    private void invokeTwilioCall(EmergencyCallLog log, Incident incident, EmergencyContact contact) {
        log.setCallProvider("TWILIO");
        log.setCallMode("LIVE_TWILIO");
        try {
            String auth = Base64.getEncoder().encodeToString(
                    (twilioAccountSid + ":" + twilioAuthToken).getBytes(StandardCharsets.UTF_8)
            );
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("To", contact.getPhoneNumber());
            form.add("From", twilioFromNumber);
            form.add("Url", "http://demo.twilio.com/docs/voice.xml");

            RestClient client = RestClient.create("https://api.twilio.com");
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = client.post()
                    .uri("/2010-04-01/Accounts/" + twilioAccountSid + "/Calls.json")
                    .header("Authorization", "Basic " + auth)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);

            log.setCallStatus(CallStatus.INITIATED);
            log.setProviderReferenceId(resp != null && resp.get("sid") != null ? String.valueOf(resp.get("sid")) : null);
        } catch (Exception ex) {
            log.setCallStatus(CallStatus.FAILED);
            log.setErrorMessage("Twilio call failed: " + ex.getClass().getSimpleName());
        }
    }

    public Map<String, Object> toDto(EmergencyCallLog c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("incidentId", c.getIncident() != null ? c.getIncident().getId() : null);
        m.put("incidentCode", c.getIncident() != null ? c.getIncident().getIncidentCode() : null);
        m.put("emergencyCategory", c.getEmergencyCategory());
        m.put("contactCategory", c.getContactCategory());
        m.put("contactNumber", c.getContactNumber());
        m.put("callProvider", c.getCallProvider());
        m.put("callMode", c.getCallMode());
        m.put("callStatus", c.getCallStatus());
        m.put("providerReferenceId", c.getProviderReferenceId());
        m.put("attemptNumber", c.getAttemptNumber());
        m.put("errorMessage", c.getErrorMessage());
        m.put("attemptedAt", c.getAttemptedAt());
        return m;
    }
}
