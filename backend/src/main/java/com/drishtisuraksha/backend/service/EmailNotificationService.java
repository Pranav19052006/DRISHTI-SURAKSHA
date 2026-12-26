package com.drishtisuraksha.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Extensible email notification service.
 * Does not send real emails or claim delivery unless SMTP is explicitly enabled.
 */
@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    @Value("${drishti.notifications.email.enabled:false}")
    private boolean emailEnabled;

    public boolean sendNotificationEmail(String recipientEmail, String subject, String body) {
        if (!emailEnabled) {
            log.debug("Email notifications disabled; skipping email delivery.");
            return false;
        }
        log.info("SMTP email dispatch requested for subject '{}', but SMTP transport is not configured.", subject);
        return false;
    }
}
