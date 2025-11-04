package com.tfx.oracle.people.service;

import com.tfx.oracle.people.model.*;
import com.tfx.oracle.people.model.QaTestingReport.QaTesterSummary;
import com.tfx.oracle.people.model.QaTestingReport.TestedTicket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for generating QA testing reports
 * QA team workflow: they test developer changes rather than create tickets
 */
public class QaTestingService {
    private static final Logger logger = LoggerFactory.getLogger(QaTestingService.class);
    
    private final JiraIntegrationService jiraIntegrationService;
    private PeopleMetricsService peopleMetricsService;
    
    public QaTestingService() {
        this.jiraIntegrationService = new JiraIntegrationService();
    }
    
    /**
     * Setter for PeopleMetricsService injection
     */
    public void setPeopleMetricsService(PeopleMetricsService peopleMetricsService) {
        this.peopleMetricsService = peopleMetricsService;
        logger.debug("PeopleMetricsService injected into QaTestingService");
    }
    
    /**
     * Generate QA testing report for the specified date range
     */
    public QaTestingReport generateQaTestingReport(LocalDate startDate, LocalDate endDate) {
        if (peopleMetricsService == null) {
            logger.error("PeopleMetricsService not injected! Cannot generate QA testing report.");
            return new QaTestingReport(startDate, endDate);
        }
        
        logger.info("=== GENERATING QA TESTING REPORT ===");
        logger.info("Date Range: {} to {}", startDate, endDate);
        
        // Get QA team members
        List<Developer> qaTeamMembers = getQaTeamMembers();
        logger.info("Found {} QA team members", qaTeamMembers.size());
        
        QaTestingReport report = new QaTestingReport(startDate, endDate);
        
        for (Developer qaTester : qaTeamMembers) {
            logger.info("Processing QA tester: {} ({})", qaTester.getName(), qaTester.getEmail());
            QaTesterSummary testerSummary = generateQaTesterSummary(qaTester, startDate, endDate);
            report.addQaTesterSummary(testerSummary);
        }
        
        logger.info("=== QA TESTING REPORT COMPLETE ===");
        logger.info("Report summary: {}", report.getQaTestingMetrics().getSummaryString());
        
        return report;
    }
    
    /**
     * Get all QA team members from the system
     */
    private List<Developer> getQaTeamMembers() {
        List<Developer> allDevelopers = peopleMetricsService.getAllDevelopers();
        
        return allDevelopers.stream()
            .filter(this::isQaTeamMember)
            .collect(Collectors.toList());
    }
    
    /**
     * Check if a developer is a QA team member
     */
    private boolean isQaTeamMember(Developer developer) {
        // Check team name
        if (developer.getTeamName() != null && 
            developer.getTeamName().toLowerCase().contains("qa")) {
            return true;
        }
        
        // Check role
        if (developer.getRole() != null) {
            String roleName = developer.getRole().name().toLowerCase();
            if (roleName.contains("qa")) {
                return true;
            }
        }
        
        // Check job title
        if (developer.getJobTitle() != null && 
            developer.getJobTitle().toLowerCase().contains("qa")) {
            return true;
        }
        
        return false;
    }
    
    /**
     * Generate testing summary for a specific QA tester
     */
    private QaTesterSummary generateQaTesterSummary(Developer qaTester, LocalDate startDate, LocalDate endDate) {
        QaTesterSummary summary = new QaTesterSummary(qaTester.getName(), qaTester.getEmail());
        
        try {
            // Refresh Jira configuration
            jiraIntegrationService.refreshConfiguration();
            
            // Get tickets that were assigned to this QA tester at any point
            List<JiraTicket> testedTickets = fetchTicketsTestedByQa(qaTester, startDate, endDate);
            
            logger.info("Found {} tickets tested by {} ({})", 
                testedTickets.size(), qaTester.getName(), qaTester.getEmail());
            
            // Convert Jira tickets to tested tickets
            for (JiraTicket jiraTicket : testedTickets) {
                TestedTicket testedTicket = convertToTestedTicket(jiraTicket, qaTester);
                summary.addTestedTicket(testedTicket);
            }
            
            // Calculate QA-specific metrics
            calculateQaMetrics(summary, testedTickets);
            
            logger.info("QA Summary for {}: {} tickets tested, {} bugs found", 
                qaTester.getName(), summary.getTotalTicketsTested(), summary.getCriticalBugsFound());
            
        } catch (Exception e) {
            logger.error("Failed to generate QA testing summary for: " + qaTester.getName(), e);
            // Return empty summary on error
        }
        
        return summary;
    }
    
    /**
     * Fetch tickets that were tested by QA using status transition history
     * NEW APPROACH: Uses Jira status transition history to identify QA testers
     */
    private List<JiraTicket> fetchTicketsTestedByQa(Developer qaTester, LocalDate startDate, LocalDate endDate) {
        List<JiraTicket> allTickets = new ArrayList<>();
        
        try {
            // NEW: Use status transition history approach to find tickets tested by this QA tester
            List<JiraTicket> ticketsWithHistory = jiraIntegrationService.fetchTicketsTestedByQaTester(
                qaTester.getEmail(), startDate, endDate);
            allTickets.addAll(ticketsWithHistory);
            
            logger.info("Found {} tickets tested by QA tester {} using status transition history", 
                ticketsWithHistory.size(), qaTester.getName());
            
            // FALLBACK: If no tickets found with new approach, try old methods as backup
            if (allTickets.isEmpty()) {
                logger.warn("No tickets found with status transition history for {}, trying fallback methods", 
                    qaTester.getName());
                
                // 1. Currently assigned to QA tester
                List<JiraTicket> assignedTickets = jiraIntegrationService.fetchTicketsByEmail(
                    qaTester.getEmail(), startDate, endDate);
                allTickets.addAll(assignedTickets);
                logger.debug("Found {} tickets assigned to QA tester {}", assignedTickets.size(), qaTester.getName());
                
                // 2. Tickets reported by QA tester (QA often reports bugs they find)
                List<JiraTicket> reportedTickets = jiraIntegrationService.fetchTicketsByReporter(
                    qaTester.getEmail(), startDate, endDate);
                // Add only tickets not already in the list
                for (JiraTicket ticket : reportedTickets) {
                    if (!containsTicketKey(allTickets, ticket.getKey())) {
                        allTickets.add(ticket);
                    }
                }
                logger.debug("Found {} additional tickets reported by QA tester {}", 
                    reportedTickets.size() - assignedTickets.size(), qaTester.getName());
                
                // 3. Tickets with QA testing comments by this tester
                List<JiraTicket> commentedTickets = jiraIntegrationService.fetchTicketsWithQaComments(
                    qaTester.getEmail(), startDate, endDate);
                // Add only tickets not already in the list
                for (JiraTicket ticket : commentedTickets) {
                    if (!containsTicketKey(allTickets, ticket.getKey())) {
                        allTickets.add(ticket);
                    }
                }
                logger.debug("Found {} additional tickets with QA comments by {}", 
                    commentedTickets.size(), qaTester.getName());
            }
            
        } catch (Exception e) {
            logger.error("Error fetching tickets for QA tester {}: {}", qaTester.getName(), e.getMessage());
            // Fall back to basic assigned tickets only
            try {
                allTickets = jiraIntegrationService.fetchTicketsByEmail(qaTester.getEmail(), startDate, endDate);
            } catch (Exception fallbackError) {
                logger.error("Fallback fetch also failed for {}: {}", qaTester.getName(), fallbackError.getMessage());
                allTickets = new ArrayList<>();
            }
        }
        
        logger.info("Total tickets found for QA tester {} ({}): {}", 
            qaTester.getName(), qaTester.getEmail(), allTickets.size());
        
        return allTickets;
    }
    
    /**
     * Check if a list of tickets contains a ticket with the given key
     */
    private boolean containsTicketKey(List<JiraTicket> tickets, String key) {
        return tickets.stream().anyMatch(ticket -> ticket.getKey().equals(key));
    }
    
    /**
     * Convert a Jira ticket to a tested ticket for QA reporting
     */
    private TestedTicket convertToTestedTicket(JiraTicket jiraTicket, Developer qaTester) {
        TestedTicket testedTicket = new TestedTicket(jiraTicket.getKey(), jiraTicket.getSummary());
        
        // Set basic properties
        testedTicket.setPriority(jiraTicket.getPriority());
        testedTicket.setTicketType(jiraTicket.getIssueType());
        
        // Determine test status based on Jira status
        String testStatus = determineTestStatus(jiraTicket.getStatus());
        testedTicket.setTestStatus(testStatus);
        
        // Set test date (use updated date as proxy for test date)
        if (jiraTicket.getUpdated() != null) {
            testedTicket.setTestDate(jiraTicket.getUpdated().toLocalDate());
        }
        
        // Determine if bugs were found (based on status and type)
        boolean bugsFound = determineBugsFound(jiraTicket);
        testedTicket.setBugsFound(bugsFound);
        
        // Try to determine original assignee (would need history data in real implementation)
        testedTicket.setOriginalAssignee("Developer"); // Placeholder
        
        // Generate test notes
        testedTicket.setTestNotes(generateTestNotes(jiraTicket, qaTester));
        
        return testedTicket;
    }
    
    /**
     * Determine test status based on Jira ticket status
     */
    private String determineTestStatus(String jiraStatus) {
        if (jiraStatus == null) return "Unknown";
        
        String status = jiraStatus.toLowerCase();
        
        if (status.contains("done") || status.contains("closed") || status.contains("resolved")) {
            return "Passed";
        } else if (status.contains("failed") || status.contains("rejected") || status.contains("bug")) {
            return "Failed";
        } else if (status.contains("testing") || status.contains("qa") || status.contains("review")) {
            return "In Testing";
        } else if (status.contains("progress") || status.contains("development")) {
            return "In Development";
        } else {
            return "Unknown";
        }
    }
    
    /**
     * Determine if bugs were found based on ticket properties
     */
    private boolean determineBugsFound(JiraTicket ticket) {
        // Check if ticket type indicates bug
        if (ticket.getIssueType() != null && 
            ticket.getIssueType().toLowerCase().contains("bug")) {
            return true;
        }
        
        // Check if status indicates failure
        if (ticket.getStatus() != null) {
            String status = ticket.getStatus().toLowerCase();
            if (status.contains("failed") || status.contains("rejected")) {
                return true;
            }
        }
        
        // Check priority (High/Critical might indicate bugs found)
        if (ticket.getPriority() != null) {
            String priority = ticket.getPriority().toLowerCase();
            if (priority.contains("critical") || priority.contains("blocker")) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Generate test notes for a tested ticket
     */
    private String generateTestNotes(JiraTicket ticket, Developer qaTester) {
        StringBuilder notes = new StringBuilder();
        notes.append("Tested by ").append(qaTester.getName());
        
        if (ticket.getUpdated() != null) {
            notes.append(" on ").append(ticket.getUpdated().toLocalDate());
        }
        
        if (ticket.getPriority() != null) {
            notes.append(" (Priority: ").append(ticket.getPriority()).append(")");
        }
        
        return notes.toString();
    }
    
    /**
     * Calculate QA-specific metrics for a tester summary
     */
    private void calculateQaMetrics(QaTesterSummary summary, List<JiraTicket> tickets) {
        int criticalBugs = 0;
        int testCases = 0;
        
        for (JiraTicket ticket : tickets) {
            // Count critical bugs found
            if (determineBugsFound(ticket)) {
                criticalBugs++;
            }
            
            // Estimate test cases executed (could be enhanced with real data)
            testCases += estimateTestCasesForTicket(ticket);
        }
        
        summary.setCriticalBugsFound(criticalBugs);
        summary.setTestCasesExecuted(testCases);
    }
    
    /**
     * Estimate number of test cases executed for a ticket
     */
    private int estimateTestCasesForTicket(JiraTicket ticket) {
        // This is a rough estimation - in real implementation, 
        // this could be based on test management tools integration
        
        if (ticket.getIssueType() != null) {
            String type = ticket.getIssueType().toLowerCase();
            
            if (type.contains("epic") || type.contains("feature")) {
                return 8; // Complex features need more test cases
            } else if (type.contains("story") || type.contains("task")) {
                return 5; // Regular stories
            } else if (type.contains("bug")) {
                return 3; // Bug verification
            } else {
                return 2; // Simple tasks
            }
        }
        
        return 3; // Default estimate
    }
}
