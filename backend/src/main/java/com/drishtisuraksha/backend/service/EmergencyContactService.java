package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.entity.EmergencyContact;
import com.drishtisuraksha.backend.entity.EmergencyContactHistory;
import com.drishtisuraksha.backend.entity.SystemLog;
import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.repository.EmergencyContactHistoryRepository;
import com.drishtisuraksha.backend.repository.EmergencyContactRepository;
import com.drishtisuraksha.backend.repository.SystemLogRepository;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EmergencyContactService {

    private final EmergencyContactRepository contactRepository;
    private final EmergencyContactHistoryRepository historyRepository;
    private final UserService userService;
    private final SystemLogRepository systemLogRepository;

    public EmergencyContactService(
            EmergencyContactRepository contactRepository,
            EmergencyContactHistoryRepository historyRepository,
            UserService userService,
            SystemLogRepository systemLogRepository
    ) {
        this.contactRepository = contactRepository;
        this.historyRepository = historyRepository;
        this.userService = userService;
        this.systemLogRepository = systemLogRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllContacts() {
        return contactRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public EmergencyContact getByCategory(EmergencyContactCategory category) {
        return contactRepository.findByContactCategory(category)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency contact not configured for category: " + category));
    }

    @Transactional
    public Map<String, Object> updateContact(
            EmergencyContactCategory category,
            String phoneNumber,
            String contactName,
            boolean active,
            CustomUserDetails actor
    ) {
        String cleaned = phoneNumber == null ? "" : phoneNumber.trim();
        if (!cleaned.matches("^[+0-9\\-\\s]{7,20}$")) {
            throw new BadRequestException("Invalid phone number format.");
        }

        User admin = actor != null ? userService.findEntityById(actor.getId()) : null;
        EmergencyContact contact = contactRepository.findByContactCategory(category)
                .orElseGet(() -> {
                    EmergencyContact created = new EmergencyContact();
                    created.setContactCategory(category);
                    created.setContactName(category.name() + " Contact");
                    created.setPhoneNumber(cleaned);
                    return created;
                });

        String prev = contact.getId() != null ? contact.getPhoneNumber() : null;
        if (contactName != null && !contactName.isBlank()) {
            contact.setContactName(contactName.trim());
        }
        contact.setPhoneNumber(cleaned);
        contact.setActive(active);
        contact.setUpdatedBy(admin);
        EmergencyContact saved = contactRepository.save(contact);

        EmergencyContactHistory hist = new EmergencyContactHistory();
        hist.setContact(saved);
        hist.setContactCategory(category);
        hist.setPreviousNumber(prev);
        hist.setNewNumber(cleaned);
        hist.setUpdatedBy(admin);
        historyRepository.save(hist);

        if (systemLogRepository != null) {
            SystemLog log = new SystemLog();
            log.setUser(admin);
            log.setActionType("EMERGENCY_CONTACT_UPDATED");
            log.setModuleName("EMERGENCY_CONTACTS");
            log.setDescription("Updated " + category.name() + " test contact number.");
            systemLogRepository.save(log);
        }

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getHistory(EmergencyContactCategory category) {
        return historyRepository.findByContactCategoryOrderByUpdatedAtDesc(category).stream()
                .map(h -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", h.getId());
                    m.put("contactCategory", h.getContactCategory());
                    m.put("previousNumber", h.getPreviousNumber());
                    m.put("newNumber", h.getNewNumber());
                    m.put("updatedAt", h.getUpdatedAt());
                    return m;
                }).toList();
    }

    public Map<String, Object> toDto(EmergencyContact c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("contactCategory", c.getContactCategory());
        m.put("contactName", c.getContactName());
        m.put("phoneNumber", c.getPhoneNumber());
        m.put("active", c.isActive());
        m.put("updatedAt", c.getUpdatedAt());
        return m;
    }
}
