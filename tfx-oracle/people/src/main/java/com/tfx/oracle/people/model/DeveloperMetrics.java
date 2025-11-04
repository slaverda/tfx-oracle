package com.tfx.oracle.people.model;

import java.time.LocalDate;

public class DeveloperMetrics {
    
    private Long id;
    private Developer developer;
    private LocalDate metricDate;
    
    // Jira Metrics
    private Integer jiraTasksCompleted;
    private Integer jiraTasksReopened;
    private Double jiraStoryPoints;
    private Double jiraAvgResolutionTime; // in hours
    
    // Bitbucket Metrics
    private Integer commitsCount;
    private Integer pullRequestsCreated;
    private Integer pullRequestsMerged;
    private Integer linesOfCodeAdded;
    private Integer linesOfCodeRemoved;
    
    // SonarQube Metrics
    private Double codeCoverage;
    private Integer bugsIntroduced;
    private Integer codeSmells;
    private Double technicalDebtRatio;
    private Double duplicatedLinesDensity;
    
    // BambooHR Metrics
    private Integer daysPresent;
    private Integer daysRemote;
    private Integer daysVacation;
    private Integer daysSick;
    
    // Calculated Score
    private Double dailyScore;
    
    // Constructors
    public DeveloperMetrics() {}
    
    public DeveloperMetrics(Developer developer, LocalDate metricDate) {
        this.developer = developer;
        this.metricDate = metricDate;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Developer getDeveloper() { return developer; }
    public void setDeveloper(Developer developer) { this.developer = developer; }
    
    public LocalDate getMetricDate() { return metricDate; }
    public void setMetricDate(LocalDate metricDate) { this.metricDate = metricDate; }
    
    public Integer getJiraTasksCompleted() { return jiraTasksCompleted; }
    public void setJiraTasksCompleted(Integer jiraTasksCompleted) { this.jiraTasksCompleted = jiraTasksCompleted; }
    
    public Integer getJiraTasksReopened() { return jiraTasksReopened; }
    public void setJiraTasksReopened(Integer jiraTasksReopened) { this.jiraTasksReopened = jiraTasksReopened; }
    
    public Double getJiraStoryPoints() { return jiraStoryPoints; }
    public void setJiraStoryPoints(Double jiraStoryPoints) { this.jiraStoryPoints = jiraStoryPoints; }
    
    public Double getJiraAvgResolutionTime() { return jiraAvgResolutionTime; }
    public void setJiraAvgResolutionTime(Double jiraAvgResolutionTime) { this.jiraAvgResolutionTime = jiraAvgResolutionTime; }
    
    public Integer getCommitsCount() { return commitsCount; }
    public void setCommitsCount(Integer commitsCount) { this.commitsCount = commitsCount; }
    
    public Integer getPullRequestsCreated() { return pullRequestsCreated; }
    public void setPullRequestsCreated(Integer pullRequestsCreated) { this.pullRequestsCreated = pullRequestsCreated; }
    
    public Integer getPullRequestsMerged() { return pullRequestsMerged; }
    public void setPullRequestsMerged(Integer pullRequestsMerged) { this.pullRequestsMerged = pullRequestsMerged; }
    
    public Integer getLinesOfCodeAdded() { return linesOfCodeAdded; }
    public void setLinesOfCodeAdded(Integer linesOfCodeAdded) { this.linesOfCodeAdded = linesOfCodeAdded; }
    
    public Integer getLinesOfCodeRemoved() { return linesOfCodeRemoved; }
    public void setLinesOfCodeRemoved(Integer linesOfCodeRemoved) { this.linesOfCodeRemoved = linesOfCodeRemoved; }
    
    public Double getCodeCoverage() { return codeCoverage; }
    public void setCodeCoverage(Double codeCoverage) { this.codeCoverage = codeCoverage; }
    
    public Integer getBugsIntroduced() { return bugsIntroduced; }
    public void setBugsIntroduced(Integer bugsIntroduced) { this.bugsIntroduced = bugsIntroduced; }
    
    public Integer getCodeSmells() { return codeSmells; }
    public void setCodeSmells(Integer codeSmells) { this.codeSmells = codeSmells; }
    
    public Double getTechnicalDebtRatio() { return technicalDebtRatio; }
    public void setTechnicalDebtRatio(Double technicalDebtRatio) { this.technicalDebtRatio = technicalDebtRatio; }
    
    public Double getDuplicatedLinesDensity() { return duplicatedLinesDensity; }
    public void setDuplicatedLinesDensity(Double duplicatedLinesDensity) { this.duplicatedLinesDensity = duplicatedLinesDensity; }
    
    public Integer getDaysPresent() { return daysPresent; }
    public void setDaysPresent(Integer daysPresent) { this.daysPresent = daysPresent; }
    
    public Integer getDaysRemote() { return daysRemote; }
    public void setDaysRemote(Integer daysRemote) { this.daysRemote = daysRemote; }
    
    public Integer getDaysVacation() { return daysVacation; }
    public void setDaysVacation(Integer daysVacation) { this.daysVacation = daysVacation; }
    
    public Integer getDaysSick() { return daysSick; }
    public void setDaysSick(Integer daysSick) { this.daysSick = daysSick; }
    
    public Double getDailyScore() { return dailyScore; }
    public void setDailyScore(Double dailyScore) { this.dailyScore = dailyScore; }
}
