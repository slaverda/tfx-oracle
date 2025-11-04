package com.tfx.oracle.people.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Report showing tickets tested by QA team members
 * QA team workflow: they test developer changes rather than create tickets
 */
public class QaTestingReport {
    private LocalDate startDate;
    private LocalDate endDate;
    private List<QaTesterSummary> qaTesterSummaries;
    
    public QaTestingReport(LocalDate startDate, LocalDate endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.qaTesterSummaries = new ArrayList<>();
    }
    
    public void addQaTesterSummary(QaTesterSummary summary) {
        this.qaTesterSummaries.add(summary);
    }
    
    // Getters and setters
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public List<QaTesterSummary> getQaTesterSummaries() { return qaTesterSummaries; }
    public void setQaTesterSummaries(List<QaTesterSummary> qaTesterSummaries) { this.qaTesterSummaries = qaTesterSummaries; }
    
    /**
     * Summary of testing work done by a QA team member
     */
    public static class QaTesterSummary {
        private String testerName;
        private String testerEmail;
        private List<TestedTicket> testedTickets;
        private int totalTicketsTested;
        private int criticalBugsFound;
        private int testCasesExecuted;
        
        public QaTesterSummary(String testerName, String testerEmail) {
            this.testerName = testerName;
            this.testerEmail = testerEmail;
            this.testedTickets = new ArrayList<>();
            this.totalTicketsTested = 0;
            this.criticalBugsFound = 0;
            this.testCasesExecuted = 0;
        }
        
        public void addTestedTicket(TestedTicket ticket) {
            this.testedTickets.add(ticket);
            this.totalTicketsTested++;
        }
        
        // Getters and setters
        public String getTesterName() { return testerName; }
        public void setTesterName(String testerName) { this.testerName = testerName; }
        
        public String getTesterEmail() { return testerEmail; }
        public void setTesterEmail(String testerEmail) { this.testerEmail = testerEmail; }
        
        public List<TestedTicket> getTestedTickets() { return testedTickets; }
        public void setTestedTickets(List<TestedTicket> testedTickets) { this.testedTickets = testedTickets; }
        
        public int getTotalTicketsTested() { return totalTicketsTested; }
        public void setTotalTicketsTested(int totalTicketsTested) { this.totalTicketsTested = totalTicketsTested; }
        
        public int getCriticalBugsFound() { return criticalBugsFound; }
        public void setCriticalBugsFound(int criticalBugsFound) { this.criticalBugsFound = criticalBugsFound; }
        
        public int getTestCasesExecuted() { return testCasesExecuted; }
        public void setTestCasesExecuted(int testCasesExecuted) { this.testCasesExecuted = testCasesExecuted; }
    }
    
    /**
     * Represents a ticket that was tested by QA
     */
    public static class TestedTicket {
        private String ticketKey;
        private String ticketSummary;
        private String originalAssignee; // The developer who worked on it
        private String testStatus; // "Passed", "Failed", "In Testing", etc.
        private String priority;
        private String ticketType;
        private LocalDate testDate;
        private String testNotes;
        private boolean bugsFound;
        
        public TestedTicket(String ticketKey, String ticketSummary) {
            this.ticketKey = ticketKey;
            this.ticketSummary = ticketSummary;
            this.bugsFound = false;
        }
        
        // Getters and setters
        public String getTicketKey() { return ticketKey; }
        public void setTicketKey(String ticketKey) { this.ticketKey = ticketKey; }
        
        public String getTicketSummary() { return ticketSummary; }
        public void setTicketSummary(String ticketSummary) { this.ticketSummary = ticketSummary; }
        
        public String getOriginalAssignee() { return originalAssignee; }
        public void setOriginalAssignee(String originalAssignee) { this.originalAssignee = originalAssignee; }
        
        public String getTestStatus() { return testStatus; }
        public void setTestStatus(String testStatus) { this.testStatus = testStatus; }
        
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        
        public String getTicketType() { return ticketType; }
        public void setTicketType(String ticketType) { this.ticketType = ticketType; }
        
        public LocalDate getTestDate() { return testDate; }
        public void setTestDate(LocalDate testDate) { this.testDate = testDate; }
        
        public String getTestNotes() { return testNotes; }
        public void setTestNotes(String testNotes) { this.testNotes = testNotes; }
        
        public boolean isBugsFound() { return bugsFound; }
        public void setBugsFound(boolean bugsFound) { this.bugsFound = bugsFound; }
        
        /**
         * Get a summary string for this tested ticket
         */
        public String getTestSummary() {
            return String.format("%s: %s [%s] - Tested by QA (%s)", 
                ticketKey, ticketSummary, testStatus, 
                bugsFound ? "Bugs Found" : "Passed");
        }
    }
    
    /**
     * Get summary statistics for the QA testing report
     */
    public QaTestingMetrics getQaTestingMetrics() {
        QaTestingMetrics metrics = new QaTestingMetrics();
        
        for (QaTesterSummary tester : qaTesterSummaries) {
            metrics.totalTesters++;
            metrics.totalTicketsTested += tester.getTotalTicketsTested();
            metrics.totalCriticalBugsFound += tester.getCriticalBugsFound();
            metrics.totalTestCasesExecuted += tester.getTestCasesExecuted();
            
            // Count tickets by status
            for (TestedTicket ticket : tester.getTestedTickets()) {
                if ("Passed".equalsIgnoreCase(ticket.getTestStatus())) {
                    metrics.ticketsPassed++;
                } else if ("Failed".equalsIgnoreCase(ticket.getTestStatus())) {
                    metrics.ticketsFailed++;
                } else {
                    metrics.ticketsInTesting++;
                }
            }
        }
        
        // Calculate averages
        if (metrics.totalTesters > 0) {
            metrics.avgTicketsPerTester = (double) metrics.totalTicketsTested / metrics.totalTesters;
            metrics.avgTestCasesPerTester = (double) metrics.totalTestCasesExecuted / metrics.totalTesters;
        }
        
        // Calculate pass rate
        if (metrics.totalTicketsTested > 0) {
            metrics.testPassRate = (double) metrics.ticketsPassed / metrics.totalTicketsTested * 100.0;
        }
        
        return metrics;
    }
    
    /**
     * Metrics for QA testing performance
     */
    public static class QaTestingMetrics {
        public int totalTesters = 0;
        public int totalTicketsTested = 0;
        public int totalCriticalBugsFound = 0;
        public int totalTestCasesExecuted = 0;
        public int ticketsPassed = 0;
        public int ticketsFailed = 0;
        public int ticketsInTesting = 0;
        public double avgTicketsPerTester = 0.0;
        public double avgTestCasesPerTester = 0.0;
        public double testPassRate = 0.0;
        
        public String getSummaryString() {
            return String.format("QA Testing Summary: %d testers, %d tickets tested, %.1f%% pass rate, %d bugs found",
                totalTesters, totalTicketsTested, testPassRate, totalCriticalBugsFound);
        }
    }
}
