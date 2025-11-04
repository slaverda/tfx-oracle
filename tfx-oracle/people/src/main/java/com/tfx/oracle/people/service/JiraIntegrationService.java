package com.tfx.oracle.people.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfx.oracle.people.config.ConfigurationManager;
import com.tfx.oracle.people.database.DatabaseManager;
import com.tfx.oracle.people.model.JiraTicket;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * Service for integrating with Jira REST API to fetch tickets and work data for reporting
 */
public class JiraIntegrationService {
    private static final Logger logger = LoggerFactory.getLogger(JiraIntegrationService.class);
    
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final ConfigurationManager configManager;
    
    private String jiraBaseUrl;
    private String jiraUsername;
    private String jiraApiToken;
    private boolean configured = false;
    
    public JiraIntegrationService() {
        this.httpClient = new OkHttpClient();
        this.objectMapper = new ObjectMapper();
        this.configManager = new ConfigurationManager(DatabaseManager.getInstance());
        initializeConfiguration();
    }
    
    private void initializeConfiguration() {
        try {
            jiraBaseUrl = configManager.getConfig("jira.base.url").orElse(null);
            jiraUsername = configManager.getConfig("jira.username").orElse(null);
            jiraApiToken = configManager.getConfig("jira.api.token").orElse(null);
            
            if (jiraBaseUrl != null && jiraUsername != null && jiraApiToken != null) {
                configured = true;
                logger.info("Jira integration configured successfully");
            } else {
                logger.info("Jira integration not configured - missing credentials");
            }
        } catch (Exception e) {
            logger.warn("Failed to initialize Jira configuration", e);
        }
    }
    
    public boolean isConfigured() {
        return configured;
    }
    
    /**
     * Configure Jira integration with credentials
     */
    public void configure(String baseUrl, String username, String apiToken) {
        this.jiraBaseUrl = baseUrl;
        this.jiraUsername = username;
        this.jiraApiToken = apiToken;
        this.configured = true;
        logger.info("Jira integration configured manually");
    }
    
    /**
     * Refresh configuration from database (useful after configuration changes)
     */
    public void refreshConfiguration() {
        logger.info("Refreshing Jira configuration from database");
        initializeConfiguration();
        logger.info("Configuration refreshed - configured: {}, baseUrl: {}, username: {}", 
            configured, jiraBaseUrl != null ? "set" : "null", jiraUsername != null ? "set" : "null");
    }
    
    
    /**
     * Fetch Jira tickets for a specific employee email within a date range
     */
    public List<JiraTicket> fetchTicketsByEmail(String employeeEmail, LocalDate startDate, LocalDate endDate) {
        logger.info("=== DETAILED JIRA FETCH DEBUG FOR {} ===", employeeEmail);
        logger.info("Date Range: {} to {}", startDate, endDate);
        logger.info("Configured: {}, Base URL: {}, Username: {}", configured, 
            jiraBaseUrl != null ? "set" : "null", jiraUsername != null ? "set" : "null");
        
        if (!configured) {
            logger.error("Jira integration not configured! Please configure Jira connection in Settings.");
            logger.error("=== END DEBUG FOR {} - NOT CONFIGURED ===", employeeEmail);
            return new ArrayList<>();
        }
        
        try {
            String jql = buildJQLQuery(employeeEmail, startDate, endDate);
            // Remove trailing slash and /jira/ if present to build correct Atlassian Cloud URL
            String cleanBaseUrl = jiraBaseUrl.replaceAll("/+$", "").replace("/jira", "");
            // Use API v3 as v2 has been deprecated (HTTP 410 error)
            String url = String.format("%s/rest/api/3/search/jql?jql=%s&fields=*all&maxResults=1000", 
                                     cleanBaseUrl, java.net.URLEncoder.encode(jql, "UTF-8"));
            
            Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Basic " + getBasicAuthHeader())
                .header("Accept", "application/json")
                .build();
            
            logger.info("Making Jira API call for {}", employeeEmail);
            logger.info("Full URL: {}", url);
            logger.info("JQL Query: {}", jql);
            
            try (Response response = httpClient.newCall(request).execute()) {
                logger.info("Jira API Response for {}: HTTP {}", employeeEmail, response.code());
                
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    logger.info("Response body length for {}: {} characters", employeeEmail, responseBody.length());
                    logger.debug("Response body for {} (first 1000 chars): {}", employeeEmail,
                        responseBody.length() > 1000 ? responseBody.substring(0, 1000) + "..." : responseBody);
                    
                    List<JiraTicket> tickets = parseJiraResponse(responseBody);
                    logger.info("=== JIRA FETCH RESULT FOR {} ===", employeeEmail);
                    logger.info("Tickets found: {}", tickets.size());
                    
                    if (tickets.isEmpty()) {
                        logger.warn("⚠️  NO TICKETS FOUND for {} with query: {}", employeeEmail, jql);
                        logger.warn("Possible reasons:");
                        logger.warn("1. No tickets assigned to this user in date range {} to {}", startDate, endDate);
                        logger.warn("2. User email '{}' doesn't match Jira user email exactly", employeeEmail);
                        logger.warn("3. All tickets have excluded statuses (Aborted, To Do, Won't Fix)");
                        logger.warn("4. User doesn't have permission to see the tickets");
                        logger.warn("5. Jira user account is deactivated or doesn't exist");
                        
                        // Try to extract more info from response
                        try {
                            JsonNode root = objectMapper.readTree(responseBody);
                            JsonNode total = root.get("total");
                            if (total != null) {
                                logger.warn("Jira API returned total: {} tickets (but none parsed)", total.asInt());
                            }
                        } catch (Exception e) {
                            logger.warn("Could not parse response to check total count");
                        }
                    } else {
                        logger.info("✅ FOUND {} tickets for {}: {}", tickets.size(), employeeEmail, 
                            tickets.stream().map(t -> t.getKey() + "(" + t.getStatus() + ")").collect(java.util.stream.Collectors.joining(", ")));
                    }
                    
                    logger.info("=== END JIRA FETCH FOR {} ===", employeeEmail);
                    return tickets;
                } else {
                    logger.error("❌ FAILED to fetch Jira tickets for {}: HTTP {} - {}", employeeEmail, response.code(), response.message());
                    if (response.body() != null) {
                        String errorBody = response.body().string();
                        logger.error("Error response body for {}: {}", employeeEmail, errorBody);
                        
                        // Check for common Jira errors
                        if (response.code() == 401) {
                            logger.error("Authentication failed for {} - check your API token", employeeEmail);
                        } else if (response.code() == 403) {
                            logger.error("Permission denied for {} - user may not have access to query tickets", employeeEmail);
                        } else if (response.code() == 400) {
                            logger.error("Bad request for {} - JQL query may be invalid: {}", employeeEmail, jql);
                        }
                    }
                    logger.error("=== END DEBUG FOR {} - HTTP ERROR ===", employeeEmail);
                    return new ArrayList<>();
                }
            }
            
        } catch (Exception e) {
            logger.error("❌ EXCEPTION while fetching Jira tickets for {}", employeeEmail, e);
            logger.error("=== END DEBUG FOR {} - EXCEPTION ===", employeeEmail);
            return new ArrayList<>();
        }
    }
    
    /**
     * Build JQL query to fetch tickets for specific user and date range
     * USER PREFERENCE: ASSIGNEE FIELD ONLY
     * - Only search assignee field (NOT reporter or creator)
     * - Use app's date range (startDate to endDate from UI)
     * - Try both email and username formats to handle Jira user format variations
     * - Match exact status exclusions from manual query
     */
    private String buildJQLQuery(String employeeEmail, LocalDate startDate, LocalDate endDate) {
        // NEW COMPLETION-BASED STRATEGY: Only track tickets that were COMPLETED during the date range
        // Focus on tickets that moved to completion states, not just assigned or updated tickets
        
        // Extract username from email (e.g., "bborislavov@thinkmarkets.com" -> "bborislavov")
        String username = extractUsernameFromEmail(employeeEmail);
        
        // Build JQL query for tickets that changed to completion statuses during the date range
        // This tracks actual completed work, not just assigned work
        String jql = String.format(
            "(assignee = \"%s\" OR assignee = \"%s\") AND status CHANGED TO (\"AWAITING DEPLOYMENT\", \"Done\", \"READY TO PUBLISH\") DURING (\"%s\", \"%s\") ORDER BY assignee, updated DESC",
            employeeEmail,
            username,
            startDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
            endDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        );
        
        logger.info("=== COMPLETION-BASED JQL QUERY FOR {} ===", employeeEmail);
        logger.info("Date Range: {} to {}", startDate, endDate);
        logger.info("Strategy: Only tickets that moved to completion statuses during date range");
        logger.info("Completion Statuses: AWAITING DEPLOYMENT, Done, READY TO PUBLISH");
        logger.info("Trying both email format: '{}' and username format: '{}'", employeeEmail, username);
        logger.info("QUERY: {}", jql);
        logger.info("=== END QUERY ===");
        return jql;
    }
    
    /**
     * Extract username from email (e.g., "john.doe@company.com" -> "john.doe")
     */
    private String extractUsernameFromEmail(String email) {
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf("@"));
        }
        return email;
    }
    
    
    /**
     * Parse Jira API response and convert to JiraTicket objects
     */
    private List<JiraTicket> parseJiraResponse(String responseBody) {
        List<JiraTicket> tickets = new ArrayList<>();
        
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode issues = root.get("issues");
            
            if (issues != null && issues.isArray()) {
                for (JsonNode issue : issues) {
                    JiraTicket ticket = parseJiraIssue(issue);
                    if (ticket != null) {
                        tickets.add(ticket);
                    }
                }
            }
            
            logger.info("Successfully parsed {} Jira tickets", tickets.size());
            
        } catch (Exception e) {
            logger.error("Failed to parse Jira response", e);
        }
        
        return tickets;
    }
    
    /**
     * Parse individual Jira issue JSON to JiraTicket object
     */
    private JiraTicket parseJiraIssue(JsonNode issue) {
        try {
            JiraTicket ticket = new JiraTicket();
            
            // Basic fields
            ticket.setKey(getTextValue(issue, "key"));
            
            JsonNode fields = issue.get("fields");
            if (fields != null) {
                ticket.setSummary(getTextValue(fields, "summary"));
                ticket.setDescription(getTextValue(fields, "description"));
                
                // Status
                JsonNode status = fields.get("status");
                if (status != null) {
                    ticket.setStatus(getTextValue(status, "name"));
                }
                
                // Priority
                JsonNode priority = fields.get("priority");
                if (priority != null) {
                    ticket.setPriority(getTextValue(priority, "name"));
                }
                
                // Issue Type
                JsonNode issueType = fields.get("issuetype");
                if (issueType != null) {
                    ticket.setIssueType(getTextValue(issueType, "name"));
                }
                
                // Assignee
                JsonNode assignee = fields.get("assignee");
                if (assignee != null) {
                    ticket.setAssigneeEmail(getTextValue(assignee, "emailAddress"));
                    ticket.setAssigneeName(getTextValue(assignee, "displayName"));
                }
                
                // Reporter
                JsonNode reporter = fields.get("reporter");
                if (reporter != null) {
                    ticket.setReporterEmail(getTextValue(reporter, "emailAddress"));
                    ticket.setReporterName(getTextValue(reporter, "displayName"));
                }
                
                // Dates
                ticket.setCreated(parseDateTime(getTextValue(fields, "created")));
                ticket.setUpdated(parseDateTime(getTextValue(fields, "updated")));
                ticket.setResolved(parseDateTime(getTextValue(fields, "resolutiondate")));
                
                // Project
                JsonNode project = fields.get("project");
                if (project != null) {
                    ticket.setProjectKey(getTextValue(project, "key"));
                    ticket.setProjectName(getTextValue(project, "name"));
                }
                
                // Time tracking
                JsonNode timeTracking = fields.get("timetracking");
                if (timeTracking != null) {
                    Integer timeSpentSeconds = getIntValue(timeTracking, "timeSpentSeconds");
                    if (timeSpentSeconds != null) {
                        ticket.setTimeSpentHours(timeSpentSeconds / 3600.0);
                    }
                    
                    Integer originalEstimateSeconds = getIntValue(timeTracking, "originalEstimateSeconds");
                    if (originalEstimateSeconds != null) {
                        ticket.setTimeEstimateHours(originalEstimateSeconds / 3600.0);
                    }
                }
                
                // Story Points (custom field - may vary by Jira instance)
                JsonNode storyPoints = fields.get("customfield_10016"); // Common story points field
                if (storyPoints != null && !storyPoints.isNull()) {
                    ticket.setStoryPoints(storyPoints.asInt());
                }
                
                // Labels
                JsonNode labels = fields.get("labels");
                if (labels != null && labels.isArray()) {
                    List<String> labelList = new ArrayList<>();
                    for (JsonNode label : labels) {
                        labelList.add(label.asText());
                    }
                    ticket.setLabels(labelList);
                }
                
                // Development information - parse commits and pull requests
                parseDevelopmentData(ticket, fields);
            }
            
            // Set Jira base URL for generating proper links
            ticket.setJiraBaseUrl(jiraBaseUrl);
            
            return ticket;
            
        } catch (Exception e) {
            logger.error("Failed to parse Jira issue", e);
            return null;
        }
    }
    
    /**
     * Fetch development data from Jira's development API endpoint
     */
    private void fetchDevelopmentDataFromApi(JiraTicket ticket) {
        try {
            String cleanBaseUrl = jiraBaseUrl.replaceAll("/+$", "").replace("/jira", "");
            String devUrl = String.format("%s/rest/dev-status/1.0/issue/detail?issueId=%s&applicationType=stash&dataType=repository", 
                                        cleanBaseUrl, ticket.getKey());
            
            Request request = new Request.Builder()
                .url(devUrl)
                .header("Authorization", "Basic " + getBasicAuthHeader())
                .header("Accept", "application/json")
                .build();
            
            logger.info("Fetching development data from API for ticket: {}", ticket.getKey());
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JsonNode devData = objectMapper.readTree(responseBody);
                    
                    // Parse development data from the dedicated API response
                    parseDevelopmentApiResponse(ticket, devData);
                    
                } else {
                    logger.debug("Development API not available for ticket {}: HTTP {}", ticket.getKey(), response.code());
                }
            }
            
        } catch (Exception e) {
            logger.debug("Failed to fetch development data from API for ticket {}: {}", ticket.getKey(), e.getMessage());
        }
    }
    
    /**
     * Parse development data from Jira's development API response
     */
    private void parseDevelopmentApiResponse(JiraTicket ticket, JsonNode devData) {
        try {
            int commits = 0;
            int pullRequests = 0;
            int branches = 0;
            
            // Parse repository data
            JsonNode detail = devData.get("detail");
            if (detail != null && detail.isArray()) {
                for (JsonNode repo : detail) {
                    JsonNode repositories = repo.get("repositories");
                    if (repositories != null && repositories.isArray()) {
                        for (JsonNode repository : repositories) {
                            JsonNode commitData = repository.get("commits");
                            if (commitData != null && commitData.isArray()) {
                                commits += commitData.size();
                            }
                            
                            JsonNode pullRequestData = repository.get("pullRequests");
                            if (pullRequestData != null && pullRequestData.isArray()) {
                                pullRequests += pullRequestData.size();
                            }
                            
                            JsonNode branchData = repository.get("branches");
                            if (branchData != null && branchData.isArray()) {
                                branches += branchData.size();
                            }
                        }
                    }
                }
            }
            
            // Update ticket with development data
            ticket.setCommitCount(commits);
            ticket.setPullRequestCount(pullRequests);
            ticket.setBranchCount(branches);
            
            if (commits > 0 || pullRequests > 0 || branches > 0) {
                logger.info("Development API data for {}: {} commits, {} PRs, {} branches", 
                           ticket.getKey(), commits, pullRequests, branches);
            }
            
        } catch (Exception e) {
            logger.warn("Failed to parse development API response for ticket {}: {}", ticket.getKey(), e.getMessage());
        }
    }

    /**
     * Parse development data (commits, pull requests, branches) from Jira fields
     */
    private void parseDevelopmentData(JiraTicket ticket, JsonNode fields) {
        try {
            
            // Development information can be found in several places in Jira API response:
            // 1. Custom fields that track development data
            // 2. Development panel data (if available)
            // 3. Atlassian development integrations
            
            int commits = 0;
            int pullRequests = 0;
            int branches = 0;
            
            // Check common development custom fields
            // These field IDs may vary by Jira instance - common ones include:
            String[] commitFields = {"customfield_10037", "customfield_10038", "development", "devstatus"};
            String[] prFields = {"customfield_10039", "customfield_10040", "pullrequests"};
            
            // Try to find development data in various custom fields
            for (String fieldId : commitFields) {
                JsonNode devField = fields.get(fieldId);
                if (devField != null && !devField.isNull()) {
                    commits += extractCommitCount(devField);
                }
            }
            
            for (String fieldId : prFields) {
                JsonNode prField = fields.get(fieldId);
                if (prField != null && !prField.isNull()) {
                    pullRequests += extractPullRequestCount(prField);
                }
            }
            
            // Check for Atlassian development integration data
            JsonNode devStatus = fields.get("devstatus");
            if (devStatus != null && !devStatus.isNull()) {
                JsonNode summary = devStatus.get("summary");
                if (summary != null) {
                    JsonNode commit = summary.get("commit");
                    if (commit != null) {
                        commits += getIntValue(commit, "count", 0);
                    }
                    
                    JsonNode pullrequest = summary.get("pullrequest");
                    if (pullrequest != null) {
                        pullRequests += getIntValue(pullrequest, "count", 0);
                    }
                    
                    JsonNode branch = summary.get("branch");
                    if (branch != null) {
                        branches += getIntValue(branch, "count", 0);
                    }
                }
            }
            
            // Set the parsed values
            ticket.setCommitCount(commits);
            ticket.setPullRequestCount(pullRequests);
            ticket.setBranchCount(branches);
            
            if (commits > 0 || pullRequests > 0 || branches > 0) {
                logger.debug("Development data for {}: {} commits, {} PRs, {} branches", 
                           ticket.getKey(), commits, pullRequests, branches);
            }
            
        } catch (Exception e) {
            logger.warn("Failed to parse development data for ticket {}: {}", ticket.getKey(), e.getMessage());
            // Set default values on error
            ticket.setCommitCount(0);
            ticket.setPullRequestCount(0);
            ticket.setBranchCount(0);
        }
    }
    
    /**
     * Extract commit count from development field
     */
    private int extractCommitCount(JsonNode devField) {
        try {
            if (devField.isNumber()) {
                return devField.asInt();
            } else if (devField.isObject()) {
                // Check various possible structures
                JsonNode commits = devField.get("commits");
                if (commits != null) {
                    if (commits.isNumber()) {
                        return commits.asInt();
                    } else if (commits.isArray()) {
                        return commits.size();
                    }
                }
                
                JsonNode count = devField.get("count");
                if (count != null && count.isNumber()) {
                    return count.asInt();
                }
            } else if (devField.isArray()) {
                return devField.size();
            }
        } catch (Exception e) {
            logger.debug("Failed to extract commit count from field: {}", e.getMessage());
        }
        return 0;
    }
    
    /**
     * Extract pull request count from development field
     */
    private int extractPullRequestCount(JsonNode prField) {
        try {
            if (prField.isNumber()) {
                return prField.asInt();
            } else if (prField.isObject()) {
                // Check various possible structures
                JsonNode prs = prField.get("pullrequests");
                if (prs != null) {
                    if (prs.isNumber()) {
                        return prs.asInt();
                    } else if (prs.isArray()) {
                        return prs.size();
                    }
                }
                
                JsonNode count = prField.get("count");
                if (count != null && count.isNumber()) {
                    return count.asInt();
                }
            } else if (prField.isArray()) {
                return prField.size();
            }
        } catch (Exception e) {
            logger.debug("Failed to extract PR count from field: {}", e.getMessage());
        }
        return 0;
    }
    
    private String getTextValue(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        return field != null && !field.isNull() ? field.asText() : null;
    }
    
    private Integer getIntValue(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        return field != null && !field.isNull() ? field.asInt() : null;
    }
    
    private int getIntValue(JsonNode node, String fieldName, int defaultValue) {
        JsonNode field = node.get(fieldName);
        return field != null && !field.isNull() ? field.asInt() : defaultValue;
    }
    
    private LocalDateTime parseDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) {
            return null;
        }
        
        try {
            // Jira typically returns ISO 8601 format: 2023-12-01T10:30:00.000+0000
            return LocalDateTime.parse(dateTimeStr.substring(0, 19), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (Exception e) {
            logger.warn("Failed to parse datetime: {}", dateTimeStr);
            return null;
        }
    }
    
    private String getBasicAuthHeader() {
        String credentials = jiraUsername + ":" + jiraApiToken;
        return Base64.getEncoder().encodeToString(credentials.getBytes());
    }
    
    
    /**
     * Fetch tickets reported by a specific email (for QA bug reporting detection)
     */
    public List<JiraTicket> fetchTicketsByReporter(String reporterEmail, LocalDate startDate, LocalDate endDate) {
        logger.info("Fetching tickets reported by: {} from {} to {}", reporterEmail, startDate, endDate);
        
        if (!configured) {
            logger.warn("Jira not configured, returning mock data for reporter: {}", reporterEmail);
            return generateMockTicketsForReporter(reporterEmail, startDate, endDate);
        }
        
        try {
            String jql = buildReporterJQLQuery(reporterEmail, startDate, endDate);
            logger.debug("Reporter JQL Query: {}", jql);
            
            return executeJiraSearchWithHistory(jql);
            
        } catch (Exception e) {
            logger.error("Failed to fetch tickets by reporter: " + reporterEmail, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Fetch tickets with QA testing comments by a specific email
     */
    public List<JiraTicket> fetchTicketsWithQaComments(String commenterEmail, LocalDate startDate, LocalDate endDate) {
        logger.info("Fetching tickets with QA comments by: {} from {} to {}", commenterEmail, startDate, endDate);
        
        if (!configured) {
            logger.warn("Jira not configured, returning mock data for commenter: {}", commenterEmail);
            return generateMockTicketsWithQaComments(commenterEmail, startDate, endDate);
        }
        
        try {
            // Note: This requires advanced JQL or REST API comment search
            // For now, we'll use a simplified approach and enhance later
            String jql = buildCommentJQLQuery(commenterEmail, startDate, endDate);
            logger.debug("Comment JQL Query: {}", jql);
            
            return executeJiraSearchWithHistory(jql);
            
        } catch (Exception e) {
            logger.error("Failed to fetch tickets with QA comments by: " + commenterEmail, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * NEW METHOD: Fetch tickets that were tested by a specific QA tester using status transition history
     * This is the main method that uses our enhanced status transition history approach
     */
    public List<JiraTicket> fetchTicketsTestedByQaTester(String qaTesterEmail, LocalDate startDate, LocalDate endDate) {
        logger.info("Fetching tickets tested by QA tester: {} from {} to {} using status transition history", 
            qaTesterEmail, startDate, endDate);
        
        if (!configured) {
            logger.warn("Jira not configured, returning mock data for QA tester: {}", qaTesterEmail);
            return generateMockTicketsTestedByQa(qaTesterEmail, startDate, endDate);
        }
        
        try {
            // Build JQL to get all tickets updated in the date range
            // We'll analyze their status transition history to find QA testing activities
            String jql = buildQaTestingHistoryJQLQuery(startDate, endDate);
            logger.debug("QA Testing History JQL Query: {}", jql);
            
            // Fetch tickets with full history
            List<JiraTicket> allTickets = executeJiraSearchWithHistory(jql);
            
            // Filter tickets that were tested by this specific QA tester
            List<JiraTicket> qaTestedTickets = filterTicketsTestedByQaTester(allTickets, qaTesterEmail);
            
            logger.info("Found {} tickets tested by QA tester {} out of {} total tickets analyzed", 
                qaTestedTickets.size(), qaTesterEmail, allTickets.size());
            
            return qaTestedTickets;
            
        } catch (Exception e) {
            logger.error("Failed to fetch tickets tested by QA tester: " + qaTesterEmail, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Build JQL query to fetch tickets for QA testing history analysis
     */
    private String buildQaTestingHistoryJQLQuery(LocalDate startDate, LocalDate endDate) {
        StringBuilder jql = new StringBuilder();
        
        // Get all tickets updated in the date range that might have gone through testing
        jql.append("updated >= \"").append(startDate).append("\"");
        jql.append(" AND updated <= \"").append(endDate).append("\"");
        
        // Focus on tickets that have been through testing-related statuses
        jql.append(" AND (");
        jql.append("status WAS IN (\"Testing\", \"QA\", \"In Testing\", \"Ready for Testing\", \"Test\")");
        jql.append(" OR status IN (\"Testing\", \"QA\", \"In Testing\", \"Ready for Testing\", \"Test\")");
        jql.append(")");
        
        // Order by updated date
        jql.append(" ORDER BY updated DESC");
        
        return jql.toString();
    }
    
    /**
     * Filter tickets to find those tested by a specific QA tester
     * Uses the status transition history we already parse in parseStatusTransitionHistory
     */
    private List<JiraTicket> filterTicketsTestedByQaTester(List<JiraTicket> allTickets, String qaTesterEmail) {
        List<JiraTicket> qaTestedTickets = new ArrayList<>();
        
        for (JiraTicket ticket : allTickets) {
            if (wasTicketTestedByQaTester(ticket, qaTesterEmail)) {
                qaTestedTickets.add(ticket);
                logger.debug("Ticket {} was tested by QA tester {}", ticket.getKey(), qaTesterEmail);
            }
        }
        
        return qaTestedTickets;
    }
    
    /**
     * Check if a ticket was tested by a specific QA tester
     * Uses the QA tester information extracted from status transition history
     */
    private boolean wasTicketTestedByQaTester(JiraTicket ticket, String qaTesterEmail) {
        // Primary check: Use QA tester information from status transition history
        if (ticket.wasTestedByQa() && ticket.getQaTesterId() != null) {
            if (ticket.getQaTesterId().equalsIgnoreCase(qaTesterEmail)) {
                logger.debug("Ticket {} matches QA tester {} from status transition history", 
                    ticket.getKey(), qaTesterEmail);
                return true;
            }
        }
        
        // Fallback check: Current assignee (less accurate but better than nothing)
        if (ticket.getAssigneeEmail() != null && ticket.getAssigneeEmail().equalsIgnoreCase(qaTesterEmail)) {
            logger.debug("Ticket {} matches QA tester {} by current assignee (fallback)", 
                ticket.getKey(), qaTesterEmail);
            return true;
        }
        
        return false;
    }
    
    /**
     * Generate mock tickets tested by QA for testing purposes
     */
    private List<JiraTicket> generateMockTicketsTestedByQa(String qaTesterEmail, LocalDate startDate, LocalDate endDate) {
        List<JiraTicket> mockTickets = new ArrayList<>();
        
        // Generate mock data for known QA tester
        if (qaTesterEmail.contains("simeon.kirkov") || qaTesterEmail.contains("Simeon Kirkov")) {
            JiraTicket qaTicket = new JiraTicket();
            qaTicket.setKey("QAQ-99");
            qaTicket.setSummary("Android - ThinkTrader Mobile Apps Rebranding");
            qaTicket.setStatus("In Testing");
            qaTicket.setPriority("Medium");
            qaTicket.setIssueType("Task");
            qaTicket.setAssigneeName("Simeon Kirkov");
            qaTicket.setAssigneeEmail("simeon.kirkov@company.com");
            qaTicket.setCreated(LocalDateTime.of(2024, 1, 15, 10, 30));
            qaTicket.setUpdated(LocalDateTime.of(2024, 1, 20, 14, 45));
            
            // Set QA tester information from status transition history
            qaTicket.setQaTesterId("simeon.kirkov@company.com");
            qaTicket.setQaTesterName("Simeon Kirkov");
            qaTicket.setTestingStatus("In Testing");
            qaTicket.setTestingDate(LocalDateTime.of(2024, 1, 18, 9, 0));
            
            // Set Jira base URL for generating proper links
            qaTicket.setJiraBaseUrl(jiraBaseUrl != null ? jiraBaseUrl : "https://thinkmarkets.atlassian.net");
            
            mockTickets.add(qaTicket);
            
            logger.info("Generated mock QA tested ticket for: {} with QA info: {}", 
                qaTesterEmail, qaTicket.getQaTestingInfo());
        }
        
        return mockTickets;
    }
    
    /**
     * Build JQL query for tickets reported by a specific user
     */
    private String buildReporterJQLQuery(String reporterEmail, LocalDate startDate, LocalDate endDate) {
        String username = extractUsernameFromEmail(reporterEmail);
        
        StringBuilder jql = new StringBuilder();
        jql.append("(reporter = \"").append(reporterEmail).append("\"");
        jql.append(" OR reporter = \"").append(username).append("\")");
        
        // Add date range
        jql.append(" AND created >= \"").append(startDate).append("\"");
        jql.append(" AND created <= \"").append(endDate).append("\"");
        
        // Order by updated date
        jql.append(" ORDER BY updated DESC");
        
        return jql.toString();
    }
    
    /**
     * Build JQL query for tickets with comments by a specific user
     * Note: This is a simplified approach - full comment search requires more complex queries
     */
    private String buildCommentJQLQuery(String commenterEmail, LocalDate startDate, LocalDate endDate) {
        String username = extractUsernameFromEmail(commenterEmail);
        
        StringBuilder jql = new StringBuilder();
        // This is a basic approach - in practice, you might need to use REST API to search comments
        jql.append("(assignee was \"").append(commenterEmail).append("\"");
        jql.append(" OR assignee was \"").append(username).append("\"");
        jql.append(" OR reporter = \"").append(commenterEmail).append("\"");
        jql.append(" OR reporter = \"").append(username).append("\")");
        
        // Add date range
        jql.append(" AND updated >= \"").append(startDate).append("\"");
        jql.append(" AND updated <= \"").append(endDate).append("\"");
        
        // Focus on tickets that might have QA activity
        jql.append(" AND (status was \"In Testing\" OR status was \"Testing\" OR status was \"QA Review\"");
        jql.append(" OR status = \"Done\" OR status = \"Resolved\" OR status = \"Closed\")");
        
        // Order by updated date
        jql.append(" ORDER BY updated DESC");
        
        return jql.toString();
    }
    
    /**
     * Generate mock tickets for reporter testing
     */
    private List<JiraTicket> generateMockTicketsForReporter(String reporterEmail, LocalDate startDate, LocalDate endDate) {
        List<JiraTicket> mockTickets = new ArrayList<>();
        
        // Check if this is a known QA tester
        if (reporterEmail.toLowerCase().contains("simeon") || 
            reporterEmail.toLowerCase().contains("kirkov")) {
            
            // Generate mock tickets that Simeon Kirkov would report (bugs found during testing)
            JiraTicket bug1 = new JiraTicket();
            bug1.setKey("WTR-4417");
            bug1.setSummary("Live account application is under review msg appear for user with approved accounts");
            bug1.setStatus("Done");
            bug1.setIssueType("Bug");
            bug1.setPriority("High");
            bug1.setAssigneeName("Tsvetozar Barabashki");
            bug1.setReporterName("Simeon Kirkov");
            bug1.setCreated(LocalDateTime.of(2024, 2, 23, 13, 56));
            bug1.setUpdated(LocalDateTime.of(2025, 9, 11, 12, 10));
            // Set Jira base URL for generating proper links
            bug1.setJiraBaseUrl(jiraBaseUrl != null ? jiraBaseUrl : "https://thinkmarkets.atlassian.net");
            mockTickets.add(bug1);
            
            logger.info("Generated {} mock tickets for QA reporter: {}", mockTickets.size(), reporterEmail);
        }
        
        return mockTickets;
    }
    
    /**
     * Generate mock tickets with QA comments
     */
    private List<JiraTicket> generateMockTicketsWithQaComments(String commenterEmail, LocalDate startDate, LocalDate endDate) {
        List<JiraTicket> mockTickets = new ArrayList<>();
        
        // Check if this is a known QA tester
        if (commenterEmail.toLowerCase().contains("simeon") || 
            commenterEmail.toLowerCase().contains("kirkov")) {
            
            // Generate mock tickets that Simeon has tested (added QA comments to)
            JiraTicket testedTicket = new JiraTicket();
            testedTicket.setKey("WTR-4417");
            testedTicket.setSummary("Live account application is under review msg appear for user with approved accounts");
            testedTicket.setStatus("Done");
            testedTicket.setIssueType("Bug");
            testedTicket.setPriority("High");
            testedTicket.setAssigneeName("Tsvetozar Barabashki");
            testedTicket.setReporterName("Simeon Kirkov");
            testedTicket.setCreated(LocalDateTime.of(2024, 2, 23, 13, 56));
            testedTicket.setUpdated(LocalDateTime.of(2025, 9, 11, 12, 10));
            // Set Jira base URL for generating proper links
            testedTicket.setJiraBaseUrl(jiraBaseUrl != null ? jiraBaseUrl : "https://thinkmarkets.atlassian.net");
            mockTickets.add(testedTicket);
            
            logger.info("Generated {} mock tickets with QA comments for: {}", mockTickets.size(), commenterEmail);
        }
        
        return mockTickets;
    }
    
    /**
     * Execute Jira search with history tracking to identify QA testers
     * This method fetches tickets and their status transition history to identify
     * who was assigned during the "Testing" phase
     */
    private List<JiraTicket> executeJiraSearchWithHistory(String jql) throws Exception {
        List<JiraTicket> tickets = new ArrayList<>();
        
        if (!configured) {
            logger.warn("Jira not configured, cannot execute search with history");
            return tickets;
        }
        
        try {
            // Build the search URL with expand=changelog to get status history
            String searchUrl = jiraBaseUrl + "/rest/api/2/search?jql=" + 
                java.net.URLEncoder.encode(jql, "UTF-8") + 
                "&expand=changelog&maxResults=100";
            
            Request request = new Request.Builder()
                .url(searchUrl)
                .header("Authorization", "Basic " + getBasicAuthHeader())
                .header("Accept", "application/json")
                .build();
            
            logger.debug("Executing Jira search with history: {}", searchUrl);
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JsonNode rootNode = objectMapper.readTree(responseBody);
                    
                    if (rootNode.has("issues")) {
                        JsonNode issuesNode = rootNode.get("issues");
                        
                        for (JsonNode issueNode : issuesNode) {
                            JiraTicket ticket = parseJiraTicketWithHistory(issueNode);
                            if (ticket != null) {
                                tickets.add(ticket);
                            }
                        }
                    }
                    
                    logger.info("Successfully fetched {} tickets with history", tickets.size());
                } else {
                    logger.error("Failed to fetch tickets with history. Response code: {}", response.code());
                }
            }
            
        } catch (Exception e) {
            logger.error("Error executing Jira search with history", e);
            throw e;
        }
        
        return tickets;
    }
    
    /**
     * Parse Jira ticket from JSON with status transition history
     * Identifies who was assigned during "Testing" status transitions
     */
    private JiraTicket parseJiraTicketWithHistory(JsonNode issueNode) {
        try {
            JiraTicket ticket = new JiraTicket();
            
            // Parse basic ticket information
            JsonNode fieldsNode = issueNode.get("fields");
            if (fieldsNode != null) {
                ticket.setKey(issueNode.get("key").asText());
                ticket.setSummary(fieldsNode.get("summary").asText());
                
                if (fieldsNode.has("status") && fieldsNode.get("status").has("name")) {
                    ticket.setStatus(fieldsNode.get("status").get("name").asText());
                }
                
                if (fieldsNode.has("priority") && fieldsNode.get("priority").has("name")) {
                    ticket.setPriority(fieldsNode.get("priority").get("name").asText());
                }
                
                if (fieldsNode.has("issuetype") && fieldsNode.get("issuetype").has("name")) {
                    ticket.setIssueType(fieldsNode.get("issuetype").get("name").asText());
                }
                
                // Parse current assignee
                if (fieldsNode.has("assignee") && !fieldsNode.get("assignee").isNull()) {
                    JsonNode assigneeNode = fieldsNode.get("assignee");
                    if (assigneeNode.has("displayName")) {
                        ticket.setAssigneeName(assigneeNode.get("displayName").asText());
                    }
                    if (assigneeNode.has("emailAddress")) {
                        ticket.setAssigneeEmail(assigneeNode.get("emailAddress").asText());
                    }
                }
                
                // Parse dates
                if (fieldsNode.has("created")) {
                    ticket.setCreated(LocalDateTime.parse(fieldsNode.get("created").asText().substring(0, 19)));
                }
                if (fieldsNode.has("updated")) {
                    ticket.setUpdated(LocalDateTime.parse(fieldsNode.get("updated").asText().substring(0, 19)));
                }
            }
            
            // Parse changelog to find QA tester during "Testing" status
            if (issueNode.has("changelog")) {
                parseStatusTransitionHistory(ticket, issueNode.get("changelog"));
            }
            
            // Set Jira base URL for generating proper links
            ticket.setJiraBaseUrl(jiraBaseUrl);
            
            return ticket;
            
        } catch (Exception e) {
            logger.error("Error parsing Jira ticket with history", e);
            return null;
        }
    }
    
    /**
     * Parse status transition history to identify QA tester
     * Looks for transitions TO testing-related statuses using comprehensive regex patterns
     */
    private void parseStatusTransitionHistory(JiraTicket ticket, JsonNode changelogNode) {
        try {
            if (!changelogNode.has("histories")) {
                return;
            }
            
            JsonNode historiesNode = changelogNode.get("histories");
            String qaTesterId = null;
            String qaTesterName = null;
            String testingStatus = null;
            
            for (JsonNode historyNode : historiesNode) {
                if (!historyNode.has("items")) {
                    continue;
                }
                
                // Check if this history entry contains a status change TO testing
                JsonNode itemsNode = historyNode.get("items");
                boolean isTestingTransition = false;
                String currentAssignee = null;
                String currentAssigneeName = null;
                
                for (JsonNode itemNode : itemsNode) {
                    String fieldName = itemNode.get("field").asText();
                    
                    // Check for status transitions to testing-related statuses
                    if ("status".equals(fieldName)) {
                        String toStatus = itemNode.get("toString").asText();
                        if (isTestingRelatedStatus(toStatus)) {
                            isTestingTransition = true;
                            testingStatus = toStatus;
                            logger.debug("Found testing status transition for {}: {} -> {}", 
                                ticket.getKey(), itemNode.get("fromString").asText(), toStatus);
                        }
                    }
                    
                    // Check for assignee changes during the same history entry
                    if ("assignee".equals(fieldName)) {
                        currentAssignee = itemNode.get("toString").asText();
                        // Extract email from assignee string if present (format: "Display Name (email)")
                        if (currentAssignee != null && currentAssignee.contains("(") && currentAssignee.contains(")")) {
                            int emailStart = currentAssignee.lastIndexOf("(");
                            int emailEnd = currentAssignee.lastIndexOf(")");
                            if (emailStart > 0 && emailEnd > emailStart) {
                                currentAssigneeName = currentAssignee.substring(0, emailStart).trim();
                                currentAssignee = currentAssignee.substring(emailStart + 1, emailEnd);
                            }
                        } else {
                            currentAssigneeName = currentAssignee;
                        }
                        logger.debug("Found assignee change for {}: assigned to {}", 
                            ticket.getKey(), currentAssignee);
                    }
                }
                
                // If this was a transition to testing, capture the assignee or transition author
                if (isTestingTransition) {
                    // Priority 1: Use assignee from the same history entry (most accurate)
                    if (currentAssignee != null) {
                        qaTesterId = currentAssignee;
                        qaTesterName = currentAssigneeName != null ? currentAssigneeName : currentAssignee;
                        logger.info("Found QA tester from assignee change for {}: {} ({}) - Status: {}", 
                            ticket.getKey(), qaTesterName, qaTesterId, testingStatus);
                        break;
                    }
                    
                    // Priority 2: Use transition author as fallback
                    if (historyNode.has("author")) {
                        JsonNode authorNode = historyNode.get("author");
                        if (authorNode.has("displayName")) {
                            qaTesterName = authorNode.get("displayName").asText();
                        }
                        if (authorNode.has("emailAddress")) {
                            qaTesterId = authorNode.get("emailAddress").asText();
                        }
                        logger.debug("Found QA tester from transition author for {}: {} ({}) - Status: {}", 
                            ticket.getKey(), qaTesterName, qaTesterId, testingStatus);
                        // Don't break here, continue looking for assignee changes
                    }
                }
            }
            
            // Store QA tester information in ticket using the new fields
            if (qaTesterName != null && qaTesterId != null) {
                ticket.setQaTesterId(qaTesterId);
                ticket.setQaTesterName(qaTesterName);
                ticket.setTestingStatus(testingStatus);
                // TODO: Set testingDate from the history entry timestamp
                
                logger.info("Ticket {} was tested by QA: {} ({}) during status: {}", 
                    ticket.getKey(), qaTesterName, qaTesterId, testingStatus);
            }
            
        } catch (Exception e) {
            logger.error("Error parsing status transition history for ticket: " + ticket.getKey(), e);
        }
    }
    
    /**
     * Comprehensive check for testing-related statuses using regex patterns
     * Covers all possible variations of testing statuses in Jira
     */
    private boolean isTestingRelatedStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return false;
        }
        
        String normalizedStatus = status.toLowerCase().trim();
        
        // Comprehensive regex patterns for QA testing-related statuses only
        String[] testingPatterns = {
            // Direct testing keywords
            ".*\\btest(ing)?\\b.*",           // testing, test, tests
            ".*\\bqa\\b.*",                   // qa, QA
            ".*\\bquality\\s*assurance\\b.*", // quality assurance
            
            // Verification and validation (QA specific)
            ".*\\bverif(y|ication)\\b.*",     // verify, verification
            ".*\\bvalidat(e|ion)\\b.*",       // validate, validation
            
            // Ready for testing variations
            ".*\\bready\\s*for\\s*test.*",    // ready for test, ready for testing
            ".*\\bpending\\s*test.*",         // pending test, pending testing
            ".*\\bawaiting\\s*test.*",        // awaiting test, awaiting testing
            
            // Testing phases
            ".*\\bunit\\s*test.*",            // unit test, unit testing
            ".*\\bintegration\\s*test.*",     // integration test, integration testing
            ".*\\bsystem\\s*test.*",          // system test, system testing
            ".*\\bacceptance\\s*test.*",      // acceptance test, acceptance testing
            ".*\\bregression\\s*test.*",      // regression test, regression testing
            ".*\\bsmoke\\s*test.*",           // smoke test, smoke testing
            ".*\\bsanity\\s*test.*",          // sanity test, sanity testing
            
            // Testing completion states
            ".*\\btested\\b.*",               // tested
            ".*\\btest\\s*complete.*",        // test complete, test completed
            ".*\\btest\\s*pass.*",            // test passed, test pass
            ".*\\btest\\s*fail.*",            // test failed, test fail
            
            // Common Jira testing status variations
            ".*\\bin\\s*test.*",              // in test, in testing
            ".*\\bunder\\s*test.*",           // under test, under testing
            ".*\\bbeing\\s*test.*",           // being tested
            ".*\\btest\\s*in\\s*progress.*",  // test in progress
            
            // Bug/defect related (QA activities)
            ".*\\bbug\\s*verification.*",     // bug verification
            ".*\\bdefect\\s*verification.*",  // defect verification
            ".*\\bretesting.*"                // retesting
        };
        
        // Check against all patterns
        for (String pattern : testingPatterns) {
            if (normalizedStatus.matches(pattern)) {
                logger.debug("Status '{}' matched testing pattern: {}", status, pattern);
                return true;
            }
        }
        
        logger.debug("Status '{}' did not match any testing patterns", status);
        return false;
    }
    
    // Legacy methods for backward compatibility
    public void fetchTaskMetrics(String username) {
        logger.info("Fetching Jira task metrics for: {}", username);
        // This could call fetchTicketsByEmail with a default date range
    }
    
    public void fetchSprintData(String username) {
        logger.info("Fetching Jira sprint data for: {}", username);
        // This could be extended to fetch sprint-specific data
    }
}
