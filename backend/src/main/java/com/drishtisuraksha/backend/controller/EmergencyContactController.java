package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.service.EmergencyContactService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/emergency-contacts")
public class EmergencyContactController {

    private final EmergencyContactService contactService;

    public EmergencyContactController(EmergencyContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok("Emergency contacts retrieved", contactService.getAllContacts()));
    }

    @PutMapping("/{category}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateContact(
            @PathVariable EmergencyContactCategory category,
            @RequestBody ContactUpdateBody body,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Emergency contact updated",
                contactService.updateContact(
                        category,
                        body.getPhoneNumber(),
                        body.getContactName(),
                        body.getActive() == null || body.getActive(),
                        currentUser
                )
        ));
    }

    @GetMapping("/{category}/history")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getHistory(@PathVariable EmergencyContactCategory category) {
        return ResponseEntity.ok(ApiResponse.ok("Contact history retrieved", contactService.getHistory(category)));
    }

    public static class ContactUpdateBody {
        @NotBlank
        private String phoneNumber;
        private String contactName;
        private Boolean active;

        public String getPhoneNumber() { return phoneNumber; }
        public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
        public String getContactName() { return contactName; }
        public void setContactName(String contactName) { this.contactName = contactName; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }
}
