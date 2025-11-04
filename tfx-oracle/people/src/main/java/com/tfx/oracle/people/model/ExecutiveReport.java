package com.tfx.oracle.people.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Executive Report focused on project-based organizational updates
 * Matches the structure shown in the example report with business systems and project sections
 */
public class ExecutiveReport {
    private LocalDate reportDate;
    private LocalDate startDate;
    private LocalDate endDate;
    private String reportTitle;
    private TeamOverview teamOverview;
    private List<BusinessSystem> businessSystems;
    private List<ProjectSection> projectSections;
    private ExecutiveSummary executiveSummary;
    
    public ExecutiveReport() {
        this.businessSystems = new ArrayList<>();
        this.projectSections = new ArrayList<>();
        this.reportDate = LocalDate.now();
    }
    
    public ExecutiveReport(LocalDate startDate, LocalDate endDate, String title) {
        this();
        this.startDate = startDate;
        this.endDate = endDate;
        this.reportTitle = title;
    }
    
    /**
     * Team Overview section showing team members and business systems
     */
    public static class TeamOverview {
        private String teamName;
        private List<String> teamMembers;
        private List<String> businessSystemNames;
        private String reportPeriod;
        
        public TeamOverview() {
            this.teamMembers = new ArrayList<>();
            this.businessSystemNames = new ArrayList<>();
        }
        
        // Getters and setters
        public String getTeamName() { return teamName; }
        public void setTeamName(String teamName) { this.teamName = teamName; }
        
        public List<String> getTeamMembers() { return teamMembers; }
        public void setTeamMembers(List<String> teamMembers) { this.teamMembers = teamMembers; }
        
        public List<String> getBusinessSystemNames() { return businessSystemNames; }
        public void setBusinessSystemNames(List<String> businessSystemNames) { this.businessSystemNames = businessSystemNames; }
        
        public String getReportPeriod() { return reportPeriod; }
        public void setReportPeriod(String reportPeriod) { this.reportPeriod = reportPeriod; }
        
        public void addTeamMember(String memberName) {
            this.teamMembers.add(memberName);
        }
        
        public void addBusinessSystem(String systemName) {
            this.businessSystemNames.add(systemName);
        }
    }
    
    /**
     * Business System representation (e.g., Salesforce Think Markets, Marketing Cloud)
     */
    public static class BusinessSystem {
        private String name;
        private String description;
        private String status;
        private LocalDate lastUpdated;
        private List<String> relatedProjects;
        
        public BusinessSystem() {
            this.relatedProjects = new ArrayList<>();
        }
        
        public BusinessSystem(String name, String description) {
            this();
            this.name = name;
            this.description = description;
        }
        
        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public LocalDate getLastUpdated() { return lastUpdated; }
        public void setLastUpdated(LocalDate lastUpdated) { this.lastUpdated = lastUpdated; }
        
        public List<String> getRelatedProjects() { return relatedProjects; }
        public void setRelatedProjects(List<String> relatedProjects) { this.relatedProjects = relatedProjects; }
        
        public void addRelatedProject(String projectName) {
            this.relatedProjects.add(projectName);
        }
    }
    
    /**
     * Project Section (e.g., Salesforce, Marketing Cloud, Brokeree, TFBO/Cportal)
     */
    public static class ProjectSection {
        private String projectName;
        private String projectDescription;
        private String timeline;
        private String roadmapLink;
        private String boardLink;
        private List<SprintTask> sprintTasks;
        private List<LifecycleUpdate> lifecycleUpdates;
        private List<Bug> bugs;
        private List<TechnicalAnalysis> technicalAnalyses;
        private List<Release> releases;
        
        public ProjectSection() {
            this.sprintTasks = new ArrayList<>();
            this.lifecycleUpdates = new ArrayList<>();
            this.bugs = new ArrayList<>();
            this.technicalAnalyses = new ArrayList<>();
            this.releases = new ArrayList<>();
        }
        
        public ProjectSection(String projectName, String description) {
            this();
            this.projectName = projectName;
            this.projectDescription = description;
        }
        
        // Getters and setters
        public String getProjectName() { return projectName; }
        public void setProjectName(String projectName) { this.projectName = projectName; }
        
        public String getProjectDescription() { return projectDescription; }
        public void setProjectDescription(String projectDescription) { this.projectDescription = projectDescription; }
        
        public String getTimeline() { return timeline; }
        public void setTimeline(String timeline) { this.timeline = timeline; }
        
        public String getRoadmapLink() { return roadmapLink; }
        public void setRoadmapLink(String roadmapLink) { this.roadmapLink = roadmapLink; }
        
        public String getBoardLink() { return boardLink; }
        public void setBoardLink(String boardLink) { this.boardLink = boardLink; }
        
        public List<SprintTask> getSprintTasks() { return sprintTasks; }
        public void setSprintTasks(List<SprintTask> sprintTasks) { this.sprintTasks = sprintTasks; }
        
        public List<LifecycleUpdate> getLifecycleUpdates() { return lifecycleUpdates; }
        public void setLifecycleUpdates(List<LifecycleUpdate> lifecycleUpdates) { this.lifecycleUpdates = lifecycleUpdates; }
        
        public List<Bug> getBugs() { return bugs; }
        public void setBugs(List<Bug> bugs) { this.bugs = bugs; }
        
        public List<TechnicalAnalysis> getTechnicalAnalyses() { return technicalAnalyses; }
        public void setTechnicalAnalyses(List<TechnicalAnalysis> technicalAnalyses) { this.technicalAnalyses = technicalAnalyses; }
        
        public List<Release> getReleases() { return releases; }
        public void setReleases(List<Release> releases) { this.releases = releases; }
        
        public void addSprintTask(SprintTask task) { this.sprintTasks.add(task); }
        public void addLifecycleUpdate(LifecycleUpdate update) { this.lifecycleUpdates.add(update); }
        public void addBug(Bug bug) { this.bugs.add(bug); }
        public void addTechnicalAnalysis(TechnicalAnalysis analysis) { this.technicalAnalyses.add(analysis); }
        public void addRelease(Release release) { this.releases.add(release); }
    }
    
    /**
     * Sprint Task within a project (matches "Sprint tasks this week" section)
     */
    public static class SprintTask {
        private String label; // e.g., "Loyalty", "Chill Piper Meeting Scheduler"
        private String subProject; // e.g., "TP - ThinkRewards for MTS"
        private String featuresProjects; // e.g., "Accounts, Rewards for Trading"
        private String jiraEpic; // e.g., "TFSAL-1170"
        private String jiraEpicLink;
        private String status; // e.g., "90%", "100%"
        private String statusType; // e.g., "In Progress", "Done"
        private LocalDate releaseDate;
        private String comment;
        private String responsible; // e.g., "Dimitar Dimitrov, Maria Azgaldyan"
        
        public SprintTask() {}
        
        public SprintTask(String label, String jiraEpic, String status, String responsible) {
            this.label = label;
            this.jiraEpic = jiraEpic;
            this.status = status;
            this.responsible = responsible;
        }
        
        // Getters and setters
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        
        public String getSubProject() { return subProject; }
        public void setSubProject(String subProject) { this.subProject = subProject; }
        
        public String getFeaturesProjects() { return featuresProjects; }
        public void setFeaturesProjects(String featuresProjects) { this.featuresProjects = featuresProjects; }
        
        public String getJiraEpic() { return jiraEpic; }
        public void setJiraEpic(String jiraEpic) { 
            this.jiraEpic = jiraEpic;
            // Auto-generate link
            if (jiraEpic != null && !jiraEpic.isEmpty()) {
                this.jiraEpicLink = "https://thinkmarkets.atlassian.net/browse/" + jiraEpic;
            }
        }
        
        public String getJiraEpicLink() { return jiraEpicLink; }
        public void setJiraEpicLink(String jiraEpicLink) { this.jiraEpicLink = jiraEpicLink; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getStatusType() { return statusType; }
        public void setStatusType(String statusType) { this.statusType = statusType; }
        
        public LocalDate getReleaseDate() { return releaseDate; }
        public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = releaseDate; }
        
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        
        public String getResponsible() { return responsible; }
        public void setResponsible(String responsible) { this.responsible = responsible; }
    }
    
    /**
     * Lifecycle Update (matches "Lifecycle updates - Ongoing Tasks" section)
     */
    public static class LifecycleUpdate {
        private String featuresProjects;
        private String jira;
        private String jiraLink;
        private String status;
        private String release;
        private String comment;
        private String responsible;
        
        public LifecycleUpdate() {}
        
        public LifecycleUpdate(String featuresProjects, String jira, String status, String responsible) {
            this.featuresProjects = featuresProjects;
            this.jira = jira;
            this.status = status;
            this.responsible = responsible;
            // Auto-generate link
            if (jira != null && !jira.isEmpty()) {
                this.jiraLink = "https://thinkmarkets.atlassian.net/browse/" + jira;
            }
        }
        
        // Getters and setters
        public String getFeaturesProjects() { return featuresProjects; }
        public void setFeaturesProjects(String featuresProjects) { this.featuresProjects = featuresProjects; }
        
        public String getJira() { return jira; }
        public void setJira(String jira) { 
            this.jira = jira;
            if (jira != null && !jira.isEmpty()) {
                this.jiraLink = "https://thinkmarkets.atlassian.net/browse/" + jira;
            }
        }
        
        public String getJiraLink() { return jiraLink; }
        public void setJiraLink(String jiraLink) { this.jiraLink = jiraLink; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getRelease() { return release; }
        public void setRelease(String release) { this.release = release; }
        
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        
        public String getResponsible() { return responsible; }
        public void setResponsible(String responsible) { this.responsible = responsible; }
    }
    
    /**
     * Bug representation (matches "Bugs" section)
     */
    public static class Bug {
        private String featuresProjects;
        private String jira;
        private String jiraLink;
        private String status;
        private String comment;
        private String responsible;
        
        public Bug() {}
        
        public Bug(String featuresProjects, String jira, String status, String responsible) {
            this.featuresProjects = featuresProjects;
            this.jira = jira;
            this.status = status;
            this.responsible = responsible;
            if (jira != null && !jira.isEmpty()) {
                this.jiraLink = "https://thinkmarkets.atlassian.net/browse/" + jira;
            }
        }
        
        // Getters and setters
        public String getFeaturesProjects() { return featuresProjects; }
        public void setFeaturesProjects(String featuresProjects) { this.featuresProjects = featuresProjects; }
        
        public String getJira() { return jira; }
        public void setJira(String jira) { 
            this.jira = jira;
            if (jira != null && !jira.isEmpty()) {
                this.jiraLink = "https://thinkmarkets.atlassian.net/browse/" + jira;
            }
        }
        
        public String getJiraLink() { return jiraLink; }
        public void setJiraLink(String jiraLink) { this.jiraLink = jiraLink; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        
        public String getResponsible() { return responsible; }
        public void setResponsible(String responsible) { this.responsible = responsible; }
    }
    
    /**
     * Technical Analysis (matches individual technical analysis sections)
     */
    public static class TechnicalAnalysis {
        private String projectName; // e.g., "Brokeree", "TFBO/Cportal"
        private String analystName; // e.g., "Technical Analyses Valeri Lazarov"
        private List<AnalysisTask> tasks;
        
        public TechnicalAnalysis() {
            this.tasks = new ArrayList<>();
        }
        
        public TechnicalAnalysis(String projectName, String analystName) {
            this();
            this.projectName = projectName;
            this.analystName = analystName;
        }
        
        // Getters and setters
        public String getProjectName() { return projectName; }
        public void setProjectName(String projectName) { this.projectName = projectName; }
        
        public String getAnalystName() { return analystName; }
        public void setAnalystName(String analystName) { this.analystName = analystName; }
        
        public List<AnalysisTask> getTasks() { return tasks; }
        public void setTasks(List<AnalysisTask> tasks) { this.tasks = tasks; }
        
        public void addTask(AnalysisTask task) { this.tasks.add(task); }
        
        /**
         * Individual analysis task within technical analysis
         */
        public static class AnalysisTask {
            private String featuresProjects;
            private String jira;
            private String jiraLink;
            private String status;
            private String comment;
            
            public AnalysisTask() {}
            
            public AnalysisTask(String featuresProjects, String jira, String status, String comment) {
                this.featuresProjects = featuresProjects;
                this.jira = jira;
                this.status = status;
                this.comment = comment;
                if (jira != null && !jira.isEmpty()) {
                    this.jiraLink = "https://thinkmarkets.atlassian.net/browse/" + jira;
                }
            }
            
            // Getters and setters
            public String getFeaturesProjects() { return featuresProjects; }
            public void setFeaturesProjects(String featuresProjects) { this.featuresProjects = featuresProjects; }
            
            public String getJira() { return jira; }
            public void setJira(String jira) { 
                this.jira = jira;
                if (jira != null && !jira.isEmpty()) {
                    this.jiraLink = "https://thinkmarkets.atlassian.net/browse/" + jira;
                }
            }
            
            public String getJiraLink() { return jiraLink; }
            public void setJiraLink(String jiraLink) { this.jiraLink = jiraLink; }
            
            public String getStatus() { return status; }
            public void setStatus(String status) { this.status = status; }
            
            public String getComment() { return comment; }
            public void setComment(String comment) { this.comment = comment; }
        }
    }
    
    /**
     * Release information
     */
    public static class Release {
        private String name;
        private LocalDate releaseDate;
        private String link;
        private String status;
        
        public Release() {}
        
        public Release(String name, LocalDate releaseDate, String link) {
            this.name = name;
            this.releaseDate = releaseDate;
            this.link = link;
        }
        
        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public LocalDate getReleaseDate() { return releaseDate; }
        public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = releaseDate; }
        
        public String getLink() { return link; }
        public void setLink(String link) { this.link = link; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
    
    /**
     * Executive Summary with high-level metrics
     */
    public static class ExecutiveSummary {
        private int totalProjects;
        private int activeProjects;
        private int completedProjects;
        private int totalSprintTasks;
        private int completedSprintTasks;
        private int totalBugs;
        private int resolvedBugs;
        private int totalTechnicalAnalyses;
        private List<String> keyAccomplishments;
        private List<String> upcomingMilestones;
        private List<String> risks;
        
        public ExecutiveSummary() {
            this.keyAccomplishments = new ArrayList<>();
            this.upcomingMilestones = new ArrayList<>();
            this.risks = new ArrayList<>();
        }
        
        // Getters and setters
        public int getTotalProjects() { return totalProjects; }
        public void setTotalProjects(int totalProjects) { this.totalProjects = totalProjects; }
        
        public int getActiveProjects() { return activeProjects; }
        public void setActiveProjects(int activeProjects) { this.activeProjects = activeProjects; }
        
        public int getCompletedProjects() { return completedProjects; }
        public void setCompletedProjects(int completedProjects) { this.completedProjects = completedProjects; }
        
        public int getTotalSprintTasks() { return totalSprintTasks; }
        public void setTotalSprintTasks(int totalSprintTasks) { this.totalSprintTasks = totalSprintTasks; }
        
        public int getCompletedSprintTasks() { return completedSprintTasks; }
        public void setCompletedSprintTasks(int completedSprintTasks) { this.completedSprintTasks = completedSprintTasks; }
        
        public int getTotalBugs() { return totalBugs; }
        public void setTotalBugs(int totalBugs) { this.totalBugs = totalBugs; }
        
        public int getResolvedBugs() { return resolvedBugs; }
        public void setResolvedBugs(int resolvedBugs) { this.resolvedBugs = resolvedBugs; }
        
        public int getTotalTechnicalAnalyses() { return totalTechnicalAnalyses; }
        public void setTotalTechnicalAnalyses(int totalTechnicalAnalyses) { this.totalTechnicalAnalyses = totalTechnicalAnalyses; }
        
        public List<String> getKeyAccomplishments() { return keyAccomplishments; }
        public void setKeyAccomplishments(List<String> keyAccomplishments) { this.keyAccomplishments = keyAccomplishments; }
        
        public List<String> getUpcomingMilestones() { return upcomingMilestones; }
        public void setUpcomingMilestones(List<String> upcomingMilestones) { this.upcomingMilestones = upcomingMilestones; }
        
        public List<String> getRisks() { return risks; }
        public void setRisks(List<String> risks) { this.risks = risks; }
        
        public void addKeyAccomplishment(String accomplishment) { this.keyAccomplishments.add(accomplishment); }
        public void addUpcomingMilestone(String milestone) { this.upcomingMilestones.add(milestone); }
        public void addRisk(String risk) { this.risks.add(risk); }
        
        public double getProjectCompletionRate() {
            return totalProjects > 0 ? (completedProjects * 100.0 / totalProjects) : 0.0;
        }
        
        public double getSprintTaskCompletionRate() {
            return totalSprintTasks > 0 ? (completedSprintTasks * 100.0 / totalSprintTasks) : 0.0;
        }
        
        public double getBugResolutionRate() {
            return totalBugs > 0 ? (resolvedBugs * 100.0 / totalBugs) : 0.0;
        }
    }
    
    // Main class getters and setters
    public LocalDate getReportDate() { return reportDate; }
    public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }
    
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public String getReportTitle() { return reportTitle; }
    public void setReportTitle(String reportTitle) { this.reportTitle = reportTitle; }
    
    public TeamOverview getTeamOverview() { return teamOverview; }
    public void setTeamOverview(TeamOverview teamOverview) { this.teamOverview = teamOverview; }
    
    public List<BusinessSystem> getBusinessSystems() { return businessSystems; }
    public void setBusinessSystems(List<BusinessSystem> businessSystems) { this.businessSystems = businessSystems; }
    
    public List<ProjectSection> getProjectSections() { return projectSections; }
    public void setProjectSections(List<ProjectSection> projectSections) { this.projectSections = projectSections; }
    
    public ExecutiveSummary getExecutiveSummary() { return executiveSummary; }
    public void setExecutiveSummary(ExecutiveSummary executiveSummary) { this.executiveSummary = executiveSummary; }
    
    public void addBusinessSystem(BusinessSystem businessSystem) { this.businessSystems.add(businessSystem); }
    public void addProjectSection(ProjectSection projectSection) { this.projectSections.add(projectSection); }
    
    /**
     * Gets a project section by name, creating it if it doesn't exist
     */
    public ProjectSection getOrCreateProjectSection(String projectName) {
        return projectSections.stream()
            .filter(ps -> projectName.equals(ps.getProjectName()))
            .findFirst()
            .orElseGet(() -> {
                ProjectSection newSection = new ProjectSection(projectName, "");
                projectSections.add(newSection);
                return newSection;
            });
    }
}
