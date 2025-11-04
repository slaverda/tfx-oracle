package com.tfx.oracle.people.service;

import com.tfx.oracle.people.model.*;
import com.tfx.oracle.people.model.TeamReport.DeveloperWorkSummary;
import com.tfx.oracle.people.model.TeamReport.JiraTaskSummary;
import com.tfx.oracle.people.model.QaTestingReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for generating team-based reports with streamlined Jira task information
 * and research work detection
 */
public class TeamReportService {
    private static final Logger logger = LoggerFactory.getLogger(TeamReportService.class);
    
    private final JiraIntegrationService jiraIntegrationService;
    private final WorkReportService workReportService;
    private final BitbucketIntegrationService bitbucketIntegrationService;
    private final QaTestingService qaTestingService;
    private PeopleMetricsService peopleMetricsService; // Single source of truth for team data
    
    public TeamReportService() {
        this.jiraIntegrationService = new JiraIntegrationService();
        this.workReportService = new WorkReportService();
        this.bitbucketIntegrationService = new BitbucketIntegrationService();
        this.qaTestingService = new QaTestingService();
    }
    
    /**
     * Setter for PeopleMetricsService injection - ensures single source of truth for team data
     */
    public void setPeopleMetricsService(PeopleMetricsService peopleMetricsService) {
        this.peopleMetricsService = peopleMetricsService;
        // Also inject into QA testing service
        this.qaTestingService.setPeopleMetricsService(peopleMetricsService);
        logger.debug("PeopleMetricsService injected into TeamReportService and QaTestingService - now using single source of truth for team data");
    }
    
    /**
     * Generates team reports for all teams within the specified date range
     * Uses PeopleMetricsService as single source of truth for team data
     */
    public List<TeamReport> generateAllTeamReports(LocalDate startDate, LocalDate endDate) {
        if (peopleMetricsService == null) {
            logger.error("PeopleMetricsService not injected! Cannot generate team reports without single source of truth.");
            return new ArrayList<>();
        }
        
        // Get developers from single source of truth (People Management system)
        List<Developer> developers = peopleMetricsService.getAllDevelopers();
        logger.info("Generating team reports for {} developers from People Management system ({} to {})", 
            developers.size(), startDate, endDate);
        
        // Group developers by team using the same logic as People Management
        Map<String, List<Developer>> developersByTeam = groupDevelopersByTeam(developers);
        
        logger.info("Found {} teams from People Management system:", developersByTeam.size());
        for (Map.Entry<String, List<Developer>> entry : developersByTeam.entrySet()) {
            logger.info("  - Team '{}': {} developers", entry.getKey(), entry.getValue().size());
        }
        
        List<TeamReport> teamReports = new ArrayList<>();
        
        for (Map.Entry<String, List<Developer>> entry : developersByTeam.entrySet()) {
            String teamName = entry.getKey();
            List<Developer> teamDevelopers = entry.getValue();
            
            logger.debug("Generating report for team: {} with {} developers", teamName, teamDevelopers.size());
            
            TeamReport teamReport = generateTeamReport(teamName, teamDevelopers, startDate, endDate);
            teamReports.add(teamReport);
        }
        
        logger.info("Generated {} team reports", teamReports.size());
        return teamReports;
    }
    
    /**
     * Generates a report for a specific team
     */
    public TeamReport generateTeamReport(String teamName, List<Developer> teamDevelopers, LocalDate startDate, LocalDate endDate) {
        TeamReport teamReport = new TeamReport(teamName, startDate, endDate);
        
        logger.info("=== GENERATING REPORT FOR TEAM: {} ===", teamName);
        logger.info("Team {} has {} developers:", teamName, teamDevelopers.size());
        for (Developer dev : teamDevelopers) {
            logger.info("  - {} ({})", dev.getName(), dev.getEmail());
        }
        
        for (Developer developer : teamDevelopers) {
            logger.info("Processing developer: {} ({})", developer.getName(), developer.getEmail());
            DeveloperWorkSummary summary = generateDeveloperSummary(developer, startDate, endDate);
            teamReport.addDeveloperSummary(summary);
            logger.info("Added summary for {}: {} tasks", developer.getName(), summary.getJiraTasks().size());
        }
        
        logger.info("=== TEAM {} REPORT COMPLETE: {} total developers processed ===", teamName, teamDevelopers.size());
        return teamReport;
    }
    
    /**
     * Generates a streamlined work summary for a developer
     */
    private DeveloperWorkSummary generateDeveloperSummary(Developer developer, LocalDate startDate, LocalDate endDate) {
        logger.info("🔍 GENERATING SUMMARY FOR DEVELOPER: {} ({})", developer.getName(), developer.getEmail());
        logger.info("Team: {}, Date Range: {} to {}", developer.getTeamName(), startDate, endDate);
        
        DeveloperWorkSummary summary = new DeveloperWorkSummary(developer.getName(), developer.getEmail());
        
        try {
            // Refresh Jira configuration to ensure we have the latest settings
            jiraIntegrationService.refreshConfiguration();
            logger.info("Jira configuration refreshed for {}", developer.getName());
            
            // Get Jira tickets for the developer
            logger.info("📋 Fetching Jira tickets for {} ({})...", developer.getName(), developer.getEmail());
            List<JiraTicket> jiraTickets = jiraIntegrationService.fetchTicketsByEmail(
                developer.getEmail(), startDate, endDate);
            
            logger.info("📊 JIRA RESULT for {} ({}): {} tickets found (Jira configured: {})", 
                developer.getName(), developer.getEmail(), jiraTickets.size(), jiraIntegrationService.isConfigured());
            
            if (jiraTickets.isEmpty()) {
                logger.warn("⚠️  NO JIRA TICKETS found for {} ({})", developer.getName(), developer.getEmail());
                logger.warn("This developer will show 0 tasks in the team report");
            } else {
                logger.info("✅ FOUND {} Jira tickets for {} ({}): {}", 
                    jiraTickets.size(), developer.getName(), developer.getEmail(),
                    jiraTickets.stream().map(t -> t.getKey()).collect(java.util.stream.Collectors.joining(", ")));
            }
            
            // Get Git data (mock for now)
            WorkReport workReport = workReportService.generateReport(
                developer.getEmail(), developer.getName(), startDate, endDate);
            
            // Convert to streamlined task summaries
            List<JiraTaskSummary> taskSummaries = convertToTaskSummaries(jiraTickets, workReport);
            summary.setJiraTasks(taskSummaries);
            
            // Calculate totals
            summary.setTotalCommits(workReport.getTotalCommits());
            summary.setTotalPullRequests(workReport.getTotalPullRequests());
            
            // Count research tasks (tasks with comments but no commits)
            int researchTasks = (int) taskSummaries.stream()
                .filter(JiraTaskSummary::isResearchWork)
                .count();
            summary.setResearchTasks(researchTasks);
            
            logger.info("📈 FINAL SUMMARY for {} ({}): {} tasks, {} commits, {} PRs, {} research tasks", 
                developer.getName(), developer.getEmail(), taskSummaries.size(), summary.getTotalCommits(), 
                summary.getTotalPullRequests(), researchTasks);
            
        } catch (Exception e) {
            logger.error("❌ FAILED to generate summary for developer: {} ({})", developer.getName(), developer.getEmail(), e);
            // NO MOCK DATA - Return empty summary and force user to fix Jira configuration
            logger.error("Returning empty summary - please check Jira configuration in Settings");
            summary.setJiraTasks(new ArrayList<>());
            summary.setTotalCommits(0);
            summary.setTotalPullRequests(0);
            summary.setResearchTasks(0);
        }
        
        logger.info("✅ COMPLETED summary generation for {} ({})", developer.getName(), developer.getEmail());
        return summary;
    }
    
    /**
     * Converts Jira tickets and work report data to streamlined task summaries
     */
    private List<JiraTaskSummary> convertToTaskSummaries(List<JiraTicket> jiraTickets, WorkReport workReport) {
        List<JiraTaskSummary> taskSummaries = new ArrayList<>();
        
        for (JiraTicket ticket : jiraTickets) {
            JiraTaskSummary taskSummary = new JiraTaskSummary();
            
            // Basic ticket information
            taskSummary.setKey(ticket.getKey());
            taskSummary.setBriefDescription(ticket.getSummary());
            taskSummary.setStatus(ticket.getStatus());
            taskSummary.setPriority(ticket.getPriority());
            taskSummary.setTaskType(ticket.getIssueType());
            
            // Count commits and PRs related to this ticket
            int commitCount = countCommitsForTicket(ticket.getKey(), workReport.getCommits());
            int prCount = countPRsForTicket(ticket.getKey(), workReport.getPullRequests());
            
            taskSummary.setCommitCount(commitCount);
            taskSummary.setPullRequestCount(prCount);
            
            // Estimate comment count (mock for now - would come from Jira API)
            int commentCount = estimateCommentCount(ticket);
            taskSummary.setCommentCount(commentCount);
            
            taskSummaries.add(taskSummary);
        }
        
        return taskSummaries;
    }
    
    /**
     * Counts commits related to a specific Jira ticket
     */
    private int countCommitsForTicket(String ticketKey, List<GitCommit> commits) {
        if (commits == null || ticketKey == null) return 0;
        
        return (int) commits.stream()
            .filter(commit -> commit.getJiraTicketKeys() != null && 
                            commit.getJiraTicketKeys().contains(ticketKey))
            .count();
    }
    
    /**
     * Counts pull requests related to a specific Jira ticket
     */
    private int countPRsForTicket(String ticketKey, List<PullRequest> pullRequests) {
        if (pullRequests == null || ticketKey == null) return 0;
        
        return (int) pullRequests.stream()
            .filter(pr -> pr.getJiraTicketKeys() != null && 
                         pr.getJiraTicketKeys().contains(ticketKey))
            .count();
    }
    
    /**
     * Estimates comment count for a ticket (would be replaced with real Jira API call)
     */
    private int estimateCommentCount(JiraTicket ticket) {
        // Mock estimation based on ticket type and status
        if ("Research".equalsIgnoreCase(ticket.getIssueType()) || 
            "Investigation".equalsIgnoreCase(ticket.getIssueType())) {
            return 3 + (int)(Math.random() * 5); // 3-7 comments for research tasks
        } else if ("Bug".equalsIgnoreCase(ticket.getIssueType())) {
            return 2 + (int)(Math.random() * 4); // 2-5 comments for bugs
        } else {
            return (int)(Math.random() * 3); // 0-2 comments for regular tasks
        }
    }
    
    /**
     * Groups developers by their team names, excluding QA team members
     * QA team members are handled separately in QA testing reports
     */
    private Map<String, List<Developer>> groupDevelopersByTeam(List<Developer> developers) {
        return developers.stream()
            .filter(developer -> !isQaTeamMember(developer)) // Exclude QA team members
            .collect(Collectors.groupingBy(
                developer -> developer.getTeamName() != null ? developer.getTeamName() : "Unassigned",
                LinkedHashMap::new,
                Collectors.toList()
            ));
    }
    
    /**
     * Check if a developer is a QA team member
     * QA team members are excluded from regular team reports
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
     * Generate QA testing report for the specified date range
     * QA team members test developer changes rather than create tickets
     */
    public QaTestingReport generateQaTestingReport(LocalDate startDate, LocalDate endDate) {
        if (peopleMetricsService == null) {
            logger.error("PeopleMetricsService not injected! Cannot generate QA testing report.");
            return new QaTestingReport(startDate, endDate);
        }
        
        logger.info("=== GENERATING QA TESTING REPORT ===");
        logger.info("Date Range: {} to {}", startDate, endDate);
        
        QaTestingReport qaReport = qaTestingService.generateQaTestingReport(startDate, endDate);
        
        logger.info("=== QA TESTING REPORT COMPLETE ===");
        logger.info("QA Report Summary: {}", qaReport.getQaTestingMetrics().getSummaryString());
        
        return qaReport;
    }
    
    /**
     * Export QA testing report to a unified format
     */
    public String exportQaTestingReport(QaTestingReport qaReport, String format) {
        logger.info("Exporting QA testing report to {} format", format);
        
        StringBuilder export = new StringBuilder();
        export.append("=== QA TESTING REPORT EXPORT ===\n");
        export.append(String.format("Generated on: %s\n", LocalDate.now()));
        export.append(String.format("Period: %s to %s\n\n", qaReport.getStartDate(), qaReport.getEndDate()));
        
        // QA Testing Metrics
        QaTestingReport.QaTestingMetrics metrics = qaReport.getQaTestingMetrics();
        export.append("QA TESTING METRICS:\n");
        export.append(String.format("- Total QA Testers: %d\n", metrics.totalTesters));
        export.append(String.format("- Total Tickets Tested: %d\n", metrics.totalTicketsTested));
        export.append(String.format("- Test Pass Rate: %.1f%%\n", metrics.testPassRate));
        export.append(String.format("- Critical Bugs Found: %d\n", metrics.totalCriticalBugsFound));
        export.append(String.format("- Total Test Cases Executed: %d\n", metrics.totalTestCasesExecuted));
        export.append(String.format("- Avg Tickets per Tester: %.1f\n", metrics.avgTicketsPerTester));
        export.append(String.format("- Tickets Passed: %d\n", metrics.ticketsPassed));
        export.append(String.format("- Tickets Failed: %d\n", metrics.ticketsFailed));
        export.append(String.format("- Tickets In Testing: %d\n\n", metrics.ticketsInTesting));
        
        // QA Tester Details
        export.append("QA TESTER DETAILS:\n");
        for (QaTestingReport.QaTesterSummary testerSummary : qaReport.getQaTesterSummaries()) {
            export.append(String.format("\n%s (%s):\n", testerSummary.getTesterName(), testerSummary.getTesterEmail()));
            export.append(String.format("  Testing Summary: %d tickets tested, %d bugs found, %d test cases executed\n", 
                testerSummary.getTotalTicketsTested(), testerSummary.getCriticalBugsFound(), 
                testerSummary.getTestCasesExecuted()));
            
            export.append("  Tested Tickets:\n");
            for (QaTestingReport.TestedTicket ticket : testerSummary.getTestedTickets()) {
                export.append(String.format("    - %s: %s [%s] - %s\n", 
                    ticket.getTicketKey(), ticket.getTicketSummary(), ticket.getTestStatus(), 
                    ticket.isBugsFound() ? "Bugs Found" : "Passed"));
            }
        }
        
        return export.toString();
    }
    
    
    /**
     * Exports all team reports to a unified format (placeholder for actual export implementation)
     */
    public String exportAllTeamReports(List<TeamReport> teamReports, String format) {
        logger.info("Exporting {} team reports to {} format", teamReports.size(), format);
        
        StringBuilder export = new StringBuilder();
        export.append("=== TEAM REPORTS EXPORT ===\n");
        export.append(String.format("Generated on: %s\n", LocalDate.now()));
        export.append(String.format("Period: %s to %s\n\n", 
            teamReports.isEmpty() ? "N/A" : teamReports.get(0).getStartDate(),
            teamReports.isEmpty() ? "N/A" : teamReports.get(0).getEndDate()));
        
        for (TeamReport teamReport : teamReports) {
            export.append(formatTeamReportForExport(teamReport));
            export.append("\n" + "=".repeat(80) + "\n\n");
        }
        
        return export.toString();
    }
    
    /**
     * Formats a single team report for export
     */
    private String formatTeamReportForExport(TeamReport teamReport) {
        StringBuilder sb = new StringBuilder();
        
        // Team header
        sb.append(String.format("TEAM: %s\n", teamReport.getTeamName()));
        sb.append(String.format("Period: %s to %s\n", teamReport.getStartDate(), teamReport.getEndDate()));
        sb.append(String.format("Team Summary: %s\n\n", teamReport.getSummaryString()));
        
        // Team metrics
        TeamReport.TeamMetrics metrics = teamReport.getTeamMetrics();
        sb.append("TEAM METRICS:\n");
        sb.append(String.format("- Developers: %d\n", metrics.getTotalDevelopers()));
        sb.append(String.format("- Total Tasks: %d (%.1f%% completed)\n", 
            metrics.getTotalJiraTasks(), metrics.getCompletionRate()));
        sb.append(String.format("- Total Commits: %d (%.1f avg per developer)\n", 
            metrics.getTotalCommits(), metrics.getAvgCommitsPerDeveloper()));
        sb.append(String.format("- Total Pull Requests: %d\n", metrics.getTotalPullRequests()));
        sb.append(String.format("- Research Tasks: %d\n", metrics.getTotalResearchTasks()));
        sb.append(String.format("- Productivity Score: %.1f\n\n", metrics.getTeamProductivityScore()));
        
        // Developer details
        sb.append("DEVELOPER DETAILS:\n");
        for (DeveloperWorkSummary devSummary : teamReport.getDeveloperSummaries()) {
            sb.append(String.format("\n%s (%s):\n", devSummary.getDeveloperName(), devSummary.getDeveloperEmail()));
            sb.append(String.format("  Summary: %d tasks, %d commits, %d PRs, %d research tasks\n", 
                devSummary.getJiraTasks().size(), devSummary.getTotalCommits(), 
                devSummary.getTotalPullRequests(), devSummary.getResearchTasks()));
            
            sb.append("  Tasks:\n");
            for (JiraTaskSummary task : devSummary.getJiraTasks()) {
                sb.append(String.format("    - %s: %s [%s] - %s\n", 
                    task.getKey(), task.getBriefDescription(), task.getStatus(), task.getActivitySummary()));
            }
        }
        
        return sb.toString();
    }
}
