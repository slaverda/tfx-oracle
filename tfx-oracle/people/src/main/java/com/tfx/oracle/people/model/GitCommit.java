package com.tfx.oracle.people.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Model representing a Git commit for reporting purposes
 */
public class GitCommit {
    private String hash;
    private String shortHash;
    private String message;
    private String authorEmail;
    private String authorName;
    private LocalDateTime commitDate;
    private String repositoryName;
    private String repositoryUrl;
    private String branchName;
    private List<String> jiraTicketKeys;
    private int linesAdded;
    private int linesDeleted;
    private int filesChanged;
    private List<String> changedFiles;
    
    // Constructors
    public GitCommit() {}
    
    public GitCommit(String hash, String message, String authorEmail, LocalDateTime commitDate) {
        this.hash = hash;
        this.message = message;
        this.authorEmail = authorEmail;
        this.commitDate = commitDate;
        this.shortHash = hash != null && hash.length() >= 7 ? hash.substring(0, 7) : hash;
    }
    
    // Getters and Setters
    public String getHash() { return hash; }
    public void setHash(String hash) { 
        this.hash = hash;
        this.shortHash = hash != null && hash.length() >= 7 ? hash.substring(0, 7) : hash;
    }
    
    public String getShortHash() { return shortHash; }
    public void setShortHash(String shortHash) { this.shortHash = shortHash; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public String getAuthorEmail() { return authorEmail; }
    public void setAuthorEmail(String authorEmail) { this.authorEmail = authorEmail; }
    
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    
    public LocalDateTime getCommitDate() { return commitDate; }
    public void setCommitDate(LocalDateTime commitDate) { this.commitDate = commitDate; }
    
    public String getRepositoryName() { return repositoryName; }
    public void setRepositoryName(String repositoryName) { this.repositoryName = repositoryName; }
    
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }
    
    public String getBranchName() { return branchName; }
    public void setBranchName(String branchName) { this.branchName = branchName; }
    
    // Convenience methods for BitbucketIntegrationService compatibility
    public String getCommitHash() { return hash; }
    public void setCommitHash(String commitHash) { setHash(commitHash); }
    
    public String getBranch() { return branchName; }
    public void setBranch(String branch) { this.branchName = branch; }
    
    private String url;
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    
    public List<String> getJiraTicketKeys() { return jiraTicketKeys; }
    public void setJiraTicketKeys(List<String> jiraTicketKeys) { this.jiraTicketKeys = jiraTicketKeys; }
    
    public int getLinesAdded() { return linesAdded; }
    public void setLinesAdded(int linesAdded) { this.linesAdded = linesAdded; }
    
    public int getLinesDeleted() { return linesDeleted; }
    public void setLinesDeleted(int linesDeleted) { this.linesDeleted = linesDeleted; }
    
    public int getFilesChanged() { return filesChanged; }
    public void setFilesChanged(int filesChanged) { this.filesChanged = filesChanged; }
    
    public List<String> getChangedFiles() { return changedFiles; }
    public void setChangedFiles(List<String> changedFiles) { this.changedFiles = changedFiles; }
    
    // Utility methods
    public int getTotalLinesChanged() {
        return linesAdded + linesDeleted;
    }
    
    public boolean hasJiraTickets() {
        return jiraTicketKeys != null && !jiraTicketKeys.isEmpty();
    }
    
    public String getFirstJiraTicket() {
        return hasJiraTickets() ? jiraTicketKeys.get(0) : null;
    }
    
    @Override
    public String toString() {
        return String.format("%s: %s", shortHash, message);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        GitCommit that = (GitCommit) obj;
        return hash != null ? hash.equals(that.hash) : that.hash == null;
    }
    
    @Override
    public int hashCode() {
        return hash != null ? hash.hashCode() : 0;
    }
}
