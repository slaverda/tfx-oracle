package com.tfx.oracle.people.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Model representing a comprehensive work report for a developer over a specific time period
 */
public class WorkReport {
    private String developerEmail;
    private String developerName;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime generatedAt;
    
    // Jira Data
    private List<JiraTicket> jiraTickets;
    private int totalTickets;
    private int completedTickets;
    private int inProgressTickets;
    private double totalTimeSpentHours;
    private int totalStoryPoints;
    
    // Git Data
    private List<GitCommit> commits;
    private List<PullRequest> pullRequests;
    private int totalCommits;
    private int totalPullRequests;
    private int mergedPullRequests;
    private int linesAdded;
    private int linesDeleted;
    private int filesChanged;
    
    // Productivity Metrics
    private double averageCommitsPerDay;
    private double averageTicketsPerDay;
    private Map<String, Integer> ticketsByStatus;
    private Map<String, Integer> ticketsByPriority;
    private Map<String, Integer> commitsByRepository;
    private Map<LocalDate, Integer> dailyCommitActivity;
    
    // Constructors
    public WorkReport() {
        this.generatedAt = LocalDateTime.now();
    }
    
    public WorkReport(String developerEmail, String developerName, LocalDate startDate, LocalDate endDate) {
        this();
        this.developerEmail = developerEmail;
        this.developerName = developerName;
        this.startDate = startDate;
        this.endDate = endDate;
    }
    
    // Getters and Setters
    public String getDeveloperEmail() { return developerEmail; }
    public void setDeveloperEmail(String developerEmail) { this.developerEmail = developerEmail; }
    
    public String getDeveloperName() { return developerName; }
    public void setDeveloperName(String developerName) { this.developerName = developerName; }
    
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    
    public List<JiraTicket> getJiraTickets() { return jiraTickets; }
    public void setJiraTickets(List<JiraTicket> jiraTickets) { this.jiraTickets = jiraTickets; }
    
    public int getTotalTickets() { return totalTickets; }
    public void setTotalTickets(int totalTickets) { this.totalTickets = totalTickets; }
    
    public int getCompletedTickets() { return completedTickets; }
    public void setCompletedTickets(int completedTickets) { this.completedTickets = completedTickets; }
    
    public int getInProgressTickets() { return inProgressTickets; }
    public void setInProgressTickets(int inProgressTickets) { this.inProgressTickets = inProgressTickets; }
    
    public double getTotalTimeSpentHours() { return totalTimeSpentHours; }
    public void setTotalTimeSpentHours(double totalTimeSpentHours) { this.totalTimeSpentHours = totalTimeSpentHours; }
    
    public int getTotalStoryPoints() { return totalStoryPoints; }
    public void setTotalStoryPoints(int totalStoryPoints) { this.totalStoryPoints = totalStoryPoints; }
    
    public List<GitCommit> getCommits() { return commits; }
    public void setCommits(List<GitCommit> commits) { this.commits = commits; }
    
    public List<PullRequest> getPullRequests() { return pullRequests; }
    public void setPullRequests(List<PullRequest> pullRequests) { this.pullRequests = pullRequests; }
    
    public int getTotalCommits() { return totalCommits; }
    public void setTotalCommits(int totalCommits) { this.totalCommits = totalCommits; }
    
    public int getTotalPullRequests() { return totalPullRequests; }
    public void setTotalPullRequests(int totalPullRequests) { this.totalPullRequests = totalPullRequests; }
    
    public int getMergedPullRequests() { return mergedPullRequests; }
    public void setMergedPullRequests(int mergedPullRequests) { this.mergedPullRequests = mergedPullRequests; }
    
    public int getLinesAdded() { return linesAdded; }
    public void setLinesAdded(int linesAdded) { this.linesAdded = linesAdded; }
    
    public int getLinesDeleted() { return linesDeleted; }
    public void setLinesDeleted(int linesDeleted) { this.linesDeleted = linesDeleted; }
    
    public int getFilesChanged() { return filesChanged; }
    public void setFilesChanged(int filesChanged) { this.filesChanged = filesChanged; }
    
    public double getAverageCommitsPerDay() { return averageCommitsPerDay; }
    public void setAverageCommitsPerDay(double averageCommitsPerDay) { this.averageCommitsPerDay = averageCommitsPerDay; }
    
    public double getAverageTicketsPerDay() { return averageTicketsPerDay; }
    public void setAverageTicketsPerDay(double averageTicketsPerDay) { this.averageTicketsPerDay = averageTicketsPerDay; }
    
    public Map<String, Integer> getTicketsByStatus() { return ticketsByStatus; }
    public void setTicketsByStatus(Map<String, Integer> ticketsByStatus) { this.ticketsByStatus = ticketsByStatus; }
    
    public Map<String, Integer> getTicketsByPriority() { return ticketsByPriority; }
    public void setTicketsByPriority(Map<String, Integer> ticketsByPriority) { this.ticketsByPriority = ticketsByPriority; }
    
    public Map<String, Integer> getCommitsByRepository() { return commitsByRepository; }
    public void setCommitsByRepository(Map<String, Integer> commitsByRepository) { this.commitsByRepository = commitsByRepository; }
    
    public Map<LocalDate, Integer> getDailyCommitActivity() { return dailyCommitActivity; }
    public void setDailyCommitActivity(Map<LocalDate, Integer> dailyCommitActivity) { this.dailyCommitActivity = dailyCommitActivity; }
    
    // Utility methods
    public int getTotalLinesChanged() {
        return linesAdded + linesDeleted;
    }
    
    public double getTicketCompletionRate() {
        return totalTickets > 0 ? (double) completedTickets / totalTickets * 100 : 0;
    }
    
    public double getPullRequestMergeRate() {
        return totalPullRequests > 0 ? (double) mergedPullRequests / totalPullRequests * 100 : 0;
    }
    
    public long getReportPeriodDays() {
        return startDate != null && endDate != null ? 
            java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1 : 0;
    }
    
    public boolean hasJiraData() {
        return jiraTickets != null && !jiraTickets.isEmpty();
    }
    
    public boolean hasGitData() {
        return (commits != null && !commits.isEmpty()) || (pullRequests != null && !pullRequests.isEmpty());
    }
    
    @Override
    public String toString() {
        return String.format("WorkReport[%s: %s to %s - %d tickets, %d commits, %d PRs]", 
                           developerName, startDate, endDate, totalTickets, totalCommits, totalPullRequests);
    }
}
