package com.drishtisuraksha.backend.analytics.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates rule-based operational insights strictly from aggregated database metrics.
 * Never fabricates statistics or predictions.
 */
@Service
public class InsightService {

    private final AnalyticsService analyticsService;

    public InsightService(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> generateOperationalInsights() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate currentStart = today.minusDays(6);
        LocalDate prevEnd = currentStart.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(6);

        Map<String, Object> currentOverview = analyticsService.getOverview(currentStart, today, null, null);
        Map<String, Object> prevOverview = analyticsService.getOverview(prevStart, prevEnd, null, null);
        Map<String, Object> falseAlarmStats = analyticsService.getFalseAlarmAnalytics(null, null);
        Map<String, Object> teamStats = analyticsService.getResponseTeamAnalytics();

        long currentTotal = ((Number) currentOverview.get("totalIncidents")).longValue();
        long prevTotal = ((Number) prevOverview.get("totalIncidents")).longValue();
        long pendingCount = ((Number) currentOverview.get("pendingVerification")).longValue();
        long availableTeams = ((Number) teamStats.get("availableTeams")).longValue();
        double falseAlarmRate = ((Number) falseAlarmStats.get("falseAlarmRatePercent")).doubleValue();

        List<Map<String, Object>> insights = new ArrayList<>();

        if (prevTotal > 0) {
            double pct = Math.round(((currentTotal - prevTotal) * 1000.0) / prevTotal) / 10.0;
            insights.add(Map.of(
                    "category", "VOLUME_TREND",
                    "message", "Incident volume changed by " + pct + "% compared with the previous 7-day period (" + prevTotal + " -> " + currentTotal + ").",
                    "period", currentStart + " to " + today
            ));
        } else {
            insights.add(Map.of(
                    "category", "VOLUME_TREND",
                    "message", "Recorded " + currentTotal + " incident(s) in the last 7 days (previous 7-day period had 0 records).",
                    "period", currentStart + " to " + today
            ));
        }

        if (pendingCount > 0) {
            insights.add(Map.of(
                    "category", "VERIFICATION_BACKLOG",
                    "message", pendingCount + " incident(s) are currently awaiting human operator verification.",
                    "period", "Current"
            ));
        }

        if (falseAlarmRate >= 30.0) {
            insights.add(Map.of(
                    "category", "FALSE_ALARM_RATE",
                    "message", "False alarm rate is " + falseAlarmRate + "% across reviewed incidents.",
                    "period", "All reviewed"
            ));
        }

        if (availableTeams <= 1) {
            insights.add(Map.of(
                    "category", "TEAM_AVAILABILITY",
                    "message", "Low simulated response team availability: " + availableTeams + " unit(s) currently AVAILABLE.",
                    "period", "Current"
            ));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", Instant.now().toString());
        result.put("insights", insights);
        return result;
    }
}
