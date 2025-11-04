package com.tfx.oracle.people.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Model representing a Pull Request for reporting purposes
 */
public class PullRequest {
    private String id;
    private String title;
    private String description;
    private String status; // OPEN, MERGED, DECLINED, SUPERSEDED
    private String authorEmail;
    private String authorName;
    private LocalDateTime created;
    private LocalDateTime updated;
    private LocalDateTime merged;
    private String repositoryName;
    private String repositoryUrl;
    private String sourceBranch;
    private String targetBranch;
    private List<String> reviewerEmails;
    private List<String> reviewerNames;
    private List<String> jiraTicketKeys;
    private List<GitCommit> commits;
    private int linesAdded;
    private int linesDeleted;
    private int filesChanged;
    private int commitsCount;
    private boolean hasConflicts;
    private String url;
    
    // Constructors
    public PullRequest() {}
    
    public PullRequest(String id, String title, String status, String authorEmail) {
        this.id = id;
        this.title = title;
        this.status = status;
        this.authorEmail = authorEmail;
    }
    
    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public String getAuthorEmail() { return authorEmail; }
    public void setAuthorEmail(String authorEmail) { this.authorEmail = authorEmail; }
    
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    
    public LocalDateTime getCreated() { return created; }
    public void setCreated(LocalDateTime created) { this.created = created; }
    
    public LocalDateTime getUpdated() { return updated; }
    public void setUpdated(LocalDateTime updated) { this.updated = updated; }
    
    public LocalDateTime getMerged() { return merged; }
    public void setMerged(LocalDateTime merged) { this.merged = merged; }
    
    public String getRepositoryName() { return repositoryName; }
    public void setRepositoryName(String repositoryName) { this.repositoryName = repositoryName; }
    
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }
    
    public String getSourceBranch() { return sourceBranch; }
    public void setSourceBranch(String sourceBranch) { this.sourceBranch = sourceBranch; }
    
    public String getTargetBranch() { return targetBranch; }
    public void setTargetBranch(String targetBranch) { this.targetBranch = targetBranch; }
    
    public List<String> getReviewerEmails() { return reviewerEmails; }
    public void setReviewerEmails(List<String> reviewerEmails) { this.reviewerEmails = reviewerEmails; }
    
    public List<String> getReviewerNames() { return reviewerNames; }
    public void setReviewerNames(List<String> reviewerNames) { this.reviewerNames = reviewerNames; }
    
    // Convenience method for BitbucketIntegrationService compatibility
    public List<String> getReviewers() { return reviewerEmails; }
    public void setReviewers(List<String> reviewers) { this.reviewerEmails = reviewers; }
    
    public List<String> getJiraTicketKeys() { return jiraTicketKeys; }
    public void setJiraTicketKeys(List<String> jiraTicketKeys) { this.jiraTicketKeys = jiraTicketKeys; }
    
    public List<GitCommit> getCommits() { return commits; }
    public void setCommits(List<GitCommit> commits) { this.commits = commits; }
    
    public int getLinesAdded() { return linesAdded; }
    public void setLinesAdded(int linesAdded) { this.linesAdded = linesAdded; }
    
    public int getLinesDeleted() { return linesDeleted; }
    public void setLinesDeleted(int linesDeleted) { this.linesDeleted = linesDeleted; }
    
    public int getFilesChanged() { return filesChanged; }
    public void setFilesChanged(int filesChanged) { this.filesChanged = filesChanged; }
    
    public int getCommitsCount() { return commitsCount; }
    public void setCommitsCount(int commitsCount) { this.commitsCount = commitsCount; }
    
    public boolean isHasConflicts() { return hasConflicts; }
    public void setHasConflicts(boolean hasConflicts) { this.hasConflicts = hasConflicts; }
    
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    
    // Utility methods
    public boolean isOpen() {
        return "OPEN".equalsIgnoreCase(status);
    }
    
    public boolean isMerged() {
        return "MERGED".equalsIgnoreCase(status);
    }
    
    public boolean isDeclined() {
        return "DECLINED".equalsIgnoreCase(status);
    }
    
    public int getTotalLinesChanged() {
        return linesAdded + linesDeleted;
    }
    
    public boolean hasJiraTickets() {
        return jiraTicketKeys != null && !jiraTicketKeys.isEmpty();
    }
    
    public String getFirstJiraTicket() {
        return hasJiraTickets() ? jiraTicketKeys.get(0) : null;
    }
    
    public boolean hasReviewers() {
        return reviewerEmails != null && !reviewerEmails.isEmpty();
    }
    
    @Override
    public String toString() {
        return String.format("PR#%s: %s [%s]", id, title, status);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PullRequest that = (PullRequest) obj;
        return id != null ? id.equals(that.id) : that.id == null;
    }
    
    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}
