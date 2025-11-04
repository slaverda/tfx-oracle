package com.tfx.oracle.people.service;

import com.tfx.oracle.people.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for generating comprehensive work reports for developers
 * Combines Jira tickets, Git commits, and Pull Requests data
 */
public class WorkReportService {
    private static final Logger logger = LoggerFactory.getLogger(WorkReportService.class);
    
    private final JiraIntegrationService jiraService;
    // TODO: Add GitIntegrationService when implemented
    
    public WorkReportService() {
        this.jiraService = new JiraIntegrationService();
    }
    
    /**
     * Generate a comprehensive work report for a developer within a specific date range
     */
    public WorkReport generateReport(String developerEmail, String developerName, LocalDate startDate, LocalDate endDate) {
        logger.info("Generating work report for {} from {} to {}", developerName, startDate, endDate);
        
        WorkReport report = new WorkReport(developerEmail, developerName, startDate, endDate);
        
        try {
            // Fetch Jira tickets
            List<JiraTicket> jiraTickets = jiraService.fetchTicketsByEmail(developerEmail, startDate, endDate);
            report.setJiraTickets(jiraTickets);
            
            // Process Jira data and calculate metrics
            processJiraData(report, jiraTickets);
            
            // TODO: Fetch Git commits and PRs when Git integration is implemented
            // NO MOCK DATA - Return empty Git data until real Git integration is added
            processGitData(report, new GitData(new ArrayList<>(), new ArrayList<>()));
            
            // Calculate productivity metrics
            calculateProductivityMetrics(report);
            
            logger.info("Successfully generated work report for {} with {} tickets and {} commits", 
                       developerName, report.getTotalTickets(), report.getTotalCommits());
            
        } catch (Exception e) {
            logger.error("Failed to generate work report for " + developerName, e);
            // Return partial report with available data
        }
        
        return report;
    }
    
    /**
     * Generate reports for multiple developers
     */
    public List<WorkReport> generateReports(List<Developer> developers, LocalDate startDate, LocalDate endDate) {
        List<WorkReport> reports = new ArrayList<>();
        
        for (Developer developer : developers) {
            try {
                WorkReport report = generateReport(developer.getEmail(), developer.getName(), startDate, endDate);
                reports.add(report);
            } catch (Exception e) {
                logger.error("Failed to generate report for developer: " + developer.getName(), e);
            }
        }
        
        return reports;
    }
    
    /**
     * Process Jira tickets and calculate related metrics
     */
    private void processJiraData(WorkReport report, List<JiraTicket> tickets) {
        if (tickets == null || tickets.isEmpty()) {
            return;
        }
        
        report.setTotalTickets(tickets.size());
        
        // Count tickets by status
        long completedCount = tickets.stream().filter(JiraTicket::isDone).count();
        long inProgressCount = tickets.stream().filter(JiraTicket::isInProgress).count();
        
        report.setCompletedTickets((int) completedCount);
        report.setInProgressTickets((int) inProgressCount);
        
        // Calculate total time spent and story points
        double totalTimeSpent = tickets.stream()
            .mapToDouble(ticket -> ticket.getTimeSpentHours() != null ? ticket.getTimeSpentHours() : 0.0)
            .sum();
        report.setTotalTimeSpentHours(totalTimeSpent);
        
        int totalStoryPoints = tickets.stream()
            .mapToInt(ticket -> ticket.getStoryPoints() != null ? ticket.getStoryPoints() : 0)
            .sum();
        report.setTotalStoryPoints(totalStoryPoints);
        
        // Group tickets by status
        Map<String, Integer> ticketsByStatus = tickets.stream()
            .collect(Collectors.groupingBy(
                ticket -> ticket.getStatus() != null ? ticket.getStatus() : "Unknown",
                Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact)
            ));
        report.setTicketsByStatus(ticketsByStatus);
        
        // Group tickets by priority
        Map<String, Integer> ticketsByPriority = tickets.stream()
            .collect(Collectors.groupingBy(
                ticket -> ticket.getPriority() != null ? ticket.getPriority() : "Unknown",
                Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact)
            ));
        report.setTicketsByPriority(ticketsByPriority);
        
        logger.debug("Processed {} Jira tickets: {} completed, {} in progress, {:.1f} hours spent", 
                    tickets.size(), completedCount, inProgressCount, totalTimeSpent);
    }
    
    /**
     * Process Git data (commits and PRs) and calculate related metrics
     */
    private void processGitData(WorkReport report, GitData gitData) {
        if (gitData == null) {
            return;
        }
        
        List<GitCommit> commits = gitData.getCommits();
        List<PullRequest> pullRequests = gitData.getPullRequests();
        
        if (commits != null) {
            report.setCommits(commits);
            report.setTotalCommits(commits.size());
            
            // Calculate lines changed
            int linesAdded = commits.stream().mapToInt(GitCommit::getLinesAdded).sum();
            int linesDeleted = commits.stream().mapToInt(GitCommit::getLinesDeleted).sum();
            int filesChanged = commits.stream().mapToInt(GitCommit::getFilesChanged).sum();
            
            report.setLinesAdded(linesAdded);
            report.setLinesDeleted(linesDeleted);
            report.setFilesChanged(filesChanged);
            
            // Group commits by repository
            Map<String, Integer> commitsByRepo = commits.stream()
                .collect(Collectors.groupingBy(
                    commit -> commit.getRepositoryName() != null ? commit.getRepositoryName() : "Unknown",
                    Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact)
                ));
            report.setCommitsByRepository(commitsByRepo);
            
            // Daily commit activity
            Map<LocalDate, Integer> dailyActivity = commits.stream()
                .filter(commit -> commit.getCommitDate() != null)
                .collect(Collectors.groupingBy(
                    commit -> commit.getCommitDate().toLocalDate(),
                    Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact)
                ));
            report.setDailyCommitActivity(dailyActivity);
        }
        
        if (pullRequests != null) {
            report.setPullRequests(pullRequests);
            report.setTotalPullRequests(pullRequests.size());
            
            long mergedCount = pullRequests.stream().filter(PullRequest::isMerged).count();
            report.setMergedPullRequests((int) mergedCount);
        }
        
        logger.debug("Processed Git data: {} commits, {} PRs ({} merged)", 
                    report.getTotalCommits(), report.getTotalPullRequests(), report.getMergedPullRequests());
    }
    
    /**
     * Calculate productivity metrics based on processed data
     */
    private void calculateProductivityMetrics(WorkReport report) {
        long reportDays = report.getReportPeriodDays();
        
        if (reportDays > 0) {
            // Average commits per day
            double avgCommitsPerDay = (double) report.getTotalCommits() / reportDays;
            report.setAverageCommitsPerDay(avgCommitsPerDay);
            
            // Average tickets per day
            double avgTicketsPerDay = (double) report.getTotalTickets() / reportDays;
            report.setAverageTicketsPerDay(avgTicketsPerDay);
        }
        
        logger.debug("Calculated productivity metrics: {:.2f} commits/day, {:.2f} tickets/day", 
                    report.getAverageCommitsPerDay(), report.getAverageTicketsPerDay());
    }
    
    
    /**
     * Helper class to group Git-related data
     */
    private static class GitData {
        private final List<GitCommit> commits;
        private final List<PullRequest> pullRequests;
        
        public GitData(List<GitCommit> commits, List<PullRequest> pullRequests) {
            this.commits = commits;
            this.pullRequests = pullRequests;
        }
        
        public List<GitCommit> getCommits() { return commits; }
        public List<PullRequest> getPullRequests() { return pullRequests; }
    }
    
    /**
     * Get predefined time ranges for quick selection
     */
    public static Map<String, LocalDate[]> getPredefinedTimeRanges() {
        Map<String, LocalDate[]> ranges = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        
        // This Week (Monday to Sunday)
        LocalDate startOfWeek = today.minusDays(today.getDayOfWeek().getValue() - 1);
        ranges.put("This Week", new LocalDate[]{startOfWeek, today});
        
        // Last Week
        LocalDate lastWeekStart = startOfWeek.minusWeeks(1);
        LocalDate lastWeekEnd = startOfWeek.minusDays(1);
        ranges.put("Last Week", new LocalDate[]{lastWeekStart, lastWeekEnd});
        
        // This Month
        LocalDate startOfMonth = today.withDayOfMonth(1);
        ranges.put("This Month", new LocalDate[]{startOfMonth, today});
        
        // Last Month
        LocalDate lastMonthStart = startOfMonth.minusMonths(1);
        LocalDate lastMonthEnd = startOfMonth.minusDays(1);
        ranges.put("Last Month", new LocalDate[]{lastMonthStart, lastMonthEnd});
        
        // Last 30 Days
        ranges.put("Last 30 Days", new LocalDate[]{today.minusDays(30), today});
        
        // Last 90 Days
        ranges.put("Last 90 Days", new LocalDate[]{today.minusDays(90), today});
        
        return ranges;
    }
}
