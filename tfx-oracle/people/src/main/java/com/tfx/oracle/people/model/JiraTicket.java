package com.tfx.oracle.people.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Model representing a Jira ticket/issue for reporting purposes
 */
public class JiraTicket {
    private String key;
    private String summary;
    private String description;
    private String status;
    private String priority;
    private String issueType;
    private String assigneeEmail;
    private String assigneeName;
    private String reporterEmail;
    private String reporterName;
    private LocalDateTime created;
    private LocalDateTime updated;
    private LocalDateTime resolved;
    private String projectKey;
    private String projectName;
    private Double timeSpentHours;
    private Double timeEstimateHours;
    private List<String> labels;
    private List<String> components;
    private String epicKey;
    private String sprintName;
    private Integer storyPoints;
    
    // QA Testing information from status transition history
    private String qaTesterId;          // Email of QA tester who tested this ticket
    private String qaTesterName;        // Display name of QA tester
    private String testingStatus;       // The testing status during which QA testing occurred
    private LocalDateTime testingDate;  // When the ticket entered testing status
    
    // Development information
    private int commitCount = 0;        // Number of commits associated with this ticket
    private int pullRequestCount = 0;   // Number of pull requests associated with this ticket
    private int branchCount = 0;        // Number of branches associated with this ticket
    
    // Jira link information
    private String jiraBaseUrl;         // Base URL for generating Jira links
    
    // Constructors
    public JiraTicket() {}
    
    public JiraTicket(String key, String summary, String status, String assigneeEmail) {
        this.key = key;
        this.summary = summary;
        this.status = status;
        this.assigneeEmail = assigneeEmail;
    }
    
    // Getters and Setters
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    
    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }
    
    public String getAssigneeEmail() { return assigneeEmail; }
    public void setAssigneeEmail(String assigneeEmail) { this.assigneeEmail = assigneeEmail; }
    
    public String getAssigneeName() { return assigneeName; }
    public void setAssigneeName(String assigneeName) { this.assigneeName = assigneeName; }
    
    public String getReporterEmail() { return reporterEmail; }
    public void setReporterEmail(String reporterEmail) { this.reporterEmail = reporterEmail; }
    
    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }
    
    public LocalDateTime getCreated() { return created; }
    public void setCreated(LocalDateTime created) { this.created = created; }
    
    public LocalDateTime getUpdated() { return updated; }
    public void setUpdated(LocalDateTime updated) { this.updated = updated; }
    
    public LocalDateTime getResolved() { return resolved; }
    public void setResolved(LocalDateTime resolved) { this.resolved = resolved; }
    
    public String getProjectKey() { return projectKey; }
    public void setProjectKey(String projectKey) { this.projectKey = projectKey; }
    
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    
    public Double getTimeSpentHours() { return timeSpentHours; }
    public void setTimeSpentHours(Double timeSpentHours) { this.timeSpentHours = timeSpentHours; }
    
    public Double getTimeEstimateHours() { return timeEstimateHours; }
    public void setTimeEstimateHours(Double timeEstimateHours) { this.timeEstimateHours = timeEstimateHours; }
    
    public List<String> getLabels() { return labels; }
    public void setLabels(List<String> labels) { this.labels = labels; }
    
    public List<String> getComponents() { return components; }
    public void setComponents(List<String> components) { this.components = components; }
    
    public String getEpicKey() { return epicKey; }
    public void setEpicKey(String epicKey) { this.epicKey = epicKey; }
    
    public String getSprintName() { return sprintName; }
    public void setSprintName(String sprintName) { this.sprintName = sprintName; }
    
    public Integer getStoryPoints() { return storyPoints; }
    public void setStoryPoints(Integer storyPoints) { this.storyPoints = storyPoints; }
    
    // Utility methods
    public boolean isResolved() {
        return resolved != null;
    }
    
    public boolean isInProgress() {
        return "In Progress".equalsIgnoreCase(status) || "In Development".equalsIgnoreCase(status);
    }
    
    public boolean isDone() {
        return "Done".equalsIgnoreCase(status) || "Closed".equalsIgnoreCase(status) || "Resolved".equalsIgnoreCase(status);
    }
    
    @Override
    public String toString() {
        return String.format("%s: %s [%s]", key, summary, status);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        JiraTicket that = (JiraTicket) obj;
        return key != null ? key.equals(that.key) : that.key == null;
    }
    
    @Override
    public int hashCode() {
        return key != null ? key.hashCode() : 0;
    }
    
    // QA Testing getters and setters
    public String getQaTesterId() { return qaTesterId; }
    public void setQaTesterId(String qaTesterId) { this.qaTesterId = qaTesterId; }
    
    public String getQaTesterName() { return qaTesterName; }
    public void setQaTesterName(String qaTesterName) { this.qaTesterName = qaTesterName; }
    
    public String getTestingStatus() { return testingStatus; }
    public void setTestingStatus(String testingStatus) { this.testingStatus = testingStatus; }
    
    public LocalDateTime getTestingDate() { return testingDate; }
    public void setTestingDate(LocalDateTime testingDate) { this.testingDate = testingDate; }
    
    public String getJiraBaseUrl() { return jiraBaseUrl; }
    public void setJiraBaseUrl(String jiraBaseUrl) { this.jiraBaseUrl = jiraBaseUrl; }
    
    /**
     * Check if this ticket was tested by QA
     */
    public boolean wasTestedByQa() {
        return qaTesterId != null && !qaTesterId.trim().isEmpty();
    }
    
    /**
     * Get display text for QA testing information with testing status
     */
    public String getQaTestingInfo() {
        if (wasTestedByQa()) {
            String testerName = qaTesterName != null ? qaTesterName : qaTesterId;
            String status = testingStatus != null ? testingStatus : "Testing";
            return String.format("%s - %s", testerName, status);
        }
        return "Not Tested";
    }
    
    /**
     * Generate valid Jira link for this ticket using the configured Jira base URL
     */
    public String getJiraLink() {
        if (key != null && jiraBaseUrl != null) {
            // Clean base URL and generate proper browse link
            String cleanBaseUrl = jiraBaseUrl.replaceAll("/+$", "").replace("/jira", "");
            return String.format("%s/browse/%s", cleanBaseUrl, key);
        }
        return String.format("https://thinkmarkets.atlassian.net/browse/%s", key != null ? key : "UNKNOWN");
    }
    
    // Development information getters and setters
    public int getCommitCount() { return commitCount; }
    public void setCommitCount(int commitCount) { this.commitCount = commitCount; }
    
    public int getPullRequestCount() { return pullRequestCount; }
    public void setPullRequestCount(int pullRequestCount) { this.pullRequestCount = pullRequestCount; }
    
    public int getBranchCount() { return branchCount; }
    public void setBranchCount(int branchCount) { this.branchCount = branchCount; }
}
