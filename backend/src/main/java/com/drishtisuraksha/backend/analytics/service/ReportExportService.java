package com.drishtisuraksha.backend.analytics.service;

import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;
import com.drishtisuraksha.backend.repository.AiDetectionRepository;
import com.drishtisuraksha.backend.repository.DispatchRequestRepository;
import com.drishtisuraksha.backend.repository.SystemLogRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportExportService {

    private final AnalyticsService analyticsService;
    private final AiDetectionRepository aiDetectionRepository;
    private final DispatchRequestRepository dispatchRepository;
    private final SystemLogRepository systemLogRepository;

    public ReportExportService(
            AnalyticsService analyticsService,
            AiDetectionRepository aiDetectionRepository,
            DispatchRequestRepository dispatchRepository,
            SystemLogRepository systemLogRepository
    ) {
        this.analyticsService = analyticsService;
        this.aiDetectionRepository = aiDetectionRepository;
        this.dispatchRepository = dispatchRepository;
        this.systemLogRepository = systemLogRepository;
    }

    @Transactional
    public byte[] exportCsv(
            String reportType, LocalDate startDate, LocalDate endDate,
            IncidentType category, IncidentSeverity severity, IncidentStatus status
    ) {
        StringBuilder sb = new StringBuilder();
        switch (reportType.toLowerCase()) {
            case "ai-detections" -> {
                sb.append("DetectionID,CameraCode,DetectionType,ModelName,ConfidenceScore,IncidentCode,DetectedAt\n");
                for (AiDetection d : aiDetectionRepository.findAll(PageRequest.of(0, 1000)).getContent()) {
                    sb.append(csv(d.getId())).append(',')
                      .append(csv(d.getCamera().getCameraCode())).append(',')
                      .append(csv(d.getDetectionType())).append(',')
                      .append(csv(d.getModelName())).append(',')
                      .append(csv(d.getConfidenceScore())).append(',')
                      .append(csv(d.getIncident() != null ? d.getIncident().getIncidentCode() : "OBSERVATION_ONLY")).append(',')
                      .append(csv(d.getDetectedAt())).append('\n');
                }
            }
            case "dispatch" -> {
                sb.append("DispatchID,IncidentCode,TeamName,TeamType,Status,RequestTime,AssignedAt,CompletedAt\n");
                for (DispatchRequest d : dispatchRepository.findAll(PageRequest.of(0, 1000)).getContent()) {
                    sb.append(csv(d.getId())).append(',')
                      .append(csv(d.getIncident().getIncidentCode())).append(',')
                      .append(csv(d.getTeam().getTeamName())).append(',')
                      .append(csv(d.getTeam().getTeamType())).append(',')
                      .append(csv(d.getDispatchStatus())).append(',')
                      .append(csv(d.getRequestTime())).append(',')
                      .append(csv(d.getAssignedAt())).append(',')
                      .append(csv(d.getCompletedAt())).append('\n');
                }
            }
            default -> {
                sb.append("IncidentCode,Category,Severity,Status,CameraCode,DetectedAt,VerifiedAt,ResolvedAt\n");
                List<Incident> incidents = analyticsService.loadFilteredIncidents(startDate, endDate, category, severity, status);
                for (Incident inc : incidents) {
                    sb.append(csv(inc.getIncidentCode())).append(',')
                      .append(csv(inc.getIncidentType())).append(',')
                      .append(csv(inc.getSeverity())).append(',')
                      .append(csv(inc.getIncidentStatus())).append(',')
                      .append(csv(inc.getCamera().getCameraCode())).append(',')
                      .append(csv(inc.getDetectedAt())).append(',')
                      .append(csv(inc.getVerifiedAt())).append(',')
                      .append(csv(inc.getResolvedAt())).append('\n');
                }
            }
        }

        auditReportExport(reportType, "CSV");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional
    public byte[] exportPdf(
            String reportType, LocalDate startDate, LocalDate endDate,
            IncidentType category, IncidentSeverity severity, IncidentStatus status
    ) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 42, 42);
        PdfWriter.getInstance(doc, out);

        HeaderFooter footer = new HeaderFooter(new Phrase("DRISHTI SURAKSHA — Academic/Demo Report | Page "), true);
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.setFooter(footer);

        doc.open();
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, new Color(23, 45, 37));
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);

        doc.add(new Paragraph("DRISHTI SURAKSHA — " + reportType.toUpperCase() + " REPORT", titleFont));
        doc.add(new Paragraph("Generated (UTC): " + Instant.now()
                + " | Range: " + (startDate != null ? startDate : "ALL") + " to " + (endDate != null ? endDate : "ALL"), subFont));
        doc.add(new Paragraph("Source: MySQL drishti_suraksha (Demonstration/Academic Data)", subFont));
        doc.add(Chunk.NEWLINE);

        if ("ai-detections".equalsIgnoreCase(reportType)) {
            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            addHeaders(table, "ID", "Camera", "Type", "Model Score", "Detected At");
            for (AiDetection d : aiDetectionRepository.findAll(PageRequest.of(0, 200)).getContent()) {
                table.addCell(String.valueOf(d.getId()));
                table.addCell(d.getCamera().getCameraCode());
                table.addCell(d.getDetectionType());
                table.addCell(String.valueOf(d.getConfidenceScore()));
                table.addCell(String.valueOf(d.getDetectedAt()));
            }
            doc.add(table);
        } else if ("dispatch".equalsIgnoreCase(reportType)) {
            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            addHeaders(table, "ID", "Incident", "Simulated Team", "Status", "Requested");
            for (DispatchRequest d : dispatchRepository.findAll(PageRequest.of(0, 200)).getContent()) {
                table.addCell(String.valueOf(d.getId()));
                table.addCell(d.getIncident().getIncidentCode());
                table.addCell(d.getTeam().getTeamName());
                table.addCell(d.getDispatchStatus().name());
                table.addCell(String.valueOf(d.getRequestTime()));
            }
            doc.add(table);
        } else {
            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            addHeaders(table, "Code", "Category", "Severity", "Status", "Detected At");
            for (Incident inc : analyticsService.loadFilteredIncidents(startDate, endDate, category, severity, status)) {
                table.addCell(inc.getIncidentCode());
                table.addCell(inc.getIncidentType().name());
                table.addCell(inc.getSeverity().name());
                table.addCell(inc.getIncidentStatus().name());
                table.addCell(String.valueOf(inc.getDetectedAt()));
            }
            doc.add(table);
        }

        doc.close();
        auditReportExport(reportType, "PDF");
        return out.toByteArray();
    }

    private void addHeaders(PdfPTable table, String... headers) {
        Font hFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, hFont));
            cell.setBackgroundColor(new Color(23, 45, 37));
            cell.setPadding(6);
            table.addCell(cell);
        }
    }

    public static String csv(Object value) {
        if (value == null) return "";
        String s = String.valueOf(value).replace("\"", "\"\"");
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s + "\"";
        }
        return s;
    }

    private void auditReportExport(String reportType, String format) {
        if (systemLogRepository == null) return;
        SystemLog log = new SystemLog();
        log.setActionType("REPORT_EXPORTED");
        log.setModuleName("ANALYTICS_REPORTS");
        log.setDescription("Exported " + reportType + " report in " + format + " format.");
        systemLogRepository.save(log);
    }
}
