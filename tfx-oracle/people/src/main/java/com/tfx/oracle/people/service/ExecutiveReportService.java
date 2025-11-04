package com.tfx.oracle.people.service;

import com.tfx.oracle.people.model.*;
import com.tfx.oracle.people.model.ExecutiveReport.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for generating executive reports focused on project-based organizational updates
 * Transforms developer-centric data into project-centric executive summaries
 */
public class ExecutiveReportService {
    private static final Logger logger = LoggerFactory.getLogger(ExecutiveReportService.class);
    
    private final JiraIntegrationService jiraIntegrationService;
    private PeopleMetricsService peopleMetricsService;
    
    // Dynamic team mapping - will be created from actual BambooHR teams
    // No hardcoded project mappings - we'll use actual team data from BambooHR
    
    public ExecutiveReportService() {
        this.jiraIntegrationService = new JiraIntegrationService();
    }
    
    public void setPeopleMetricsService(PeopleMetricsService peopleMetricsService) {
        this.peopleMetricsService = peopleMetricsService;
        logger.debug("PeopleMetricsService injected into ExecutiveReportService");
    }
    
    /**
     * Generates executive report for the specified date range
     */
    public ExecutiveReport generateExecutiveReport(LocalDate startDate, LocalDate endDate) {
        logger.info("=== GENERATING EXECUTIVE REPORT ===");
        logger.info("Date Range: {} to {}", startDate, endDate);
        
        if (peopleMetricsService == null) {
            logger.error("PeopleMetricsService not injected! Cannot generate executive report.");
            return new ExecutiveReport(startDate, endDate, "Executive Report - Service Error");
        }
        
        ExecutiveReport report = new ExecutiveReport(startDate, endDate, "Executive Project Report");
        
        try {
            // Get all developers for team overview
            List<Developer> developers = peopleMetricsService.getAllDevelopers();
            
            // Create team overview
            TeamOverview teamOverview = createTeamOverview(developers, startDate, endDate);
            report.setTeamOverview(teamOverview);
            
            // Create business systems based on actual teams
            List<BusinessSystem> businessSystems = createBusinessSystems(developers);
            report.setBusinessSystems(businessSystems);
            
            // Generate project sections by analyzing Jira data
            List<ProjectSection> projectSections = generateProjectSections(developers, startDate, endDate);
            report.setProjectSections(projectSections);
            
            // Generate executive summary
            ExecutiveSummary summary = generateExecutiveSummary(projectSections);
            report.setExecutiveSummary(summary);
            
            logger.info("=== EXECUTIVE REPORT COMPLETE ===");
            logger.info("Generated report with {} project sections and {} business systems", 
                       projectSections.size(), businessSystems.size());
            
        } catch (Exception e) {
            logger.error("Failed to generate executive report", e);
            // Return minimal report with error info
            report.setReportTitle("Executive Report - Generation Error: " + e.getMessage());
        }
        
        return report;
    }
    
    private TeamOverview createTeamOverview(List<Developer> developers, LocalDate startDate, LocalDate endDate) {
        TeamOverview overview = new TeamOverview();
        overview.setTeamName("Development Teams");
        overview.setReportPeriod(startDate + " to " + endDate);
        
        // Add team members (excluding QA for executive focus)
        developers.stream()
            .filter(dev -> !isQaTeamMember(dev))
            .map(Developer::getName)
            .sorted()
            .forEach(overview::addTeamMember);
        
        // Add business systems based on actual teams from BambooHR
        Set<String> teamNames = developers.stream()
            .filter(dev -> !isQaTeamMember(dev))
            .map(Developer::getTeamName)
            .filter(teamName -> teamName != null && !teamName.trim().isEmpty())
            .collect(Collectors.toSet());
        
        for (String teamName : teamNames) {
            overview.addBusinessSystem(teamName + " Team");
        }
        
        return overview;
    }
    
    private List<BusinessSystem> createBusinessSystems(List<Developer> developers) {
        List<BusinessSystem> systems = new ArrayList<>();
        
        // Create business systems based on actual BambooHR teams
        Set<String> teamNames = developers.stream()
            .filter(dev -> !isQaTeamMember(dev))
            .map(Developer::getTeamName)
            .filter(teamName -> teamName != null && !teamName.trim().isEmpty())
            .collect(Collectors.toSet());
        
        for (String teamName : teamNames) {
            BusinessSystem system = new BusinessSystem(teamName + " Team", "Development team working on various projects");
            system.setStatus("Active Development");
            system.setLastUpdated(LocalDate.now());
            systems.add(system);
        }
        
        return systems;
    }
    
    private List<ProjectSection> generateProjectSections(List<Developer> developers, LocalDate startDate, LocalDate endDate) {
        Map<String, ProjectSection> projectSectionMap = new HashMap<>();
        Set<String> projectKeys = new HashSet<>();
        
        logger.info("Generating EPIC-BASED project sections for {} developers from {} to {}", 
                   developers.size(), startDate, endDate);
        
        // First pass: collect all completed tickets and extract unique project keys
        List<JiraTicket> allTickets = new ArrayList<>();
        Map<String, Developer> ticketToDeveloper = new HashMap<>();
        Map<String, Set<JiraTicket>> epicToCompletedTasks = new HashMap<>(); // Map epic to its completed tasks
        
        for (Developer developer : developers) {
            if (isQaTeamMember(developer)) continue; // Skip QA for executive report
            
            try {
                List<JiraTicket> tickets = jiraIntegrationService.fetchTicketsByEmail(
                    developer.getEmail(), startDate, endDate);
                
                logger.info("Developer {}: Found {} tickets", developer.getName(), tickets.size());
                
                // DEBUG: Log all tickets found for this developer
                for (JiraTicket ticket : tickets) {
                    logger.info("  Raw Ticket: {} - Status:'{}' - Epic:'{}' - Type:'{}'", 
                        ticket.getKey(), ticket.getStatus(), ticket.getEpicKey(), ticket.getIssueType());
                }
                
                // Filter to only completed tickets
                List<JiraTicket> completedTickets = tickets.stream()
                    .filter(this::isTicketCompleted)
                    .collect(Collectors.toList());
                
                logger.info("Developer {}: {} completed tickets (filtered from {} total)", 
                           developer.getName(), completedTickets.size(), tickets.size());
                
                // DEBUG: Log completion status for all tickets
                for (JiraTicket ticket : tickets) {
                    boolean isCompleted = isTicketCompleted(ticket);
                    logger.info("  Status Check: {} - '{}' -> Completed: {}", 
                        ticket.getKey(), ticket.getStatus(), isCompleted);
                }
                
                // DEBUG: Log epic assignments for completed tickets
                for (JiraTicket ticket : completedTickets) {
                    String epicKey = ticket.getEpicKey();
                    logger.info("  Epic Check: {} - Epic:'{}' -> HasEpic: {}", 
                        ticket.getKey(), epicKey, (epicKey != null && !epicKey.trim().isEmpty()));
                }
                
                for (JiraTicket ticket : completedTickets) {
                    allTickets.add(ticket);
                    ticketToDeveloper.put(ticket.getKey(), developer);
                    
                    // Extract project key from ticket key (e.g., "WTR-123" -> "WTR")
                    String ticketKey = ticket.getKey();
                    String projectKey = null;
                    if (ticketKey != null && ticketKey.contains("-")) {
                        projectKey = ticketKey.split("-")[0];
                        projectKeys.add(projectKey);
                        logger.debug("Found project key: {} from completed ticket: {}", projectKey, ticketKey);
                    }
                    
                    // Group completed tasks by their parent epic (ONLY if they have a real epic)
                    String epicKey = ticket.getEpicKey();
                    if (epicKey != null && !epicKey.trim().isEmpty()) {
                        epicToCompletedTasks.computeIfAbsent(epicKey, k -> new HashSet<>()).add(ticket);
                        logger.info("✅ INCLUDED: Ticket {} grouped under epic {}", ticketKey, epicKey);
                    } else {
                        // Skip tasks without real epics as per user requirement
                        logger.info("❌ SKIPPED: Ticket {} - no epic assigned (epicKey='{}')", ticketKey, epicKey);
                    }
                }
            } catch (Exception e) {
                logger.warn("Failed to fetch tickets for developer {}: {}", developer.getName(), e.getMessage());
            }
        }
        
        logger.info("Found {} unique project keys: {}", projectKeys.size(), projectKeys);
        logger.info("Found {} epics with completed tasks: {}", epicToCompletedTasks.size(), epicToCompletedTasks.keySet());
        
        // FINAL DEBUG SUMMARY
        logger.info("=== FILTERING SUMMARY ===");
        logger.info("Total developers processed: {}", developers.size());
        logger.info("Total completed tickets with epics: {}", allTickets.size());
        logger.info("Epics found: {}", epicToCompletedTasks.keySet());
        if (epicToCompletedTasks.isEmpty()) {
            logger.warn("⚠️  NO EPICS FOUND! This will result in empty report.");
            logger.warn("Possible reasons:");
            logger.warn("1. No tickets have epic assignments in Jira");
            logger.warn("2. All tickets are still in progress (not completed)");
            logger.warn("3. No tickets in the selected date range");
        }
        
        // Create project sections for each unique project key
        for (String projectKey : projectKeys) {
            String projectName = projectKey + " Project";
            ProjectSection section = new ProjectSection(projectName, "Development work for " + projectKey + " project");
            section.setTimeline("Ongoing");
            section.setRoadmapLink(generateRoadmapLink(projectKey));
            section.setBoardLink(generateBoardLink(projectKey));
            projectSectionMap.put(projectKey, section);
            logger.info("Created project section: {}", projectName);
        }
        
        // Second pass: add epics (not individual tasks) to project sections
        for (Map.Entry<String, Set<JiraTicket>> epicEntry : epicToCompletedTasks.entrySet()) {
            String epicKey = epicEntry.getKey();
            Set<JiraTicket> completedTasks = epicEntry.getValue();
            
            // Determine project key from real epic key
            String projectKey;
            if (epicKey.contains("-")) {
                projectKey = epicKey.split("-")[0];
            } else {
                // Fallback: use project key from first task
                JiraTicket firstTask = completedTasks.iterator().next();
                projectKey = firstTask.getKey().split("-")[0];
            }
            
            ProjectSection section = projectSectionMap.get(projectKey);
            if (section != null) {
                addEpicToProjectSection(section, epicKey, completedTasks, ticketToDeveloper);
                logger.debug("Added epic {} with {} completed tasks to project section {}", 
                           epicKey, completedTasks.size(), projectKey);
            }
        }
        
        logger.info("Generated {} project sections with {} epics", projectSectionMap.size(), epicToCompletedTasks.size());
        return new ArrayList<>(projectSectionMap.values());
    }
    
    /**
     * Add an epic with its completed tasks to a project section
     * This creates a strategic executive view showing epic-level progress
     */
    private void addEpicToProjectSection(ProjectSection section, String epicKey, Set<JiraTicket> completedTasks, Map<String, Developer> ticketToDeveloper) {
        logger.debug("Adding epic {} with {} completed tasks to section {}", epicKey, completedTasks.size(), section.getProjectName());
        
        // Create a summary epic entry showing the strategic progress
        JiraTicket epicSummary = createEpicSummaryFromCompletedTasks(epicKey, completedTasks);
        
        // Find the primary developer (most tasks completed in this epic)
        Developer primaryDeveloper = findPrimaryDeveloperForEpic(completedTasks, ticketToDeveloper);
        
        // Categorize the epic based on the predominant task types
        if (isEpicPredominantlySprintWork(completedTasks)) {
            SprintTask epicSprintTask = createEpicSprintTask(epicSummary, completedTasks, primaryDeveloper);
            section.addSprintTask(epicSprintTask);
        } else if (isEpicPredominantlyBugWork(completedTasks)) {
            Bug epicBug = createEpicBug(epicSummary, completedTasks, primaryDeveloper);
            section.addBug(epicBug);
        } else if (isEpicPredominantlyLifecycleWork(completedTasks)) {
            LifecycleUpdate epicUpdate = createEpicLifecycleUpdate(epicSummary, completedTasks, primaryDeveloper);
            section.addLifecycleUpdate(epicUpdate);
        } else {
            // Default to technical analysis for mixed or research epics
            TechnicalAnalysis analysis = getOrCreateTechnicalAnalysis(section, primaryDeveloper);
            TechnicalAnalysis.AnalysisTask epicTask = createEpicAnalysisTask(epicSummary, completedTasks);
            analysis.addTask(epicTask);
        }
    }
    
    private SprintTask createSprintTask(JiraTicket ticket, Developer developer) {
        SprintTask task = new SprintTask();
        task.setLabel(extractLabel(ticket.getSummary()));
        task.setSubProject(ticket.getEpicKey() != null ? ticket.getEpicKey() : "General");
        task.setFeaturesProjects(ticket.getSummary());
        task.setJiraEpic(ticket.getKey());
        task.setStatus(calculateCompletionPercentage(ticket.getStatus()));
        task.setStatusType(ticket.getStatus());
        task.setResponsible(developer.getName());
        task.setComment(extractFirstSentence(ticket.getDescription()));
        return task;
    }
    
    private Bug createBug(JiraTicket ticket, Developer developer) {
        Bug bug = new Bug();
        bug.setFeaturesProjects(ticket.getSummary());
        bug.setJira(ticket.getKey());
        bug.setStatus(ticket.getStatus());
        bug.setResponsible(developer.getName());
        bug.setComment(extractFirstSentence(ticket.getDescription()));
        return bug;
    }
    
    private LifecycleUpdate createLifecycleUpdate(JiraTicket ticket, Developer developer) {
        LifecycleUpdate update = new LifecycleUpdate();
        update.setFeaturesProjects(ticket.getSummary());
        update.setJira(ticket.getKey());
        update.setStatus(ticket.getStatus());
        update.setResponsible(developer.getName());
        update.setComment(extractFirstSentence(ticket.getDescription()));
        return update;
    }
    
    private TechnicalAnalysis.AnalysisTask createAnalysisTask(JiraTicket ticket) {
        return new TechnicalAnalysis.AnalysisTask(
            ticket.getSummary(),
            ticket.getKey(),
            ticket.getStatus(),
            extractFirstSentence(ticket.getDescription())
        );
    }
    
    private TechnicalAnalysis getOrCreateTechnicalAnalysis(ProjectSection section, Developer developer) {
        String analystName = "Technical Analyses " + developer.getName();
        
        return section.getTechnicalAnalyses().stream()
            .filter(ta -> analystName.equals(ta.getAnalystName()))
            .findFirst()
            .orElseGet(() -> {
                TechnicalAnalysis analysis = new TechnicalAnalysis(section.getProjectName(), analystName);
                section.addTechnicalAnalysis(analysis);
                return analysis;
            });
    }
    
    private ExecutiveSummary generateExecutiveSummary(List<ProjectSection> projectSections) {
        ExecutiveSummary summary = new ExecutiveSummary();
        
        summary.setTotalProjects(projectSections.size());
        summary.setActiveProjects((int) projectSections.stream().filter(ps -> !ps.getSprintTasks().isEmpty()).count());
        
        int totalSprintTasks = projectSections.stream().mapToInt(ps -> ps.getSprintTasks().size()).sum();
        int completedSprintTasks = projectSections.stream()
            .flatMap(ps -> ps.getSprintTasks().stream())
            .mapToInt(st -> "Done".equalsIgnoreCase(st.getStatusType()) ? 1 : 0)
            .sum();
        
        summary.setTotalSprintTasks(totalSprintTasks);
        summary.setCompletedSprintTasks(completedSprintTasks);
        
        int totalBugs = projectSections.stream().mapToInt(ps -> ps.getBugs().size()).sum();
        int resolvedBugs = projectSections.stream()
            .flatMap(ps -> ps.getBugs().stream())
            .mapToInt(bug -> "Done".equalsIgnoreCase(bug.getStatus()) || "Resolved".equalsIgnoreCase(bug.getStatus()) ? 1 : 0)
            .sum();
        
        summary.setTotalBugs(totalBugs);
        summary.setResolvedBugs(resolvedBugs);
        
        summary.setTotalTechnicalAnalyses(projectSections.stream().mapToInt(ps -> ps.getTechnicalAnalyses().size()).sum());
        
        // Add key accomplishments and milestones
        summary.addKeyAccomplishment("Active development across " + summary.getActiveProjects() + " team projects");
        summary.addKeyAccomplishment(String.format("%.1f%% sprint task completion rate", summary.getSprintTaskCompletionRate()));
        summary.addUpcomingMilestone("Continued focus on team-based project development and delivery");
        
        return summary;
    }
    
    // Epic-based helper methods
    
    /**
     * Create an epic summary ticket from completed tasks
     */
    private JiraTicket createEpicSummaryFromCompletedTasks(String epicKey, Set<JiraTicket> completedTasks) {
        JiraTicket epicSummary = new JiraTicket();
        epicSummary.setKey(epicKey);
        
        // Use the real epic key as the summary (this should be the actual epic title from Jira)
        // The epicKey should be the real Jira epic ID like "WTR-4000", "KEP-1031", etc.
        // Use just the epic key as the title (real Jira epic ID)
        epicSummary.setSummary(epicKey + " (" + completedTasks.size() + " completed tasks)");
        
        epicSummary.setStatus("Done"); // All tasks are completed
        epicSummary.setDescription("Strategic epic with " + completedTasks.size() + " completed tasks");
        
        return epicSummary;
    }
    
    /**
     * Find the primary developer who completed the most tasks in this epic
     */
    private Developer findPrimaryDeveloperForEpic(Set<JiraTicket> completedTasks, Map<String, Developer> ticketToDeveloper) {
        Map<Developer, Integer> developerTaskCount = new HashMap<>();
        
        for (JiraTicket task : completedTasks) {
            Developer developer = ticketToDeveloper.get(task.getKey());
            if (developer != null) {
                developerTaskCount.put(developer, developerTaskCount.getOrDefault(developer, 0) + 1);
            }
        }
        
        return developerTaskCount.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(null);
    }
    
    /**
     * Check if epic is predominantly sprint/story work
     */
    private boolean isEpicPredominantlySprintWork(Set<JiraTicket> completedTasks) {
        long sprintTaskCount = completedTasks.stream()
            .filter(this::isSprintTask)
            .count();
        return sprintTaskCount > completedTasks.size() / 2;
    }
    
    /**
     * Check if epic is predominantly bug work
     */
    private boolean isEpicPredominantlyBugWork(Set<JiraTicket> completedTasks) {
        long bugCount = completedTasks.stream()
            .filter(this::isBug)
            .count();
        return bugCount > completedTasks.size() / 2;
    }
    
    /**
     * Check if epic is predominantly lifecycle/task work
     */
    private boolean isEpicPredominantlyLifecycleWork(Set<JiraTicket> completedTasks) {
        long lifecycleCount = completedTasks.stream()
            .filter(this::isLifecycleUpdate)
            .count();
        return lifecycleCount > completedTasks.size() / 2;
    }
    
    /**
     * Create epic-level sprint task
     */
    private SprintTask createEpicSprintTask(JiraTicket epicSummary, Set<JiraTicket> completedTasks, Developer primaryDeveloper) {
        SprintTask task = new SprintTask();
        task.setLabel(epicSummary.getSummary());
        task.setSubProject(epicSummary.getKey());
        task.setFeaturesProjects(epicSummary.getSummary());
        task.setJiraEpic(epicSummary.getKey());
        task.setStatus("100%"); // All tasks completed
        task.setStatusType("Done");
        task.setResponsible(primaryDeveloper != null ? primaryDeveloper.getName() : "Team");
        task.setComment("Epic completed with " + completedTasks.size() + " tasks");
        return task;
    }
    
    /**
     * Create epic-level bug
     */
    private Bug createEpicBug(JiraTicket epicSummary, Set<JiraTicket> completedTasks, Developer primaryDeveloper) {
        Bug bug = new Bug();
        bug.setFeaturesProjects(epicSummary.getSummary());
        bug.setJira(epicSummary.getKey());
        bug.setStatus("Done");
        bug.setResponsible(primaryDeveloper != null ? primaryDeveloper.getName() : "Team");
        bug.setComment("Epic with " + completedTasks.size() + " resolved bugs");
        return bug;
    }
    
    /**
     * Create epic-level lifecycle update
     */
    private LifecycleUpdate createEpicLifecycleUpdate(JiraTicket epicSummary, Set<JiraTicket> completedTasks, Developer primaryDeveloper) {
        LifecycleUpdate update = new LifecycleUpdate();
        update.setFeaturesProjects(epicSummary.getSummary());
        update.setJira(epicSummary.getKey());
        update.setStatus("Done");
        update.setResponsible(primaryDeveloper != null ? primaryDeveloper.getName() : "Team");
        update.setComment("Epic with " + completedTasks.size() + " completed tasks");
        return update;
    }
    
    /**
     * Create epic-level analysis task
     */
    private TechnicalAnalysis.AnalysisTask createEpicAnalysisTask(JiraTicket epicSummary, Set<JiraTicket> completedTasks) {
        return new TechnicalAnalysis.AnalysisTask(
            epicSummary.getSummary(),
            epicSummary.getKey(),
            "Done",
            "Epic analysis with " + completedTasks.size() + " completed tasks"
        );
    }
    
    // Helper methods
    
    private boolean isQaTeamMember(Developer developer) {
        return (developer.getTeamName() != null && developer.getTeamName().toLowerCase().contains("qa")) ||
               (developer.getRole() != null && developer.getRole().name().toLowerCase().contains("qa")) ||
               (developer.getJobTitle() != null && developer.getJobTitle().toLowerCase().contains("qa"));
    }
    
    private boolean isSprintTask(JiraTicket ticket) {
        return "Story".equalsIgnoreCase(ticket.getIssueType()) || 
               "Epic".equalsIgnoreCase(ticket.getIssueType()) ||
               "Feature".equalsIgnoreCase(ticket.getIssueType());
    }
    
    private boolean isBug(JiraTicket ticket) {
        return "Bug".equalsIgnoreCase(ticket.getIssueType());
    }
    
    private boolean isLifecycleUpdate(JiraTicket ticket) {
        return "Task".equalsIgnoreCase(ticket.getIssueType());
    }
    
    private boolean isTicketCompleted(JiraTicket ticket) {
        if (ticket.getStatus() == null) return false;
        String status = ticket.getStatus().toLowerCase();
        return status.equals("done") || 
               status.equals("closed") || 
               status.equals("resolved") ||
               status.equals("awaiting deployment") ||
               status.equals("ready to publish");
    }
    
    private boolean isTechnicalAnalysis(JiraTicket ticket) {
        return ticket.getSummary() != null && 
               (ticket.getSummary().toLowerCase().contains("analysis") ||
                ticket.getSummary().toLowerCase().contains("research") ||
                ticket.getSummary().toLowerCase().contains("investigation"));
    }
    
    private String extractLabel(String summary) {
        if (summary == null) return "Untitled";
        return summary.length() > 50 ? summary.substring(0, 47) + "..." : summary;
    }
    
    private String extractFirstSentence(String description) {
        if (description == null || description.trim().isEmpty()) return "";
        String[] sentences = description.split("[.!?]+");
        return sentences.length > 0 ? sentences[0].trim() : description;
    }
    
    private String calculateCompletionPercentage(String status) {
        if (status == null) return "0%";
        switch (status.toLowerCase()) {
            case "done": case "closed": case "resolved": return "100%";
            case "in progress": case "in review": return "50%";
            case "testing": case "ready for testing": return "80%";
            default: return "10%";
        }
    }
    
    private String getProjectDescription(String projectName) {
        switch (projectName) {
            case "Salesforce": return "CRM integration and trading platform development";
            case "Marketing Cloud": return "Marketing automation and customer engagement platform";
            case "Brokeree": return "Trading platform and brokerage services";
            case "TFBO/Cportal": return "Technical analysis and reporting platform";
            default: return "Business project development";
        }
    }
    
    private String generateRoadmapLink(String projectName) {
        return "Salesforce 2025 Roadmap"; // Placeholder - would be configurable
    }
    
    private String generateBoardLink(String projectName) {
        return "Board - Salesforce Project Tracker"; // Placeholder - would be configurable
    }
    
    /**
     * Export executive report to text format
     */
    public String exportToText(ExecutiveReport executiveReport) {
        StringBuilder sb = new StringBuilder();
        
        // Title
        sb.append(executiveReport.getReportTitle()).append("\n");
        sb.append("Period: ").append(executiveReport.getStartDate().format(DateTimeFormatter.ofPattern("MMM dd")))
          .append(" to ").append(executiveReport.getEndDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")))
          .append("\n\n");
        
        // Team Overview
        if (executiveReport.getTeamOverview() != null) {
            TeamOverview teamOverview = executiveReport.getTeamOverview();
            sb.append("TEAM OVERVIEW\n");
            sb.append("=============\n");
            sb.append("Team Members: ").append(teamOverview.getTeamMembers().size()).append("\n");
            if (teamOverview.getBusinessSystemNames() != null && !teamOverview.getBusinessSystemNames().isEmpty()) {
                sb.append("Business Systems: ").append(String.join(", ", teamOverview.getBusinessSystemNames())).append("\n");
            }
            sb.append("\n");
        }
        
        // Executive Summary
        if (executiveReport.getExecutiveSummary() != null) {
            ExecutiveSummary summary = executiveReport.getExecutiveSummary();
            sb.append("EXECUTIVE SUMMARY\n");
            sb.append("=================\n");
            sb.append("Total Projects: ").append(summary.getTotalProjects()).append("\n");
            sb.append("Sprint Tasks: ").append(summary.getTotalSprintTasks()).append("\n");
            sb.append("Lifecycle Updates: ").append("N/A").append("\n"); // No specific lifecycle updates counter in ExecutiveSummary
            sb.append("Bugs: ").append(summary.getTotalBugs()).append("\n");
            sb.append("Technical Analyses: ").append(summary.getTotalTechnicalAnalyses()).append("\n\n");
        }
        
        // Project Sections
        for (ProjectSection project : executiveReport.getProjectSections()) {
            sb.append(project.getProjectName().toUpperCase()).append("\n");
            sb.append("=".repeat(project.getProjectName().length())).append("\n");
            
            // Sprint Tasks
            if (!project.getSprintTasks().isEmpty()) {
                sb.append("\nSprint Tasks:\n");
                for (SprintTask task : project.getSprintTasks()) {
                    sb.append("  • ").append(task.getJiraEpic()).append(" - ").append(task.getFeaturesProjects())
                      .append(" (").append(task.getStatus()).append(") - ").append(task.getResponsible()).append("\n");
                }
            }
            
            // Lifecycle Updates
            if (!project.getLifecycleUpdates().isEmpty()) {
                sb.append("\nLifecycle Updates:\n");
                for (LifecycleUpdate update : project.getLifecycleUpdates()) {
                    sb.append("  • ").append(update.getJira()).append(" - ").append(update.getFeaturesProjects())
                      .append(" (").append(update.getStatus()).append(") - ").append(update.getResponsible()).append("\n");
                }
            }
            
            // Bugs
            if (!project.getBugs().isEmpty()) {
                sb.append("\nBugs:\n");
                for (Bug bug : project.getBugs()) {
                    sb.append("  • ").append(bug.getJira()).append(" - ").append(bug.getFeaturesProjects())
                      .append(" (").append(bug.getStatus()).append(") - ").append(bug.getResponsible()).append("\n");
                }
            }
            
            // Technical Analyses
            if (!project.getTechnicalAnalyses().isEmpty()) {
                sb.append("\nTechnical Analyses:\n");
                for (TechnicalAnalysis analysis : project.getTechnicalAnalyses()) {
                    sb.append("  • ").append(analysis.getAnalystName()).append(" - ").append(analysis.getProjectName()).append("\n");
                }
            }
            
            sb.append("\n");
        }
        
        return sb.toString();
    }
}
