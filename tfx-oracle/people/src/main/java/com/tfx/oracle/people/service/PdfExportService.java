package com.tfx.oracle.people.service;

import com.tfx.oracle.people.model.TeamReport;
import com.tfx.oracle.people.model.TeamReport.DeveloperWorkSummary;
import com.tfx.oracle.people.model.TeamReport.JiraTaskSummary;
import com.tfx.oracle.people.model.QaTestingReport;
import com.tfx.oracle.people.model.Developer;
import com.tfx.oracle.people.model.ExecutiveReport;
import com.tfx.oracle.people.model.ExecutiveReport.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for exporting team reports to PDF format matching the frontend representation
 */
public class PdfExportService {
    private static final Logger logger = LoggerFactory.getLogger(PdfExportService.class);
    private final BambooHrIntegrationService bambooHrService;
    
    // PDF styling constants
    private static final float MARGIN = 50;
    private static final float TITLE_FONT_SIZE = 18;
    private static final float HEADER_FONT_SIZE = 14;
    private static final float BODY_FONT_SIZE = 10;
    private static final float SMALL_FONT_SIZE = 8;
    private static final float LINE_HEIGHT = 12;
    private static final float SECTION_SPACING = 20;
    
    // ThinkMarkets Colors - matching the teal/green branding
    private static final Color HEADER_COLOR = new Color(0.0f, 0.4f, 0.4f); // Dark teal
    private static final Color ACCENT_COLOR = new Color(0.2f, 0.6f, 0.5f); // ThinkMarkets teal
    private static final Color LIGHT_TEAL = new Color(0.9f, 0.97f, 0.96f); // Very light teal background
    private static final Color TEXT_COLOR = Color.BLACK;
    private static final Color LIGHT_GRAY = new Color(0.9f, 0.9f, 0.9f);
    
    public PdfExportService(BambooHrIntegrationService bambooHrService) {
        this.bambooHrService = bambooHrService;
    }
    
    /**
     * Export unified reports (team reports + QA testing report) to PDF file
     */
    public File exportUnifiedReportsToPdf(List<TeamReport> teamReports, QaTestingReport qaReport, LocalDate startDate, LocalDate endDate, String outputPath) throws IOException {
        logger.info("Exporting unified reports (teams: {}, QA testers: {}) to PDF: {}", 
                   teamReports.size(), qaReport != null ? qaReport.getQaTesterSummaries().size() : 0, outputPath);
        
        try (PDDocument document = new PDDocument()) {
            // Create title page
            createUnifiedTitlePage(document, teamReports, qaReport, startDate, endDate);
            
            // Create overall summary page with performance charts
            createOverallSummaryPage(document, teamReports, startDate, endDate);
            
            // Create combined team performance and QA testing report page
            createCombinedPerformanceAndQaPage(document, teamReports, qaReport);
            
            // Create individual team pages with detailed developer work (filter out teams with 0 tasks)
            for (TeamReport teamReport : teamReports) {
                if (teamReport.getTeamMetrics().getTotalJiraTasks() > 0) {
                    createTeamReportPage(document, teamReport);
                }
            }
            
            // Add zero-ticket developers report as final page
            createZeroTicketDevelopersReportPage(document, teamReports, startDate, endDate);
            
            // Save the document
            File outputFile = new File(outputPath);
            document.save(outputFile);
            
            logger.info("Successfully exported unified reports to PDF: {}", outputPath);
            return outputFile;
        }
    }

    /**
     * Export team reports to PDF file
     */
    public File exportTeamReportsToPdf(List<TeamReport> teamReports, LocalDate startDate, LocalDate endDate, String outputPath) throws IOException {
        logger.info("Exporting {} team reports to PDF: {}", teamReports.size(), outputPath);
        
        try (PDDocument document = new PDDocument()) {
            // Create title page
            createTitlePage(document, teamReports, startDate, endDate);
            
            // Create overall summary page
            createOverallSummaryPage(document, teamReports, startDate, endDate);
            
            // Create individual team pages with detailed developer work
            for (TeamReport teamReport : teamReports) {
                createTeamReportPage(document, teamReport);
            }
            
            // Save the document
            File outputFile = new File(outputPath);
            document.save(outputFile);
            
            logger.info("Successfully exported team reports to PDF: {}", outputPath);
            return outputFile;
        }
    }
    
    /**
     * Create unified title page (includes QA testing info)
     */
    private void createUnifiedTitlePage(PDDocument document, List<TeamReport> teamReports, QaTestingReport qaReport, LocalDate startDate, LocalDate endDate) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        
        try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
            float yPosition = page.getMediaBox().getHeight() - MARGIN - 100;
            
            // ThinkMarkets logo area (placeholder for now)
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.addRect(MARGIN, yPosition + 20, 200, 40);
            contentStream.fill();
            
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 16);
            contentStream.setNonStrokingColor(Color.WHITE);
            contentStream.newLineAtOffset(MARGIN + 10, yPosition + 35);
            contentStream.showText("ThinkMarkets");
            contentStream.endText();
            
            yPosition -= 20;
            
            // Title
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 24);
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Team Performance & QA Report");
            contentStream.endText();
            
            yPosition -= 40;
            
            // Date range
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), HEADER_FONT_SIZE);
            contentStream.setNonStrokingColor(TEXT_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Report Period: " + startDate.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")) + 
                                 " - " + endDate.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
            contentStream.endText();
            
            yPosition -= 30;
            
            // Generated date
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Generated: " + LocalDate.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
            contentStream.endText();
            
            yPosition -= 60;
            
            // Summary statistics (including QA)
            int totalTeams = teamReports.size();
            int totalDevelopers = teamReports.stream().mapToInt(tr -> tr.getDeveloperSummaries().size()).sum();
            int totalTasks = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalJiraTasks()).sum();
            int totalCommits = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalCommits()).sum();
            int totalPRs = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalPullRequests()).sum();
            int totalResearchTasks = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalResearchTasks()).sum();
            
            // QA statistics
            int qaTesters = qaReport != null ? qaReport.getQaTesterSummaries().size() : 0;
            int totalTestedTickets = qaReport != null ? qaReport.getQaTesterSummaries().stream()
                .mapToInt(qa -> qa.getTestedTickets().size()).sum() : 0;
            
            // Summary box with QA info
            String[] reportSummaryContent = {
                "Development Teams: " + totalTeams,
                "Developers: " + totalDevelopers,
                "QA Testers: " + qaTesters,
                "Jira Tasks: " + totalTasks,
                "QA Tested Tickets: " + totalTestedTickets,
                "Commits: " + totalCommits,
                "Pull Requests: " + totalPRs,
                "Research Tasks: " + totalResearchTasks
            };
            float reportSummaryHeight = 25 + (reportSummaryContent.length * 14) + 15;
            drawSummaryBox(contentStream, MARGIN, yPosition - reportSummaryHeight, 500, reportSummaryHeight, 
                          "Unified Report Summary", reportSummaryContent);
        }
    }

    /**
     * Create title page
     */
    private void createTitlePage(PDDocument document, List<TeamReport> teamReports, LocalDate startDate, LocalDate endDate) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        
        try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
            float yPosition = page.getMediaBox().getHeight() - MARGIN - 100;
            
            // Title
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 24);
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Team Performance Report");
            contentStream.endText();
            
            yPosition -= 40;
            
            // Date range
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), HEADER_FONT_SIZE);
            contentStream.setNonStrokingColor(TEXT_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Report Period: " + startDate.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")) + 
                                 " - " + endDate.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
            contentStream.endText();
            
            yPosition -= 30;
            
            // Generated date
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Generated: " + LocalDate.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
            contentStream.endText();
            
            yPosition -= 60;
            
            // Summary statistics
            int totalTeams = teamReports.size();
            int totalDevelopers = teamReports.stream().mapToInt(tr -> tr.getDeveloperSummaries().size()).sum();
            int totalTasks = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalJiraTasks()).sum();
            int totalCommits = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalCommits()).sum();
            int totalPRs = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalPullRequests()).sum();
            int totalResearchTasks = teamReports.stream().mapToInt(tr -> tr.getTeamMetrics().getTotalResearchTasks()).sum();
            
            // Summary box with dynamic height calculation
            String[] reportSummaryContent = {
                "Teams: " + totalTeams,
                "Developers: " + totalDevelopers,
                "Jira Tasks: " + totalTasks,
                "Commits: " + totalCommits,
                "Pull Requests: " + totalPRs,
                "Research Tasks: " + totalResearchTasks
            };
            float reportSummaryHeight = 25 + (reportSummaryContent.length * 14) + 15;
            drawSummaryBox(contentStream, MARGIN, yPosition - reportSummaryHeight, 500, reportSummaryHeight, 
                          "Report Summary", reportSummaryContent);
        }
    }
    
    /**
     * Create combined team performance and QA testing report page
     */
    private void createCombinedPerformanceAndQaPage(PDDocument document, List<TeamReport> teamReports, QaTestingReport qaReport) throws IOException {
        PDPage page = new PDPage();
        document.addPage(page);
        
        PDPageContentStream contentStream = new PDPageContentStream(document, page);
        float yPosition = page.getMediaBox().getHeight() - MARGIN - 30;
        
        // Page title
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.newLineAtOffset(MARGIN, yPosition);
        showTextSafely(contentStream, "Team Performance & QA Testing Overview");
        contentStream.endText();
        
        yPosition -= 70; // Increased spacing after main page title
        
        // Left column: Team Performance Comparison
        float leftColumnX = MARGIN;
        float rightColumnX = MARGIN + 270; // Split page into two columns
        float columnWidth = 250;
        
        // Store initial Y position for both columns to ensure alignment
        float sectionsStartY = yPosition;
        
        // Team Performance Section (Left column)
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(ACCENT_COLOR);
        contentStream.newLineAtOffset(leftColumnX, sectionsStartY);
        showTextSafely(contentStream, "Team Performance Insights");
        contentStream.endText();
        
        // QA Testing Section (Right column) - same Y position as left
        if (qaReport != null && !qaReport.getQaTesterSummaries().isEmpty()) {
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
            contentStream.setNonStrokingColor(ACCENT_COLOR);
            contentStream.newLineAtOffset(rightColumnX, sectionsStartY);
            showTextSafely(contentStream, "QA Testing Report");
            contentStream.endText();
        }
        
        // Move down for content - same for both columns
        float contentY = sectionsStartY - 40;
        
        // Team performance insights (Left column)
        List<TeamReport> activeTeams = teamReports.stream()
            .filter(team -> team.getTeamMetrics().getTotalJiraTasks() > 0)
            .collect(Collectors.toList());
        
        if (!activeTeams.isEmpty()) {
            // Performance insights summary
            String[] performanceInsights = generatePerformanceInsights(activeTeams);
            drawCompactSummaryBox(contentStream, leftColumnX, contentY - 80, columnWidth, 80, performanceInsights);
            
            // Compact team performance table
            drawCompactTeamPerformanceTable(contentStream, activeTeams, leftColumnX, contentY - 100);
        }
        
        // QA Testing content (Right column) - aligned with left column
        if (qaReport != null && !qaReport.getQaTesterSummaries().isEmpty()) {
            // QA summary metrics
            String[] qaSummary = {
                "Total QA Testers: " + qaReport.getQaTesterSummaries().size(),
                "Total Tickets Tested: " + qaReport.getQaTesterSummaries().stream()
                    .mapToInt(qa -> qa.getTestedTickets().size()).sum(),
                "Average Pass Rate: " + calculateAveragePassRate(qaReport) + "%"
            };
            
            drawCompactSummaryBox(contentStream, rightColumnX, contentY - 60, columnWidth, 60, qaSummary);
            
            // Compact QA testers table - aligned with team performance table
            drawCompactQaTestersTable(contentStream, qaReport.getQaTesterSummaries(), rightColumnX, contentY - 80);
        }
        
        contentStream.close();
    }
    
    /**
     * Draw compact summary box for combined page layout
     */
    private void drawCompactSummaryBox(PDPageContentStream contentStream, float x, float y, float width, float height, String[] content) throws IOException {
        // Draw background box
        contentStream.setNonStrokingColor(LIGHT_TEAL);
        contentStream.addRect(x, y, width, height);
        contentStream.fill();
        
        // Draw border
        contentStream.setStrokingColor(ACCENT_COLOR);
        contentStream.setLineWidth(1.0f);
        contentStream.addRect(x, y, width, height);
        contentStream.stroke();
        
        // Draw content
        float contentY = y + height - 15;
        float contentLineHeight = 12;
        
        for (String line : content) {
            if (contentY < y + 5) break; // Stop if running out of space
            
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
            contentStream.setNonStrokingColor(TEXT_COLOR);
            contentStream.newLineAtOffset(x + 10, contentY);
            showTextSafely(contentStream, line != null ? line : "");
            contentStream.endText();
            contentY -= contentLineHeight;
        }
    }
    
    /**
     * Draw compact team performance table
     */
    private void drawCompactTeamPerformanceTable(PDPageContentStream contentStream, List<TeamReport> teams, float x, float y) throws IOException {
        float[] columnWidths = {120, 50, 40, 40}; // Team, Tasks, Score, Devs
        String[] headers = {"Team", "Tasks", "Score", "Devs"};
        
        // Draw table header
        drawTableRow(contentStream, x, y, columnWidths, headers, true);
        y -= 20;
        
        // Draw team rows
        for (TeamReport team : teams) {
            double score = calculateTeamProductivityScore(team);
            String[] rowData = {
                truncateTextToWidth(team.getTeamName(), 110, SMALL_FONT_SIZE),
                String.valueOf(team.getTeamMetrics().getTotalJiraTasks()),
                String.format("%.1f", score),
                String.valueOf(team.getDeveloperSummaries().size())
            };
            drawTableRow(contentStream, x, y, columnWidths, rowData, false);
            y -= 20;
        }
    }
    
    /**
     * Draw compact QA testers table
     */
    private void drawCompactQaTestersTable(PDPageContentStream contentStream, List<QaTestingReport.QaTesterSummary> qaTesters, float x, float y) throws IOException {
        float[] columnWidths = {120, 60, 70}; // QA Tester, Tickets, Pass Rate
        String[] headers = {"QA Tester", "Tickets", "Pass Rate"};
        
        // Draw table header
        drawTableRow(contentStream, x, y, columnWidths, headers, true);
        y -= 20;
        
        // Draw QA tester rows (limit to top 5 to fit on page)
        int maxRows = Math.min(5, qaTesters.size());
        for (int i = 0; i < maxRows; i++) {
            QaTestingReport.QaTesterSummary qaTester = qaTesters.get(i);
            String[] rowData = {
                truncateTextToWidth(qaTester.getTesterName(), 110, SMALL_FONT_SIZE),
                String.valueOf(qaTester.getTestedTickets().size()),
                calculateQaTesterPassRate(qaTester) + "%"
            };
            drawTableRow(contentStream, x, y, columnWidths, rowData, false);
            y -= 20;
        }
        
        // Show "and X more..." if there are more QA testers
        if (qaTesters.size() > maxRows) {
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
            contentStream.setNonStrokingColor(Color.GRAY);
            contentStream.newLineAtOffset(x, y - 5);
            showTextSafely(contentStream, "... and " + (qaTesters.size() - maxRows) + " more QA testers");
            contentStream.endText();
        }
    }
    
    /**
     * Calculate average pass rate for QA report
     */
    private String calculateAveragePassRate(QaTestingReport qaReport) {
        if (qaReport == null || qaReport.getQaTesterSummaries().isEmpty()) {
            return "0.0";
        }
        
        double totalPassRate = qaReport.getQaTesterSummaries().stream()
            .mapToDouble(qa -> {
                long totalTickets = qa.getTestedTickets().size();
                if (totalTickets == 0) return 0.0;
                
                long passedTickets = qa.getTestedTickets().stream()
                    .filter(ticket -> "Passed".equalsIgnoreCase(ticket.getTestStatus()))
                    .count();
                
                return (double) passedTickets / totalTickets * 100.0;
            })
            .average()
            .orElse(0.0);
            
        return String.format("%.1f", totalPassRate);
    }
    
    /**
     * Calculate team productivity score
     */
    private double calculateTeamProductivityScore(TeamReport team) {
        int totalTasks = team.getTeamMetrics().getTotalJiraTasks();
        int totalCommits = team.getTeamMetrics().getTotalCommits();
        int totalPRs = team.getTeamMetrics().getTotalPullRequests();
        int teamSize = team.getDeveloperSummaries().size();
        
        if (teamSize == 0) return 0.0;
        
        // Simple productivity score: (tasks + commits/10 + PRs*2) / team_size
        double score = (totalTasks + (totalCommits / 10.0) + (totalPRs * 2.0)) / teamSize;
        return Math.round(score * 10.0) / 10.0; // Round to 1 decimal place
    }
    
    /**
     * Calculate QA tester pass rate
     */
    private String calculateQaTesterPassRate(QaTestingReport.QaTesterSummary qaTester) {
        long totalTickets = qaTester.getTestedTickets().size();
        if (totalTickets == 0) {
            return "0.0";
        }
        
        long passedTickets = qaTester.getTestedTickets().stream()
            .filter(ticket -> "Passed".equalsIgnoreCase(ticket.getTestStatus()))
            .count();
        
        double passRate = (double) passedTickets / totalTickets * 100.0;
        return String.format("%.1f", passRate);
    }

    /**
     * Create team performance comparison page with charts and insights
     */
    private void createTeamPerformanceComparisonPage(PDDocument document, List<TeamReport> teamReports) throws IOException {
        // Filter out teams with 0 tasks for cleaner visualization
        List<TeamReport> activeTeams = teamReports.stream()
            .filter(team -> team.getTeamMetrics().getTotalJiraTasks() > 0)
            .collect(Collectors.toList());
        
        if (activeTeams.isEmpty()) {
            return; // Skip if no active teams
        }
        
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        
        try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
            float yPosition = page.getMediaBox().getHeight() - MARGIN - 30;
            
            // Page title
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Team Performance Comparison & Insights");
            contentStream.endText();
            
            yPosition -= 50;
            
            // Performance insights summary
            String[] insights = generatePerformanceInsights(activeTeams);
            float insightsHeight = 25 + (insights.length * 14) + 15;
            drawSummaryBox(contentStream, MARGIN, yPosition - insightsHeight, 500, insightsHeight,
                          "Key Performance Insights", insights);
            
            yPosition -= (insightsHeight + 40);
            
            // Team productivity comparison chart (text-based visualization)
            drawTeamProductivityChart(contentStream, activeTeams, MARGIN, yPosition);
            
            yPosition -= 200; // Space for chart
            
            // Top performers section
            drawTopPerformersSection(contentStream, activeTeams, MARGIN, yPosition);
        }
    }

    /**
     * Create QA testing report page
     */
    private void createQaTestingReportPage(PDDocument document, QaTestingReport qaReport) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        
        try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
            float yPosition = page.getMediaBox().getHeight() - MARGIN - 30;
            
            // Page title
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("QA Testing Report");
            contentStream.endText();
            
            yPosition -= 40;
            
            // QA summary statistics
            int totalQaTesters = qaReport.getQaTesterSummaries().size();
            int totalTestedTickets = qaReport.getQaTesterSummaries().stream()
                .mapToInt(qa -> qa.getTestedTickets().size()).sum();
            // Calculate test pass rate from QA metrics
            QaTestingReport.QaTestingMetrics qaMetrics = qaReport.getQaTestingMetrics();
            double avgTestPassRate = qaMetrics.testPassRate;
            int totalBugsFound = qaReport.getQaTesterSummaries().stream()
                .mapToInt(qa -> qa.getCriticalBugsFound()).sum();
            
            String[] qaSummaryContent = {
                "QA Testers: " + totalQaTesters,
                "Total Tested Tickets: " + totalTestedTickets,
                "Average Test Pass Rate: " + String.format("%.1f%%", avgTestPassRate),
                "Total Bugs Found: " + totalBugsFound
            };
            
            float qaSummaryHeight = 25 + (qaSummaryContent.length * 14) + 15;
            drawSummaryBox(contentStream, MARGIN, yPosition - qaSummaryHeight, 500, qaSummaryHeight,
                          "QA Testing Summary", qaSummaryContent);
            
            yPosition -= (qaSummaryHeight + 30);
            
            // QA testers performance table
            drawQaTestersTable(contentStream, qaReport.getQaTesterSummaries(), MARGIN, yPosition);
        }
    }

    /**
     * Create overall summary page
     */
    private void createOverallSummaryPage(PDDocument document, List<TeamReport> teamReports, LocalDate startDate, LocalDate endDate) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        
        try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
            float yPosition = page.getMediaBox().getHeight() - MARGIN - 30;
            
            // Page title
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Team Performance Overview");
            contentStream.endText();
            
            yPosition -= 40;
            
            // Team performance table
            drawTeamPerformanceTable(contentStream, teamReports, MARGIN, yPosition);
        }
    }
    
    /**
     * Create individual team report page with detailed developer work
     */
    private void createTeamReportPage(PDDocument document, TeamReport teamReport) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        
        PDPageContentStream contentStream = new PDPageContentStream(document, page);
        float yPosition = page.getMediaBox().getHeight() - MARGIN - 30;
        
        // Team name
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.newLineAtOffset(MARGIN, yPosition);
        showTextSafely(contentStream, "Team: " + teamReport.getTeamName());
        contentStream.endText();
        
        yPosition -= 60; // Increased spacing after main team title
        
        // Team metrics with dynamic height calculation
        String[] teamMetricsContent = {
            "Developers: " + teamReport.getDeveloperSummaries().size(),
            "Total Tasks: " + teamReport.getTeamMetrics().getTotalJiraTasks(),
            "Commits: " + teamReport.getTeamMetrics().getTotalCommits(),
            "Pull Requests: " + teamReport.getTeamMetrics().getTotalPullRequests(),
            "Research Tasks: " + teamReport.getTeamMetrics().getTotalResearchTasks(),
            "Productivity Score: " + String.format("%.1f", teamReport.getTeamMetrics().getTeamProductivityScore())
        };
        float teamMetricsHeight = 25 + (teamMetricsContent.length * 14) + 15;
        drawSummaryBox(contentStream, MARGIN, yPosition - teamMetricsHeight, 500, teamMetricsHeight,
                      "Team Metrics", teamMetricsContent);
        
        yPosition -= (teamMetricsHeight + 40); // Increased spacing before Developer Performance section
        
        // Developer Performance section
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.newLineAtOffset(MARGIN, yPosition);
        contentStream.showText("Developer Performance");
        contentStream.endText();
        
        yPosition -= 40; // Increased spacing after section title
        
        // Draw detailed developer work with task lists (filter out developers with 0 tasks)
        List<DeveloperWorkSummary> activeDevelopers = teamReport.getDeveloperSummaries().stream()
            .filter(dev -> dev.getJiraTasks().size() > 0)
            .collect(Collectors.toList());
        yPosition = drawDetailedDeveloperWork(contentStream, document, page, activeDevelopers, MARGIN, yPosition);
        
        contentStream.close();
    }
    
    
    /**
     * Draw summary box with title and content
     */
    private void drawSummaryBox(PDPageContentStream contentStream, float x, float y, float width, float height, 
                               String title, String[] content) throws IOException {
        // Draw box background
        contentStream.setNonStrokingColor(LIGHT_TEAL);
        contentStream.addRect(x, y, width, height);
        contentStream.fill();
        
        // Draw box border
        contentStream.setStrokingColor(ACCENT_COLOR);
        contentStream.setLineWidth(1);
        contentStream.addRect(x, y, width, height);
        contentStream.stroke();
        
        // Draw title
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.newLineAtOffset(x + 10, y + height - 20);
        contentStream.showText(title);
        contentStream.endText();
        
        // Draw content with improved spacing
        float contentY = y + height - 38; // Start content lower to give title more space
        float contentLineHeight = 14; // Slightly larger line height for better readability
        
        for (String line : content) {
            // Ensure we don't draw outside the box
            if (contentY < y + 5) {
                break; // Stop if we're running out of space
            }
            
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
            contentStream.setNonStrokingColor(TEXT_COLOR);
            contentStream.newLineAtOffset(x + 15, contentY);
            showTextSafely(contentStream, line != null ? line : "");
            contentStream.endText();
            contentY -= contentLineHeight;
        }
    }
    
    /**
     * Draw QA testers performance table
     */
    private void drawQaTestersTable(PDPageContentStream contentStream, List<QaTestingReport.QaTesterSummary> qaTesters, 
                                   float x, float y) throws IOException {
        float tableWidth = 500;
        float rowHeight = 20;
        // Column widths for QA table
        float[] columnWidths = {150, 80, 80, 80, 110};
        String[] headers = {"QA Tester", "Tickets Tested", "Pass Rate", "Bugs Found", "Test Cases"};
        
        // Draw table header
        drawTableRow(contentStream, x, y, columnWidths, headers, true);
        y -= rowHeight;
        
        // Draw QA tester rows
        for (QaTestingReport.QaTesterSummary qaTester : qaTesters) {
            String[] rowData = {
                qaTester.getTesterName(),
                String.valueOf(qaTester.getTestedTickets().size()),
                calculateTesterPassRate(qaTester) + "%",
                String.valueOf(qaTester.getCriticalBugsFound()),
                String.valueOf(qaTester.getTestCasesExecuted())
            };
            drawTableRow(contentStream, x, y, columnWidths, rowData, false);
            y -= rowHeight;
        }
    }

    /**
     * Draw team performance table
     */
    private void drawTeamPerformanceTable(PDPageContentStream contentStream, List<TeamReport> teamReports, 
                                         float x, float y) throws IOException {
        float tableWidth = 500;
        float rowHeight = 20;
        // Optimized column widths to fit within page width (495px available)
        float[] columnWidths = {140, 70, 70, 70, 70, 75};
        String[] headers = {"Team", "Developers", "Tasks", "Commits", "PRs", "Score"};
        
        // Draw table header
        drawTableRow(contentStream, x, y, columnWidths, headers, true);
        y -= rowHeight;
        
        // Draw team rows
        for (TeamReport teamReport : teamReports) {
            String[] rowData = {
                teamReport.getTeamName(),
                String.valueOf(teamReport.getDeveloperSummaries().size()),
                String.valueOf(teamReport.getTeamMetrics().getTotalJiraTasks()),
                String.valueOf(teamReport.getTeamMetrics().getTotalCommits()),
                String.valueOf(teamReport.getTeamMetrics().getTotalPullRequests()),
                String.format("%.1f", teamReport.getTeamMetrics().getTeamProductivityScore())
            };
            drawTableRow(contentStream, x, y, columnWidths, rowData, false);
            y -= rowHeight;
        }
    }
    
    /**
     * Draw developer summary table
     */
    private float drawDeveloperSummaryTable(PDPageContentStream contentStream, List<DeveloperWorkSummary> developers, 
                                           float x, float y) throws IOException {
        // Optimized column widths to fit within page width (495px available)
        float[] columnWidths = {180, 80, 80, 80, 75};
        String[] headers = {"Developer", "Tasks", "Commits", "PRs", "Research"};
        
        // Draw table header
        drawTableRow(contentStream, x, y, columnWidths, headers, true);
        y -= 20;
        
        // Draw developer rows
        for (DeveloperWorkSummary dev : developers) {
            String[] rowData = {
                truncateTextToWidth(dev.getDeveloperName(), 170, SMALL_FONT_SIZE), // Developer name (180px - 10px padding)
                String.valueOf(dev.getJiraTasks().size()),
                String.valueOf(dev.getTotalCommits()),
                String.valueOf(dev.getTotalPullRequests()),
                String.valueOf(dev.getResearchTasks())
            };
            drawTableRow(contentStream, x, y, columnWidths, rowData, false);
            y -= 20;
        }
        
        return y;
    }
    
    /**
     * Draw detailed developer work in a compact format on the same page
     */
    private float drawDetailedDeveloperWork(PDPageContentStream contentStream, PDDocument document, PDPage currentPage, 
                                          List<DeveloperWorkSummary> developers, float x, float y) throws IOException {
        
        // Check if we have space for at least one developer summary
        if (y < 200) {
            // Not enough space, create a new page
            contentStream.close();
            PDPage newPage = new PDPage(PDRectangle.A4);
            document.addPage(newPage);
            contentStream = new PDPageContentStream(document, newPage);
            y = newPage.getMediaBox().getHeight() - MARGIN - 30;
            
            // Re-add the "Developer Performance" header on the new page
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.newLineAtOffset(MARGIN, y);
            contentStream.showText("Developer Performance");
            contentStream.endText();
            y -= 30;
        }
        
        // Draw developer summary table first
        y = drawDeveloperSummaryTable(contentStream, developers, x, y);
        y -= 30;
        
        // Then create individual developer detail pages
        contentStream.close();
        
        for (DeveloperWorkSummary developer : developers) {
            // Create a new page for each developer's detailed tasks
            PDPage developerPage = new PDPage(PDRectangle.A4);
            document.addPage(developerPage);
            
            try (PDPageContentStream devContentStream = new PDPageContentStream(document, developerPage)) {
                float devY = developerPage.getMediaBox().getHeight() - MARGIN - 30;
                
                // Developer name header
                devContentStream.beginText();
                devContentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
                devContentStream.setNonStrokingColor(HEADER_COLOR);
                devContentStream.newLineAtOffset(MARGIN, devY);
                devContentStream.showText(developer.getDeveloperName());
                devContentStream.endText();
                devY -= 25;
                
                // Developer email
                devContentStream.beginText();
                devContentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), HEADER_FONT_SIZE);
                devContentStream.setNonStrokingColor(TEXT_COLOR);
                devContentStream.newLineAtOffset(MARGIN, devY);
                devContentStream.showText(developer.getDeveloperEmail());
                devContentStream.endText();
                devY -= 35;
                
                // Developer summary box
                String[] summaryContent = {
                    "Total Tasks: " + developer.getJiraTasks().size(),
                    "Commits: " + developer.getTotalCommits(),
                    "Pull Requests: " + developer.getTotalPullRequests(),
                    "Research Tasks: " + developer.getResearchTasks()
                };
                
                // Calculate proper height: title (25) + content lines (4 * 14) + padding (15) = 96
                float summaryBoxHeight = 25 + (summaryContent.length * 14) + 15;
                drawSummaryBox(devContentStream, MARGIN, devY - summaryBoxHeight, 500, summaryBoxHeight,
                              "Performance Summary", summaryContent);
                devY -= (summaryBoxHeight + 20);
                
                // Tasks section header
                devContentStream.beginText();
                devContentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
                devContentStream.setNonStrokingColor(HEADER_COLOR);
                devContentStream.newLineAtOffset(MARGIN, devY);
                devContentStream.showText("Task Details");
                devContentStream.endText();
                devY -= 30;
                
                // Draw tasks in table format grouped by epic
                devY = drawDeveloperTasksTable(devContentStream, developerPage, developer.getJiraTasks(), MARGIN, devY);
            }
        }
        
        return y; // Return original y
    }
    
    /**
     * Draw developer tasks in table format grouped by epic
     */
    private float drawDeveloperTasksTable(PDPageContentStream contentStream, PDPage page, 
                                        List<JiraTaskSummary> tasks, float x, float y) throws IOException {
        
        // Group tasks by epic
        Map<String, List<JiraTaskSummary>> tasksByEpic = new LinkedHashMap<>();
        
        for (JiraTaskSummary task : tasks) {
            String epicKey = task.getEpicKey();
            String epicName = task.getEpicName();
            String epicLabel;
            
            if (epicKey != null && !epicKey.trim().isEmpty()) {
                epicLabel = epicName != null ? epicKey + " - " + epicName : epicKey;
            } else {
                epicLabel = "No Epic";
            }
            
            tasksByEpic.computeIfAbsent(epicLabel, k -> new ArrayList<>()).add(task);
        }
        
        // Table column definitions - optimized to fit within page width (495px available)
        // Increased Description and Status columns, reduced others to fit better
        float[] columnWidths = {65, 180, 85, 45, 60, 60}; // Task Key, Description, Status, Type, Epic, Activity
        String[] headers = {"Task Key", "Description", "Status", "Type", "Epic", "Activity"};
        
        // Draw tasks grouped by epic in table format
        for (Map.Entry<String, List<JiraTaskSummary>> entry : tasksByEpic.entrySet()) {
            String epicLabel = entry.getKey();
            List<JiraTaskSummary> epicTasks = entry.getValue();
            
            // Epic section header
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
            contentStream.setNonStrokingColor(ACCENT_COLOR);
            contentStream.newLineAtOffset(x, y);
            contentStream.showText("Epic: " + epicLabel);
            contentStream.endText();
            y -= 25;
            
            // Draw table header
            y = drawTableRowWithLinkMultiLine(contentStream, page, x, y, columnWidths, headers, true, null);
            y -= 5; // Small additional spacing after header
            
            // Draw task rows
            for (JiraTaskSummary task : epicTasks) {
                String activity = task.isResearchWork() ? 
                    "Research (" + task.getCommentCount() + " comments)" :
                    task.getCommitCount() + " commits, " + task.getPullRequestCount() + " PRs";
                
                // Get description - fallback to briefDescription if firstSentenceDescription is empty
                String description = task.getFirstSentenceDescription();
                if (description == null || description.trim().isEmpty()) {
                    description = task.getBriefDescription();
                }
                if (description == null) {
                    description = "No description available";
                }
                
                String[] rowData = {
                    task.getKey(), // Task Key column (65px)
                    description, // Full description - will be wrapped in the new method
                    truncateTextToWidth(task.getStatus() != null ? task.getStatus() : "Unknown", 75, SMALL_FONT_SIZE), // Status column (85px - 10px padding)
                    truncateTextToWidth(task.getTaskType() != null ? task.getTaskType() : "Task", 35, SMALL_FONT_SIZE), // Type column (45px - 10px padding)
                    epicLabel.equals("No Epic") ? "-" : truncateTextToWidth(epicLabel, 50, SMALL_FONT_SIZE), // Epic column (60px - 10px padding)
                    truncateTextToWidth(activity, 50, SMALL_FONT_SIZE) // Activity column (60px - 10px padding)
                };
                
                y = drawTableRowWithLinkMultiLine(contentStream, page, x, y, columnWidths, rowData, false, task.getLink());
            }
            
            y -= 25; // Increased space between epic sections
        }
        
        return y;
    }
    
    /**
     * Draw tasks grouped by epic with hyperlinks and descriptions (simplified version)
     */
    private float drawTasksByEpicSimple(PDPageContentStream contentStream, PDPage currentPage,
                                      List<JiraTaskSummary> tasks, float x, float y) throws IOException {
        
        // Group tasks by epic
        Map<String, List<JiraTaskSummary>> tasksByEpic = new LinkedHashMap<>();
        
        for (JiraTaskSummary task : tasks) {
            String epicKey = task.getEpicKey();
            String epicName = task.getEpicName();
            String epicLabel;
            
            if (epicKey != null && !epicKey.trim().isEmpty()) {
                epicLabel = epicName != null ? epicKey + " - " + epicName : epicKey;
            } else {
                epicLabel = "No Epic";
            }
            
            tasksByEpic.computeIfAbsent(epicLabel, k -> new ArrayList<>()).add(task);
        }
        
        // Draw tasks grouped by epic (no page breaks to avoid stream issues)
        for (Map.Entry<String, List<JiraTaskSummary>> entry : tasksByEpic.entrySet()) {
            String epicLabel = entry.getKey();
            List<JiraTaskSummary> epicTasks = entry.getValue();
            
            // Epic header
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), BODY_FONT_SIZE);
            contentStream.setNonStrokingColor(ACCENT_COLOR);
            contentStream.newLineAtOffset(x, y);
            contentStream.showText("Epic: " + epicLabel);
            contentStream.endText();
            y -= 18;
            
            // Draw tasks in this epic
            for (JiraTaskSummary task : epicTasks) {
                y = drawTaskDetailSimple(contentStream, currentPage, task, x + 15, y);
            }
            
            y -= 10; // Space between epics
        }
        
        return y;
    }
    
    /**
     * Draw individual task detail with hyperlink and description (simplified version)
     */
    private float drawTaskDetailSimple(PDPageContentStream contentStream, PDPage page, JiraTaskSummary task, float x, float y) throws IOException {
        // Task key as hyperlink (blue color)
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), BODY_FONT_SIZE);
        contentStream.setNonStrokingColor(Color.BLUE);
        contentStream.newLineAtOffset(x, y);
        showTextSafely(contentStream, task.getKey());
        contentStream.endText();
        
        // Add hyperlink annotation for task key
        float taskKeyWidth = 80; // Approximate width for task key
        addHyperlink(page, x, y - 12, taskKeyWidth, 12, task.getLink());
        
        // Task status and type
        String statusInfo = String.format("[%s] %s", 
            task.getStatus() != null ? task.getStatus() : "Unknown",
            task.getTaskType() != null ? task.getTaskType() : "Task");
        
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
        contentStream.setNonStrokingColor(Color.GRAY);
        contentStream.newLineAtOffset(x + taskKeyWidth + 10, y);
        showTextSafely(contentStream, statusInfo);
        contentStream.endText();
        y -= 15;
        
        // Task description (first sentence with fallback to brief description)
        String description = task.getFirstSentenceDescription();
        if (description == null || description.trim().isEmpty()) {
            description = task.getBriefDescription();
        }
        if (description != null && !description.trim().isEmpty()) {
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
            contentStream.setNonStrokingColor(TEXT_COLOR);
            contentStream.newLineAtOffset(x + 5, y);
            showTextSafely(contentStream, description);
            contentStream.endText();
            y -= 12;
        }
        
        // Activity summary
        String activity = task.isResearchWork() ? 
            "Research (" + task.getCommentCount() + " comments)" :
            task.getCommitCount() + " commits, " + task.getPullRequestCount() + " PRs";
        
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
        contentStream.setNonStrokingColor(Color.DARK_GRAY);
        contentStream.newLineAtOffset(x + 5, y);
        showTextSafely(contentStream, activity);
        contentStream.endText();
        y -= 15;
        
        return y;
    }
    
    
    /**
     * Draw a table row
     */
    private void drawTableRow(PDPageContentStream contentStream, float x, float y, float[] columnWidths, 
                             String[] data, boolean isHeader) throws IOException {
        float currentX = x;
        
        for (int i = 0; i < data.length && i < columnWidths.length; i++) {
            // Draw cell background for header
            if (isHeader) {
                contentStream.setNonStrokingColor(ACCENT_COLOR);
                contentStream.addRect(currentX, y - 15, columnWidths[i], 20);
                contentStream.fill();
            }
            
            // Draw cell border
            contentStream.setStrokingColor(Color.GRAY);
            contentStream.setLineWidth(0.5f);
            contentStream.addRect(currentX, y - 15, columnWidths[i], 20);
            contentStream.stroke();
            
            // Draw text
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(isHeader ? Standard14Fonts.FontName.HELVETICA_BOLD : Standard14Fonts.FontName.HELVETICA), 
                                 isHeader ? BODY_FONT_SIZE : SMALL_FONT_SIZE);
            contentStream.setNonStrokingColor(isHeader ? Color.WHITE : TEXT_COLOR);
            contentStream.newLineAtOffset(currentX + 5, y - 10);
            showTextSafely(contentStream, data[i] != null ? data[i] : "");
            contentStream.endText();
            
            currentX += columnWidths[i];
        }
    }
    
    /**
     * Draw a table row with multi-line text support and hyperlink in the first column (Jira Key)
     */
    private float drawTableRowWithLinkMultiLine(PDPageContentStream contentStream, PDPage page, float x, float y, 
                                              float[] columnWidths, String[] data, boolean isHeader, String linkUrl) throws IOException {
        // Calculate row height based on wrapped text in description column (index 1)
        float baseRowHeight = 20;
        float lineHeight = 12;
        int maxLines = 1;
        
        if (!isHeader && data.length > 1 && data[1] != null) {
            // Wrap the description text (column index 1)
            List<String> wrappedLines = wrapTextToWidth(data[1], columnWidths[1] - 10, SMALL_FONT_SIZE);
            maxLines = Math.max(1, wrappedLines.size());
        }
        
        float rowHeight = Math.max(baseRowHeight, maxLines * lineHeight + 8); // 8px padding
        float currentX = x;
        
        for (int i = 0; i < data.length && i < columnWidths.length; i++) {
            // Draw cell background for header
            if (isHeader) {
                contentStream.setNonStrokingColor(ACCENT_COLOR);
                contentStream.addRect(currentX, y - rowHeight + 5, columnWidths[i], rowHeight);
                contentStream.fill();
            }
            
            // Draw cell border
            contentStream.setStrokingColor(Color.GRAY);
            contentStream.setLineWidth(0.5f);
            contentStream.addRect(currentX, y - rowHeight + 5, columnWidths[i], rowHeight);
            contentStream.stroke();
            
            // Draw text (with wrapping for description column)
            if (i == 1 && !isHeader && data[i] != null) {
                // Description column - use text wrapping
                List<String> wrappedLines = wrapTextToWidth(data[i], columnWidths[i] - 10, SMALL_FONT_SIZE);
                float textY = y - 8; // Start from top of cell
                
                for (String line : wrappedLines) {
                    contentStream.beginText();
                    contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
                    contentStream.setNonStrokingColor(TEXT_COLOR);
                    contentStream.newLineAtOffset(currentX + 5, textY);
                    showTextSafely(contentStream, line);
                    contentStream.endText();
                    textY -= lineHeight;
                }
            } else {
                // Other columns - single line text
                contentStream.beginText();
                contentStream.setFont(new PDType1Font(isHeader ? Standard14Fonts.FontName.HELVETICA_BOLD : Standard14Fonts.FontName.HELVETICA), 
                                     isHeader ? BODY_FONT_SIZE : SMALL_FONT_SIZE);
                
                // Make first column (Jira Key) blue and underlined if it's a link
                if (i == 0 && !isHeader && linkUrl != null) {
                    contentStream.setNonStrokingColor(Color.BLUE);
                } else {
                    contentStream.setNonStrokingColor(isHeader ? Color.WHITE : TEXT_COLOR);
                }
                
                contentStream.newLineAtOffset(currentX + 5, y - (rowHeight / 2) - 2);
                showTextSafely(contentStream, data[i] != null ? data[i] : "");
                contentStream.endText();
                
                // Add hyperlink annotation for first column (Jira Key)
                if (i == 0 && !isHeader && linkUrl != null && data[i] != null) {
                    addHyperlink(page, currentX + 5, y - rowHeight + 5, columnWidths[i] - 10, rowHeight, linkUrl);
                }
            }
            
            currentX += columnWidths[i];
        }
        
        return y - rowHeight; // Return new Y position
    }

    /**
     * Draw a table row with hyperlink in the first column (Jira Key)
     */
    private void drawTableRowWithLink(PDPageContentStream contentStream, PDPage page, float x, float y, 
                                    float[] columnWidths, String[] data, boolean isHeader, String linkUrl) throws IOException {
        float currentX = x;
        
        for (int i = 0; i < data.length && i < columnWidths.length; i++) {
            // Draw cell background for header
            if (isHeader) {
                contentStream.setNonStrokingColor(ACCENT_COLOR);
                contentStream.addRect(currentX, y - 15, columnWidths[i], 20);
                contentStream.fill();
            }
            
            // Draw cell border
            contentStream.setStrokingColor(Color.GRAY);
            contentStream.setLineWidth(0.5f);
            contentStream.addRect(currentX, y - 15, columnWidths[i], 20);
            contentStream.stroke();
            
            // Draw text
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(isHeader ? Standard14Fonts.FontName.HELVETICA_BOLD : Standard14Fonts.FontName.HELVETICA), 
                                 isHeader ? BODY_FONT_SIZE : SMALL_FONT_SIZE);
            
            // Make first column (Jira Key) blue and underlined if it's a link
            if (i == 0 && !isHeader && linkUrl != null) {
                contentStream.setNonStrokingColor(Color.BLUE);
            } else {
                contentStream.setNonStrokingColor(isHeader ? Color.WHITE : TEXT_COLOR);
            }
            
            contentStream.newLineAtOffset(currentX + 5, y - 10);
            showTextSafely(contentStream, data[i] != null ? data[i] : "");
            contentStream.endText();
            
            // Add hyperlink annotation for first column (Jira Key)
            if (i == 0 && !isHeader && linkUrl != null && data[i] != null) {
                addHyperlink(page, currentX + 5, y - 15, columnWidths[i] - 10, 20, linkUrl);
            }
            
            currentX += columnWidths[i];
        }
    }
    
    /**
     * Add hyperlink annotation to PDF page
     */
    private void addHyperlink(PDPage page, float x, float y, float width, float height, String url) throws IOException {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        
        // Create link annotation
        PDAnnotationLink link = new PDAnnotationLink();
        
        // Set the rectangle for the link
        PDRectangle rect = new PDRectangle(x, y, width, height);
        link.setRectangle(rect);
        
        // Create URI action
        PDActionURI action = new PDActionURI();
        action.setURI(url);
        link.setAction(action);
        
        // Set border style (invisible border)
        PDBorderStyleDictionary borderStyle = new PDBorderStyleDictionary();
        borderStyle.setWidth(0);
        link.setBorderStyle(borderStyle);
        
        // Add the annotation to the page
        page.getAnnotations().add(link);
    }
    
    /**
     * Generate performance insights from team data
     */
    private String[] generatePerformanceInsights(List<TeamReport> activeTeams) {
        if (activeTeams.isEmpty()) {
            return new String[]{"No active teams with tasks in this period"};
        }
        
        // Calculate key metrics
        TeamReport topTeam = activeTeams.stream()
            .max(Comparator.comparingDouble(t -> t.getTeamMetrics().getTeamProductivityScore()))
            .orElse(null);
        
        int totalTasks = activeTeams.stream().mapToInt(t -> t.getTeamMetrics().getTotalJiraTasks()).sum();
        int totalCommits = activeTeams.stream().mapToInt(t -> t.getTeamMetrics().getTotalCommits()).sum();
        int totalPRs = activeTeams.stream().mapToInt(t -> t.getTeamMetrics().getTotalPullRequests()).sum();
        
        double avgProductivity = activeTeams.stream()
            .mapToDouble(t -> t.getTeamMetrics().getTeamProductivityScore())
            .average().orElse(0.0);
        
        List<String> insights = new ArrayList<>();
        insights.add("Active Teams: " + activeTeams.size() + " teams with development activity");
        insights.add("Total Development Output: " + totalTasks + " tasks, " + totalCommits + " commits, " + totalPRs + " PRs");
        insights.add("Average Team Productivity Score: " + String.format("%.1f", avgProductivity));
        
        if (topTeam != null) {
            insights.add("Top Performing Team: " + topTeam.getTeamName() + 
                        " (Score: " + String.format("%.1f", topTeam.getTeamMetrics().getTeamProductivityScore()) + ")");
        }
        
        // Add research insights
        long researchTeams = activeTeams.stream()
            .filter(t -> t.getTeamMetrics().getTotalResearchTasks() > 0)
            .count();
        if (researchTeams > 0) {
            insights.add("Research Activity: " + researchTeams + " teams engaged in research work");
        }
        
        return insights.toArray(new String[0]);
    }

    /**
     * Draw team productivity comparison chart
     */
    private void drawTeamProductivityChart(PDPageContentStream contentStream, List<TeamReport> activeTeams, 
                                         float x, float y) throws IOException {
        // Sort teams by productivity score for better visualization
        List<TeamReport> sortedTeams = activeTeams.stream()
            .sorted((t1, t2) -> Double.compare(t2.getTeamMetrics().getTeamProductivityScore(), 
                                             t1.getTeamMetrics().getTeamProductivityScore()))
            .collect(Collectors.toList());
        
        // Chart title
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.newLineAtOffset(x, y);
        contentStream.showText("Team Productivity Comparison");
        contentStream.endText();
        
        y -= 30;
        
        // Find max score for scaling
        double maxScore = sortedTeams.stream()
            .mapToDouble(t -> t.getTeamMetrics().getTeamProductivityScore())
            .max().orElse(1.0);
        
        float chartWidth = 400;
        float barHeight = 20;
        float barSpacing = 25;
        
        for (int i = 0; i < sortedTeams.size() && i < 8; i++) { // Limit to top 8 teams
            TeamReport team = sortedTeams.get(i);
            double score = team.getTeamMetrics().getTeamProductivityScore();
            float barWidth = (float) (score / maxScore * chartWidth);
            
            // Draw bar background
            contentStream.setNonStrokingColor(LIGHT_TEAL);
            contentStream.addRect(x + 120, y - barHeight, chartWidth, barHeight);
            contentStream.fill();
            
            // Draw actual bar
            contentStream.setNonStrokingColor(ACCENT_COLOR);
            contentStream.addRect(x + 120, y - barHeight, barWidth, barHeight);
            contentStream.fill();
            
            // Team name
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
            contentStream.setNonStrokingColor(TEXT_COLOR);
            contentStream.newLineAtOffset(x, y - 12);
            contentStream.showText(truncateText(team.getTeamName(), 15));
            contentStream.endText();
            
            // Score value
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), BODY_FONT_SIZE);
            contentStream.setNonStrokingColor(HEADER_COLOR);
            contentStream.newLineAtOffset(x + 530, y - 12);
            contentStream.showText(String.format("%.1f", score));
            contentStream.endText();
            
            y -= barSpacing;
        }
    }

    /**
     * Draw top performers section
     */
    private void drawTopPerformersSection(PDPageContentStream contentStream, List<TeamReport> activeTeams, 
                                        float x, float y) throws IOException {
        // Section title
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.newLineAtOffset(x, y);
        contentStream.showText("Top Performers Summary");
        contentStream.endText();
        
        y -= 30;
        
        // Find top performers in different categories
        TeamReport mostTasks = activeTeams.stream()
            .max((t1, t2) -> Integer.compare(t1.getTeamMetrics().getTotalJiraTasks(), 
                                           t2.getTeamMetrics().getTotalJiraTasks()))
            .orElse(null);
        
        TeamReport mostCommits = activeTeams.stream()
            .max((t1, t2) -> Integer.compare(t1.getTeamMetrics().getTotalCommits(), 
                                           t2.getTeamMetrics().getTotalCommits()))
            .orElse(null);
        
        TeamReport mostPRs = activeTeams.stream()
            .max((t1, t2) -> Integer.compare(t1.getTeamMetrics().getTotalPullRequests(), 
                                           t2.getTeamMetrics().getTotalPullRequests()))
            .orElse(null);
        
        List<String> topPerformers = new ArrayList<>();
        if (mostTasks != null) {
            topPerformers.add("Most Tasks Completed: " + mostTasks.getTeamName() + 
                            " (" + mostTasks.getTeamMetrics().getTotalJiraTasks() + " tasks)");
        }
        if (mostCommits != null) {
            topPerformers.add("Most Commits: " + mostCommits.getTeamName() + 
                            " (" + mostCommits.getTeamMetrics().getTotalCommits() + " commits)");
        }
        if (mostPRs != null) {
            topPerformers.add("Most Pull Requests: " + mostPRs.getTeamName() + 
                            " (" + mostPRs.getTeamMetrics().getTotalPullRequests() + " PRs)");
        }
        
        float performersHeight = 25 + (topPerformers.size() * 14) + 15;
        drawSummaryBox(contentStream, x, y - performersHeight, 500, performersHeight,
                      "Category Leaders", topPerformers.toArray(new String[0]));
    }

    /**
     * Calculate individual tester pass rate
     */
    private String calculateTesterPassRate(QaTestingReport.QaTesterSummary qaTester) {
        int totalTickets = qaTester.getTestedTickets().size();
        if (totalTickets == 0) return "0.0";
        
        long passedTickets = qaTester.getTestedTickets().stream()
            .filter(ticket -> "Passed".equalsIgnoreCase(ticket.getTestStatus()))
            .count();
        
        double passRate = (double) passedTickets / totalTickets * 100.0;
        return String.format("%.1f", passRate);
    }

    /**
     * Create zero-ticket developers report page
     */
    private void createZeroTicketDevelopersReportPage(PDDocument document, List<TeamReport> teamReports, LocalDate startDate, LocalDate endDate) throws IOException {
        PDPage page = new PDPage();
        document.addPage(page);
        
        PDPageContentStream contentStream = new PDPageContentStream(document, page);
        float yPosition = page.getMediaBox().getHeight() - MARGIN - 30;
        
        // Page title
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.newLineAtOffset(MARGIN, yPosition);
        showTextSafely(contentStream, "Zero-Ticket Developers Report");
        contentStream.endText();
        
        yPosition -= 60; // Increased spacing after main page title
        
        // Report period
        contentStream.beginText();
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(TEXT_COLOR);
        contentStream.newLineAtOffset(MARGIN, yPosition);
        showTextSafely(contentStream, "Report Period: " + startDate.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")) + 
                     " - " + endDate.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
        contentStream.endText();
        
        yPosition -= 50; // Increased spacing after report period
        
        // Collect all developers with zero tickets
        List<ZeroTicketDeveloper> zeroTicketDevelopers = collectZeroTicketDevelopers(teamReports, startDate, endDate);
        
        if (zeroTicketDevelopers.isEmpty()) {
            // No zero-ticket developers found
            contentStream.beginText();
            contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
            contentStream.setNonStrokingColor(TEXT_COLOR);
            contentStream.newLineAtOffset(MARGIN, yPosition);
            showTextSafely(contentStream, "✓ All developers have assigned tickets during this period.");
            contentStream.endText();
        } else {
            // Summary box
            String[] summaryContent = {
                "Total Developers with Zero Tickets: " + zeroTicketDevelopers.size(),
                "On Vacation: " + zeroTicketDevelopers.stream().mapToInt(dev -> "Vacation".equals(dev.getReason()) ? 1 : 0).sum(),
                "Unknown Reason: " + zeroTicketDevelopers.stream().mapToInt(dev -> "Unknown".equals(dev.getReason()) ? 1 : 0).sum()
            };
            
            drawSummaryBox(contentStream, MARGIN, yPosition - 80, 500, 80, "Summary", summaryContent);
            yPosition -= 120;
            
            // Table with zero-ticket developers
            drawZeroTicketDevelopersTable(contentStream, zeroTicketDevelopers, MARGIN, yPosition);
        }
        
        contentStream.close();
    }
    
    /**
     * Collect developers with zero tickets and determine reasons
     */
    private List<ZeroTicketDeveloper> collectZeroTicketDevelopers(List<TeamReport> teamReports, LocalDate startDate, LocalDate endDate) {
        List<ZeroTicketDeveloper> zeroTicketDevelopers = new ArrayList<>();
        
        for (TeamReport teamReport : teamReports) {
            for (DeveloperWorkSummary developer : teamReport.getDeveloperSummaries()) {
                if (developer.getJiraTasks().isEmpty()) {
                    String reason = determineZeroTicketReason(developer, startDate, endDate);
                    zeroTicketDevelopers.add(new ZeroTicketDeveloper(
                        developer.getDeveloperName(),
                        teamReport.getTeamName(),
                        reason,
                        developer.getTotalCommits(),
                        developer.getTotalPullRequests()
                    ));
                }
            }
        }
        
        return zeroTicketDevelopers;
    }
    
    /**
     * Determine reason for zero tickets using real BambooHR vacation data (Vacation or Unknown)
     */
    private String determineZeroTicketReason(DeveloperWorkSummary developer, LocalDate startDate, LocalDate endDate) {
        // First, check if the developer was actually on vacation using BambooHR data
        String developerEmail = developer.getDeveloperEmail();
        if (developerEmail != null && wasOnVacationDuringPeriod(developerEmail, startDate, endDate)) {
            return "Vacation"; // Developer was actually on vacation for 60%+ of the period
        }
        
        // If not on vacation but has no tickets, the reason is unknown
        // This could be due to:
        // - Working on non-Jira tasks
        // - Research work not tracked in Jira
        // - Administrative work
        // - Training or onboarding
        // - Technical debt or maintenance work
        return "Unknown"; // Developer was not on vacation but still has no Jira tickets
    }
    
    /**
     * Draw zero-ticket developers table
     */
    private void drawZeroTicketDevelopersTable(PDPageContentStream contentStream, List<ZeroTicketDeveloper> developers, float x, float y) throws IOException {
        float[] columnWidths = {200, 120, 80, 60, 60}; // Developer, Team, Reason, Commits, PRs
        String[] headers = {"Developer", "Team", "Reason", "Commits", "PRs"};
        
        // Draw table header
        drawTableRow(contentStream, x, y, columnWidths, headers, true);
        y -= 20;
        
        // Draw developer rows
        for (ZeroTicketDeveloper dev : developers) {
            String[] rowData = {
                truncateTextToWidth(dev.getDeveloperName(), 190, SMALL_FONT_SIZE),
                truncateTextToWidth(dev.getTeamName(), 110, SMALL_FONT_SIZE),
                dev.getReason(),
                String.valueOf(dev.getCommits()),
                String.valueOf(dev.getPullRequests())
            };
            drawTableRow(contentStream, x, y, columnWidths, rowData, false);
            y -= 20;
        }
    }
    
    /**
     * Helper class for zero-ticket developer data
     */
    private static class ZeroTicketDeveloper {
        private final String developerName;
        private final String teamName;
        private final String reason;
        private final int commits;
        private final int pullRequests;
        
        public ZeroTicketDeveloper(String developerName, String teamName, String reason, int commits, int pullRequests) {
            this.developerName = developerName;
            this.teamName = teamName;
            this.reason = reason;
            this.commits = commits;
            this.pullRequests = pullRequests;
        }
        
        public String getDeveloperName() { return developerName; }
        public String getTeamName() { return teamName; }
        public String getReason() { return reason; }
        public int getCommits() { return commits; }
        public int getPullRequests() { return pullRequests; }
    }

    /**
     * Clean text for PDF export by removing unsupported Unicode characters
     */
    private String cleanTextForPdf(String text) {
        if (text == null) return "";
        
        // Replace common problematic Unicode characters
        return text
            .replace('\u3000', ' ')  // Ideographic space -> regular space
            .replace('\u00A0', ' ')  // Non-breaking space -> regular space
            .replace('\u2013', '-')  // En dash -> hyphen
            .replace('\u2014', '-')  // Em dash -> hyphen
            .replace('\u2018', '\'') // Left single quotation mark
            .replace('\u2019', '\'') // Right single quotation mark
            .replace('\u201C', '"')  // Left double quotation mark
            .replace('\u201D', '"')  // Right double quotation mark
            .replace("\u2026", "...") // Horizontal ellipsis
            // Remove any remaining characters outside basic Latin range
            .replaceAll("[^\\x00-\\x7F]", "");
    }

    /**
     * Safely display text in PDF, cleaning Unicode characters first
     */
    private void showTextSafely(PDPageContentStream contentStream, String text) throws IOException {
        contentStream.showText(cleanTextForPdf(text));
    }

    /**
     * Truncate text to fit in cell based on character count
     */
    private String truncateText(String text, int maxLength) {
        if (text == null) return "";
        // Clean text first to avoid encoding issues
        text = cleanTextForPdf(text);
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }

    /**
     * Truncate text to fit within a specific pixel width
     */
    private String truncateTextToWidth(String text, float maxWidth, float fontSize) {
        if (text == null) return "";
        text = cleanTextForPdf(text);
        
        // Approximate character width for Helvetica font (varies by character, this is average)
        float avgCharWidth = fontSize * 0.5f; // Rough estimate for Helvetica
        int maxChars = (int) (maxWidth / avgCharWidth);
        
        if (text.length() <= maxChars) return text;
        
        // Leave space for ellipsis
        int truncateAt = Math.max(1, maxChars - 3);
        return text.substring(0, truncateAt) + "...";
    }

    /**
     * Wrap text to fit within a specific pixel width, returning multiple lines
     */
    private List<String> wrapTextToWidth(String text, float maxWidth, float fontSize) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            lines.add("");
            return lines;
        }
        
        text = cleanTextForPdf(text);
        
        // Approximate character width for Helvetica font
        float avgCharWidth = fontSize * 0.5f;
        int maxCharsPerLine = (int) (maxWidth / avgCharWidth);
        
        if (maxCharsPerLine <= 0) {
            lines.add(text);
            return lines;
        }
        
        // Split text into words
        String[] words = text.split("\\s+");
        StringBuilder currentLine = new StringBuilder();
        
        for (String word : words) {
            // Check if adding this word would exceed the line length
            String testLine = currentLine.length() == 0 ? word : currentLine + " " + word;
            
            if (testLine.length() <= maxCharsPerLine) {
                if (currentLine.length() > 0) {
                    currentLine.append(" ");
                }
                currentLine.append(word);
            } else {
                // Current line is full, start a new line
                if (currentLine.length() > 0) {
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder(word);
                } else {
                    // Single word is too long, truncate it
                    lines.add(word.length() > maxCharsPerLine ? 
                        word.substring(0, maxCharsPerLine - 3) + "..." : word);
                }
            }
        }
        
        // Add the last line if it has content
        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }
        
        return lines;
    }

    /**
     * Check if a developer was on vacation for at least 60% of the report period using BambooHR data
     */
    private boolean wasOnVacationDuringPeriod(String developerEmail, LocalDate startDate, LocalDate endDate) {
        if (bambooHrService == null || !bambooHrService.isConfigured()) {
            logger.warn("BambooHR service not configured, cannot check vacation status for {}", developerEmail);
            return false;
        }

        try {
            // Get all BambooHR developers to find the employee ID by email
            List<Developer> allDevelopers = bambooHrService.fetchDevelopersUnderManager();
            String employeeId = null;
            
            for (Developer dev : allDevelopers) {
                if (developerEmail.equalsIgnoreCase(dev.getEmail())) {
                    employeeId = dev.getEmployeeId();
                    break;
                }
            }
            
            if (employeeId == null) {
                logger.warn("Could not find employee ID for email: {}", developerEmail);
                return false;
            }

            // Fetch time-off data from BambooHR
            Map<String, BambooHrIntegrationService.TimeOffStatus> timeOffData = bambooHrService.fetchTimeOffData();
            
            // Calculate vacation days during the report period
            long totalDaysInPeriod = ChronoUnit.DAYS.between(startDate, endDate) + 1;
            long vacationDaysInPeriod = 0;
            
            // Check if there's any time-off data for this employee
            BambooHrIntegrationService.TimeOffStatus timeOffStatus = timeOffData.get(employeeId);
            if (timeOffStatus != null && timeOffStatus.status == Developer.EmployeeStatus.VACATION) {
                // For simplicity, we'll check if the vacation period overlaps with our report period
                // In a more sophisticated implementation, we'd fetch all vacation periods within the date range
                LocalDate vacationEnd = timeOffStatus.endDate;
                
                // Estimate vacation start (this is a simplified approach)
                // In reality, we'd need to fetch detailed vacation history from BambooHR API
                LocalDate vacationStart = vacationEnd.minusDays(14); // Assume 2-week vacation
                
                // Calculate overlap between vacation period and report period
                LocalDate overlapStart = vacationStart.isBefore(startDate) ? startDate : vacationStart;
                LocalDate overlapEnd = vacationEnd.isAfter(endDate) ? endDate : vacationEnd;
                
                if (!overlapStart.isAfter(overlapEnd)) {
                    vacationDaysInPeriod = ChronoUnit.DAYS.between(overlapStart, overlapEnd) + 1;
                }
            }
            
            // Check if vacation days are at least 60% of the report period
            double vacationPercentage = (double) vacationDaysInPeriod / totalDaysInPeriod;
            boolean wasOnVacation = vacationPercentage >= 0.6;
            
            logger.info("Vacation check for {}: {} days vacation out of {} days ({}%) - {}",
                       developerEmail, vacationDaysInPeriod, totalDaysInPeriod, 
                       Math.round(vacationPercentage * 100), wasOnVacation ? "VACATION" : "NOT VACATION");
            
            return wasOnVacation;
            
        } catch (Exception e) {
            logger.error("Error checking vacation status for developer: {}", developerEmail, e);
            return false;
        }
    }
    
    /**
     * Export executive report to PDF format matching the example report structure
     */
    public void exportExecutiveReportToPdf(ExecutiveReport executiveReport, String filePath) throws IOException {
        logger.info("Exporting executive report to PDF: {}", filePath);
        
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            
            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                float yPosition = page.getMediaBox().getHeight() - MARGIN;
                
                // Title
                yPosition = addExecutiveTitle(contentStream, executiveReport, yPosition);
                yPosition -= SECTION_SPACING;
                
                // Team Overview
                if (executiveReport.getTeamOverview() != null) {
                    yPosition = addTeamOverview(contentStream, executiveReport.getTeamOverview(), yPosition);
                    yPosition -= SECTION_SPACING;
                }
                
                // Executive Summary
                if (executiveReport.getExecutiveSummary() != null) {
                    yPosition = addExecutiveSummary(contentStream, executiveReport.getExecutiveSummary(), yPosition);
                    yPosition -= SECTION_SPACING;
                }
                
                // Project Sections
                for (ProjectSection project : executiveReport.getProjectSections()) {
                    // Check if we need a new page
                    if (yPosition < 200) {
                        page = new PDPage(PDRectangle.A4);
                        document.addPage(page);
                        contentStream.close();
                        PDPageContentStream newContentStream = new PDPageContentStream(document, page);
                        yPosition = page.getMediaBox().getHeight() - MARGIN;
                        yPosition = addProjectSection(newContentStream, project, yPosition);
                        newContentStream.close();
                    } else {
                        yPosition = addProjectSection(contentStream, project, yPosition);
                    }
                    yPosition -= SECTION_SPACING;
                }
            }
            
            document.save(new File(filePath));
            logger.info("Successfully exported executive report to PDF: {}", filePath);
        }
    }
    
    private float addExecutiveTitle(PDPageContentStream contentStream, ExecutiveReport report, float yPosition) throws IOException {
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), TITLE_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        
        String title = report.getReportTitle() + " - " + 
                      report.getStartDate().format(DateTimeFormatter.ofPattern("MMM dd")) + " to " +
                      report.getEndDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy"));
        
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN, yPosition);
        contentStream.showText(title);
        contentStream.endText();
        
        return yPosition - LINE_HEIGHT * 2;
    }
    
    private float addTeamOverview(PDPageContentStream contentStream, TeamOverview teamOverview, float yPosition) throws IOException {
        // Section header
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(ACCENT_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN, yPosition);
        contentStream.showText("Team Overview");
        contentStream.endText();
        yPosition -= LINE_HEIGHT * 2;
        
        // Team members
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
        contentStream.setNonStrokingColor(TEXT_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN, yPosition);
        contentStream.showText("Team Members: " + teamOverview.getTeamMembers().size());
        contentStream.endText();
        yPosition -= LINE_HEIGHT;
        
        // Business systems
        if (teamOverview.getBusinessSystemNames() != null && !teamOverview.getBusinessSystemNames().isEmpty()) {
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText("Business Systems: " + String.join(", ", teamOverview.getBusinessSystemNames()));
            contentStream.endText();
            yPosition -= LINE_HEIGHT;
        }
        
        return yPosition;
    }
    
    private float addExecutiveSummary(PDPageContentStream contentStream, ExecutiveSummary summary, float yPosition) throws IOException {
        // Section header
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(ACCENT_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN, yPosition);
        contentStream.showText("Executive Summary");
        contentStream.endText();
        yPosition -= LINE_HEIGHT * 2;
        
        // Key metrics
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), BODY_FONT_SIZE);
        contentStream.setNonStrokingColor(TEXT_COLOR);
        
        String[] metrics = {
            "Total Projects: " + summary.getTotalProjects(),
            "Sprint Tasks: " + summary.getTotalSprintTasks(),
            "Lifecycle Updates: N/A", // No specific lifecycle updates counter in ExecutiveSummary
            "Bugs: " + summary.getTotalBugs(),
            "Technical Analyses: " + summary.getTotalTechnicalAnalyses()
        };
        
        for (String metric : metrics) {
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN, yPosition);
            contentStream.showText(metric);
            contentStream.endText();
            yPosition -= LINE_HEIGHT;
        }
        
        return yPosition;
    }
    
    private float addProjectSection(PDPageContentStream contentStream, ProjectSection project, float yPosition) throws IOException {
        // Project header
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), HEADER_FONT_SIZE);
        contentStream.setNonStrokingColor(HEADER_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN, yPosition);
        contentStream.showText(project.getProjectName());
        contentStream.endText();
        yPosition -= LINE_HEIGHT * 2;
        
        // Sprint Tasks
        if (!project.getSprintTasks().isEmpty()) {
            yPosition = addSprintTasks(contentStream, project.getSprintTasks(), yPosition);
        }
        
        // Lifecycle Updates
        if (!project.getLifecycleUpdates().isEmpty()) {
            yPosition = addLifecycleUpdates(contentStream, project.getLifecycleUpdates(), yPosition);
        }
        
        // Bugs
        if (!project.getBugs().isEmpty()) {
            yPosition = addBugs(contentStream, project.getBugs(), yPosition);
        }
        
        // Technical Analyses
        if (!project.getTechnicalAnalyses().isEmpty()) {
            yPosition = addTechnicalAnalyses(contentStream, project.getTechnicalAnalyses(), yPosition);
        }
        
        return yPosition;
    }
    
    private float addSprintTasks(PDPageContentStream contentStream, List<SprintTask> tasks, float yPosition) throws IOException {
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), BODY_FONT_SIZE);
        contentStream.setNonStrokingColor(ACCENT_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN + 20, yPosition);
        contentStream.showText("Sprint Tasks:");
        contentStream.endText();
        yPosition -= LINE_HEIGHT;
        
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
        contentStream.setNonStrokingColor(TEXT_COLOR);
        
        for (SprintTask task : tasks) {
            String taskLine = "• " + sanitizeTextForPdf(task.getJiraEpic()) + " - " + sanitizeTextForPdf(task.getFeaturesProjects()) + 
                             " (" + sanitizeTextForPdf(task.getStatus()) + ") - " + sanitizeTextForPdf(task.getResponsible());
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN + 40, yPosition);
            contentStream.showText(taskLine);
            contentStream.endText();
            yPosition -= LINE_HEIGHT;
        }
        
        return yPosition - 5;
    }
    
    private float addLifecycleUpdates(PDPageContentStream contentStream, List<LifecycleUpdate> updates, float yPosition) throws IOException {
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), BODY_FONT_SIZE);
        contentStream.setNonStrokingColor(ACCENT_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN + 20, yPosition);
        contentStream.showText("Lifecycle Updates:");
        contentStream.endText();
        yPosition -= LINE_HEIGHT;
        
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
        contentStream.setNonStrokingColor(TEXT_COLOR);
        
        for (LifecycleUpdate update : updates) {
            String updateLine = "• " + sanitizeTextForPdf(update.getJira()) + " - " + sanitizeTextForPdf(update.getFeaturesProjects()) + 
                               " (" + sanitizeTextForPdf(update.getStatus()) + ") - " + sanitizeTextForPdf(update.getResponsible());
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN + 40, yPosition);
            contentStream.showText(updateLine);
            contentStream.endText();
            yPosition -= LINE_HEIGHT;
        }
        
        return yPosition - 5;
    }
    
    private float addBugs(PDPageContentStream contentStream, List<Bug> bugs, float yPosition) throws IOException {
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), BODY_FONT_SIZE);
        contentStream.setNonStrokingColor(ACCENT_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN + 20, yPosition);
        contentStream.showText("Bugs:");
        contentStream.endText();
        yPosition -= LINE_HEIGHT;
        
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
        contentStream.setNonStrokingColor(TEXT_COLOR);
        
        for (Bug bug : bugs) {
            String bugLine = "• " + sanitizeTextForPdf(bug.getJira()) + " - " + sanitizeTextForPdf(bug.getFeaturesProjects()) + 
                            " (" + sanitizeTextForPdf(bug.getStatus()) + ") - " + sanitizeTextForPdf(bug.getResponsible());
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN + 40, yPosition);
            contentStream.showText(bugLine);
            contentStream.endText();
            yPosition -= LINE_HEIGHT;
        }
        
        return yPosition - 5;
    }
    
    private float addTechnicalAnalyses(PDPageContentStream contentStream, List<TechnicalAnalysis> analyses, float yPosition) throws IOException {
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), BODY_FONT_SIZE);
        contentStream.setNonStrokingColor(ACCENT_COLOR);
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN + 20, yPosition);
        contentStream.showText("Technical Analyses:");
        contentStream.endText();
        yPosition -= LINE_HEIGHT;
        
        contentStream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), SMALL_FONT_SIZE);
        contentStream.setNonStrokingColor(TEXT_COLOR);
        
        for (TechnicalAnalysis analysis : analyses) {
            String analysisLine = "• " + sanitizeTextForPdf(analysis.getAnalystName()) + " - " + sanitizeTextForPdf(analysis.getProjectName());
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN + 40, yPosition);
            contentStream.showText(analysisLine);
            contentStream.endText();
            yPosition -= LINE_HEIGHT;
        }
        
        return yPosition - 5;
    }
    
    /**
     * Sanitizes text for PDF export by removing or replacing Unicode characters
     * that are not supported by the default Helvetica font.
     */
    private String sanitizeTextForPdf(String text) {
        if (text == null) {
            return "";
        }
        
        return text
            // Replace ideographic space (U+3000) with regular space
            .replace('\u3000', ' ')
            // Replace other common Unicode spaces with regular space
            .replace('\u00A0', ' ') // Non-breaking space
            .replace('\u2002', ' ') // En space
            .replace('\u2003', ' ') // Em space
            .replace('\u2009', ' ') // Thin space
            // Replace Unicode quotes with ASCII quotes
            .replace('\u201C', '"') // Left double quotation mark
            .replace('\u201D', '"') // Right double quotation mark
            .replace('\u2018', '\'') // Left single quotation mark
            .replace('\u2019', '\'') // Right single quotation mark
            // Replace Unicode dashes with ASCII dashes
            .replace('\u2013', '-') // En dash
            .replace('\u2014', '-') // Em dash
            // Remove other problematic Unicode characters
            .replaceAll("[\\u0080-\\uFFFF]", "?"); // Replace any remaining non-ASCII with ?
    }
}
