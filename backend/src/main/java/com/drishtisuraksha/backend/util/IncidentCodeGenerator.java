package com.drishtisuraksha.backend.util;

import org.springframework.stereotype.Component;

import java.time.Year;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates unique incident codes in the format DS-YYYY-NNNN.
 */
@Component
public class IncidentCodeGenerator {

    private final AtomicInteger sequence = new AtomicInteger(1);

    public String generate(long existingCount) {
        int year = Year.now(ZoneOffset.UTC).getValue();
        long nextNumber = Math.max(existingCount + 1, sequence.getAndIncrement());
        return String.format("DS-%d-%04d", year, nextNumber);
    }
}
