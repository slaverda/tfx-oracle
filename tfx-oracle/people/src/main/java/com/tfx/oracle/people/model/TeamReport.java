package com.tfx.oracle.people.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Represents a comprehensive report for a team showing all developers' work
 * with streamlined Jira task information and research work detection
 */
public class TeamReport {
    private String teamName;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<DeveloperWorkSummary> developerSummaries;
    private TeamMetrics teamMetrics;
    
    public TeamReport() {
        this.developerSummaries = new ArrayList<>();
        this.teamMetrics = new TeamMetrics();
    }
    
    public TeamReport(String teamName, LocalDate startDate, LocalDate endDate) {
        this();
        this.teamName = teamName;
        this.startDate = startDate;
        this.endDate = endDate;
    }
    
    /**
     * Summary of a developer's work within the team report
     */
    public static class DeveloperWorkSummary {
        private String developerName;
        private String developerEmail;
        private List<JiraTaskSummary> jiraTasks;
        private int totalCommits;
        private int totalPullRequests;
        private int researchTasks; // Tasks with comments but no commits
        
        public DeveloperWorkSummary() {
            this.jiraTasks = new ArrayList<>();
        }
        
        public DeveloperWorkSummary(String developerName, String developerEmail) {
            this();
            this.developerName = developerName;
            this.developerEmail = developerEmail;
        }
        
        // Getters and setters
        public String getDeveloperName() { return developerName; }
        public void setDeveloperName(String developerName) { this.developerName = developerName; }
        
        public String getDeveloperEmail() { return developerEmail; }
        public void setDeveloperEmail(String developerEmail) { this.developerEmail = developerEmail; }
        
        public List<JiraTaskSummary> getJiraTasks() { return jiraTasks; }
        public void setJiraTasks(List<JiraTaskSummary> jiraTasks) { this.jiraTasks = jiraTasks; }
        
        public int getTotalCommits() { return totalCommits; }
        public void setTotalCommits(int totalCommits) { this.totalCommits = totalCommits; }
        
        public int getTotalPullRequests() { return totalPullRequests; }
        public void setTotalPullRequests(int totalPullRequests) { this.totalPullRequests = totalPullRequests; }
        
        public int getResearchTasks() { return researchTasks; }
        public void setResearchTasks(int researchTasks) { this.researchTasks = researchTasks; }
        
        public void addJiraTask(JiraTaskSummary task) {
            this.jiraTasks.add(task);
        }
    }
    
    /**
     * Streamlined Jira task information focusing on essential details
     */
    public static class JiraTaskSummary {
        private String key;
        private String link;
        private String briefDescription;
        private String fullDescription; // Full task description for detailed reports
        private String firstSentenceDescription; // First sentence of description
        private String status;
        private String priority;
        private String epicKey; // Epic this task belongs to
        private String epicName; // Epic name for grouping
        private int commitCount;
        private int pullRequestCount;
        private int commentCount;
        private boolean isResearchWork; // True if no commits but has comments
        private String taskType;
        
        public JiraTaskSummary() {}
        
        public JiraTaskSummary(String key, String briefDescription) {
            this.key = key;
            this.briefDescription = briefDescription;
        }
        
        // Getters and setters
        public String getKey() { return key; }
        public void setKey(String key) { 
            this.key = key;
            // Auto-generate link based on key (will be configurable)
            this.link = generateJiraLink(key);
        }
        
        public String getLink() { return link; }
        public void setLink(String link) { this.link = link; }
        
        public String getBriefDescription() { return briefDescription; }
        public void setBriefDescription(String briefDescription) { 
            // Limit to 100 characters for brief display
            if (briefDescription != null && briefDescription.length() > 100) {
                this.briefDescription = briefDescription.substring(0, 97) + "...";
            } else {
                this.briefDescription = briefDescription;
            }
        }
        
        public String getFullDescription() { return fullDescription; }
        public void setFullDescription(String fullDescription) { 
            this.fullDescription = fullDescription;
            // Extract first sentence for detailed reports
            if (fullDescription != null && !fullDescription.trim().isEmpty()) {
                String[] sentences = fullDescription.split("[.!?]+");
                if (sentences.length > 0) {
                    this.firstSentenceDescription = sentences[0].trim();
                    if (this.firstSentenceDescription.length() > 150) {
                        this.firstSentenceDescription = this.firstSentenceDescription.substring(0, 147) + "...";
                    }
                } else {
                    this.firstSentenceDescription = fullDescription.length() > 150 ? 
                        fullDescription.substring(0, 147) + "..." : fullDescription;
                }
            }
        }
        
        public String getFirstSentenceDescription() { return firstSentenceDescription; }
        
        public String getEpicKey() { return epicKey; }
        public void setEpicKey(String epicKey) { this.epicKey = epicKey; }
        
        public String getEpicName() { return epicName; }
        public void setEpicName(String epicName) { this.epicName = epicName; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        
        public int getCommitCount() { return commitCount; }
        public void setCommitCount(int commitCount) { 
            this.commitCount = commitCount;
            updateResearchWorkFlag();
        }
        
        public int getPullRequestCount() { return pullRequestCount; }
        public void setPullRequestCount(int pullRequestCount) { this.pullRequestCount = pullRequestCount; }
        
        public int getCommentCount() { return commentCount; }
        public void setCommentCount(int commentCount) { 
            this.commentCount = commentCount;
            updateResearchWorkFlag();
        }
        
        public boolean isResearchWork() { return isResearchWork; }
        public void setResearchWork(boolean researchWork) { this.isResearchWork = researchWork; }
        
        public String getTaskType() { return taskType; }
        public void setTaskType(String taskType) { this.taskType = taskType; }
        
        /**
         * Determines if this is research work (no commits but has comments)
         */
        private void updateResearchWorkFlag() {
            this.isResearchWork = (commitCount == 0 && commentCount > 0);
        }
        
        /**
         * Generates Jira link from task key (will be configurable)
         */
        private String generateJiraLink(String key) {
            // This will be configurable based on Jira instance
            return "https://thinkmarkets.atlassian.net/browse/" + key;
        }
        
        /**
         * Gets a summary string showing commit and PR counts
         */
        public String getActivitySummary() {
            if (isResearchWork) {
                return String.format("Research (%d comments)", commentCount);
            } else {
                return String.format("%d commits, %d PRs", commitCount, pullRequestCount);
            }
        }
    }
    
    /**
     * Team-level metrics aggregated from all developers
     */
    public static class TeamMetrics {
        private int totalDevelopers;
        private int totalJiraTasks;
        private int totalCommits;
        private int totalPullRequests;
        private int totalResearchTasks;
        private int completedTasks;
        private double teamProductivityScore;
        
        public TeamMetrics() {}
        
        // Getters and setters
        public int getTotalDevelopers() { return totalDevelopers; }
        public void setTotalDevelopers(int totalDevelopers) { this.totalDevelopers = totalDevelopers; }
        
        public int getTotalJiraTasks() { return totalJiraTasks; }
        public void setTotalJiraTasks(int totalJiraTasks) { this.totalJiraTasks = totalJiraTasks; }
        
        public int getTotalCommits() { return totalCommits; }
        public void setTotalCommits(int totalCommits) { this.totalCommits = totalCommits; }
        
        public int getTotalPullRequests() { return totalPullRequests; }
        public void setTotalPullRequests(int totalPullRequests) { this.totalPullRequests = totalPullRequests; }
        
        public int getTotalResearchTasks() { return totalResearchTasks; }
        public void setTotalResearchTasks(int totalResearchTasks) { this.totalResearchTasks = totalResearchTasks; }
        
        public int getCompletedTasks() { return completedTasks; }
        public void setCompletedTasks(int completedTasks) { this.completedTasks = completedTasks; }
        
        public double getTeamProductivityScore() { return teamProductivityScore; }
        public void setTeamProductivityScore(double teamProductivityScore) { this.teamProductivityScore = teamProductivityScore; }
        
        /**
         * Calculates completion rate as percentage
         */
        public double getCompletionRate() {
            return totalJiraTasks > 0 ? (completedTasks * 100.0 / totalJiraTasks) : 0.0;
        }
        
        /**
         * Gets average commits per developer
         */
        public double getAvgCommitsPerDeveloper() {
            return totalDevelopers > 0 ? (totalCommits * 1.0 / totalDevelopers) : 0.0;
        }
    }
    
    // Main class getters and setters
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public List<DeveloperWorkSummary> getDeveloperSummaries() { return developerSummaries; }
    public void setDeveloperSummaries(List<DeveloperWorkSummary> developerSummaries) { this.developerSummaries = developerSummaries; }
    
    public TeamMetrics getTeamMetrics() { return teamMetrics; }
    public void setTeamMetrics(TeamMetrics teamMetrics) { this.teamMetrics = teamMetrics; }
    
    /**
     * Adds a developer summary to the team report
     */
    public void addDeveloperSummary(DeveloperWorkSummary summary) {
        this.developerSummaries.add(summary);
        updateTeamMetrics();
    }
    
    /**
     * Updates team metrics based on developer summaries
     */
    public void updateTeamMetrics() {
        teamMetrics.setTotalDevelopers(developerSummaries.size());
        
        int totalTasks = 0;
        int totalCommits = 0;
        int totalPRs = 0;
        int totalResearch = 0;
        int completedTasks = 0;
        
        for (DeveloperWorkSummary summary : developerSummaries) {
            totalTasks += summary.getJiraTasks().size();
            totalCommits += summary.getTotalCommits();
            totalPRs += summary.getTotalPullRequests();
            totalResearch += summary.getResearchTasks();
            
            // Count completed tasks
            completedTasks += summary.getJiraTasks().stream()
                .mapToInt(task -> "Done".equalsIgnoreCase(task.getStatus()) || 
                                "Closed".equalsIgnoreCase(task.getStatus()) || 
                                "Resolved".equalsIgnoreCase(task.getStatus()) ? 1 : 0)
                .sum();
        }
        
        teamMetrics.setTotalJiraTasks(totalTasks);
        teamMetrics.setTotalCommits(totalCommits);
        teamMetrics.setTotalPullRequests(totalPRs);
        teamMetrics.setTotalResearchTasks(totalResearch);
        teamMetrics.setCompletedTasks(completedTasks);
        
        // Calculate productivity score (simple formula)
        double productivityScore = (completedTasks * 2.0 + totalCommits * 0.5 + totalPRs * 1.5 + totalResearch * 1.0) / 
                                 Math.max(1, developerSummaries.size());
        teamMetrics.setTeamProductivityScore(Math.round(productivityScore * 10.0) / 10.0);
    }
    
    /**
     * Gets all unique teams from developer summaries
     */
    public static List<String> getUniqueTeams(List<TeamReport> teamReports) {
        return teamReports.stream()
            .map(TeamReport::getTeamName)
            .distinct()
            .sorted()
            .collect(Collectors.toList());
    }
    
    /**
     * Gets summary string for the team report
     */
    public String getSummaryString() {
        return String.format("%s Team: %d developers, %d tasks (%d completed), %d commits, %d PRs, %d research tasks", 
            teamName, 
            teamMetrics.getTotalDevelopers(),
            teamMetrics.getTotalJiraTasks(),
            teamMetrics.getCompletedTasks(),
            teamMetrics.getTotalCommits(),
            teamMetrics.getTotalPullRequests(),
            teamMetrics.getTotalResearchTasks());
    }
}
