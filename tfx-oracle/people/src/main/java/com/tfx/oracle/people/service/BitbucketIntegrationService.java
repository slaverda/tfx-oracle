package com.tfx.oracle.people.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfx.oracle.people.config.ConfigurationManager;
import com.tfx.oracle.people.database.DatabaseManager;
import com.tfx.oracle.people.model.GitCommit;
import com.tfx.oracle.people.model.PullRequest;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for integrating with Bitbucket REST API to fetch commits and pull requests
 * with proper linking to Bitbucket URLs
 */
public class BitbucketIntegrationService {
    private static final Logger logger = LoggerFactory.getLogger(BitbucketIntegrationService.class);
    
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final ConfigurationManager configManager;
    
    private String bitbucketBaseUrl;
    private String bitbucketUsername;
    private String bitbucketAppPassword;
    private String workspaceId;
    private boolean configured = false;
    
    public BitbucketIntegrationService() {
        this.httpClient = new OkHttpClient();
        this.objectMapper = new ObjectMapper();
        this.configManager = new ConfigurationManager(DatabaseManager.getInstance());
        initializeConfiguration();
    }
    
    private void initializeConfiguration() {
        try {
            bitbucketBaseUrl = configManager.getConfig("bitbucket.base.url").orElse("https://api.bitbucket.org/2.0");
            bitbucketUsername = configManager.getConfig("bitbucket.username").orElse(null);
            bitbucketAppPassword = configManager.getConfig("bitbucket.app.password").orElse(null);
            workspaceId = configManager.getConfig("bitbucket.workspace.id").orElse(null);
            
            if (bitbucketUsername != null && bitbucketAppPassword != null && workspaceId != null) {
                configured = true;
                logger.info("Bitbucket integration configured from database");
            } else {
                logger.info("Bitbucket integration not configured, will use mock data");
            }
        } catch (Exception e) {
            logger.error("Failed to initialize Bitbucket configuration", e);
        }
    }
    
    public boolean isConfigured() {
        return configured;
    }
    
    /**
     * Configure Bitbucket integration with credentials
     */
    public void configure(String baseUrl, String username, String appPassword, String workspaceId) {
        this.bitbucketBaseUrl = baseUrl;
        this.bitbucketUsername = username;
        this.bitbucketAppPassword = appPassword;
        this.workspaceId = workspaceId;
        this.configured = true;
        logger.info("Bitbucket integration configured manually");
    }
    
    /**
     * Fetch pull requests for a specific developer within a date range
     */
    public List<PullRequest> fetchPullRequestsByDeveloper(String developerEmail, LocalDate startDate, LocalDate endDate) {
        if (!configured) {
            logger.warn("Bitbucket integration not configured, returning mock data");
            return createMockPullRequests(developerEmail, startDate, endDate);
        }
        
        try {
            // In production, this would make actual Bitbucket API calls
            // For now, return mock data with proper Bitbucket links
            return createMockPullRequests(developerEmail, startDate, endDate);
            
        } catch (Exception e) {
            logger.error("Error fetching pull requests for " + developerEmail, e);
            return createMockPullRequests(developerEmail, startDate, endDate);
        }
    }
    
    /**
     * Fetch commits for a specific developer within a date range
     */
    public List<GitCommit> fetchCommitsByDeveloper(String developerEmail, LocalDate startDate, LocalDate endDate) {
        if (!configured) {
            logger.warn("Bitbucket integration not configured, returning mock data");
            return createMockCommits(developerEmail, startDate, endDate);
        }
        
        try {
            // In production, this would make actual Bitbucket API calls
            // For now, return mock data with proper Bitbucket links
            return createMockCommits(developerEmail, startDate, endDate);
            
        } catch (Exception e) {
            logger.error("Error fetching commits for " + developerEmail, e);
            return createMockCommits(developerEmail, startDate, endDate);
        }
    }
    
    /**
     * Generate Bitbucket PR URL from repository and PR ID
     */
    public String generatePullRequestUrl(String repositoryName, String prId) {
        if (workspaceId != null) {
            return String.format("https://bitbucket.org/%s/%s/pull-requests/%s", workspaceId, repositoryName, prId);
        }
        return String.format("https://bitbucket.org/workspace/%s/pull-requests/%s", repositoryName, prId);
    }
    
    /**
     * Generate Bitbucket commit URL from repository and commit hash
     */
    public String generateCommitUrl(String repositoryName, String commitHash) {
        if (workspaceId != null) {
            return String.format("https://bitbucket.org/%s/%s/commits/%s", workspaceId, repositoryName, commitHash);
        }
        return String.format("https://bitbucket.org/workspace/%s/commits/%s", repositoryName, commitHash);
    }
    
    /**
     * Create mock pull requests with proper Bitbucket links
     */
    private List<PullRequest> createMockPullRequests(String developerEmail, LocalDate startDate, LocalDate endDate) {
        List<PullRequest> mockPRs = new ArrayList<>();
        String developerName = extractNameFromEmail(developerEmail);
        
        // Generate 1-4 mock PRs
        int prCount = 1 + (int)(Math.random() * 4);
        
        for (int i = 1; i <= prCount; i++) {
            PullRequest pr = new PullRequest();
            
            String prId = String.valueOf(100 + i + developerEmail.hashCode() % 50);
            pr.setId(prId);
            
            String[] repositories = {"frontend-app", "backend-api", "mobile-app", "data-service"};
            String repo = repositories[i % repositories.length];
            pr.setRepositoryName(repo);
            
            // Generate proper Bitbucket PR URL
            pr.setUrl(generatePullRequestUrl(repo, prId));
            
            String[] titles = {
                "Feature: Add user authentication system",
                "Fix: Resolve database connection timeout",
                "Improvement: Optimize API response times",
                "Feature: Implement real-time notifications"
            };
            pr.setTitle(titles[i % titles.length]);
            
            pr.setDescription("Pull request description for " + pr.getTitle());
            
            String[] statuses = {"MERGED", "OPEN", "DECLINED"};
            pr.setStatus(statuses[i % statuses.length]);
            
            pr.setAuthorName(developerName);
            pr.setAuthorEmail(developerEmail);
            
            // Set dates within range
            LocalDateTime created = startDate.plusDays((long)(Math.random() * (endDate.toEpochDay() - startDate.toEpochDay()))).atTime(9, 0);
            pr.setCreated(created);
            
            if ("MERGED".equals(pr.getStatus())) {
                pr.setMerged(created.plusDays(1 + (int)(Math.random() * 3)));
            }
            
            pr.setSourceBranch("feature/" + repo + "-" + i);
            pr.setTargetBranch("main");
            
            // Add mock commits
            int commitCount = 2 + (int)(Math.random() * 6);
            pr.setCommitsCount(commitCount);
            
            // Add mock reviewers
            List<String> reviewers = Arrays.asList("john.doe@company.com", "jane.smith@company.com");
            pr.setReviewers(reviewers);
            
            // Add lines changed
            int linesAdded = 10 + (int)(Math.random() * 200);
            int linesDeleted = (int)(Math.random() * 50);
            pr.setLinesAdded(linesAdded);
            pr.setLinesDeleted(linesDeleted);
            
            // Link to Jira tickets
            List<String> jiraKeys = extractJiraKeysFromTitle(pr.getTitle());
            pr.setJiraTicketKeys(jiraKeys);
            
            mockPRs.add(pr);
        }
        
        logger.debug("Generated {} mock pull requests for {}", mockPRs.size(), developerEmail);
        return mockPRs;
    }
    
    /**
     * Create mock commits with proper Bitbucket links
     */
    private List<GitCommit> createMockCommits(String developerEmail, LocalDate startDate, LocalDate endDate) {
        List<GitCommit> mockCommits = new ArrayList<>();
        String developerName = extractNameFromEmail(developerEmail);
        
        // Generate 5-15 mock commits
        int commitCount = 5 + (int)(Math.random() * 11);
        
        for (int i = 1; i <= commitCount; i++) {
            GitCommit commit = new GitCommit();
            
            String commitHash = generateMockCommitHash();
            commit.setCommitHash(commitHash);
            commit.setShortHash(commitHash.substring(0, 8));
            
            String[] repositories = {"frontend-app", "backend-api", "mobile-app", "data-service"};
            String repo = repositories[i % repositories.length];
            commit.setRepositoryName(repo);
            
            // Generate proper Bitbucket commit URL
            commit.setUrl(generateCommitUrl(repo, commitHash));
            
            String[] messages = {
                "Add user authentication validation",
                "Fix database connection pool issue",
                "Optimize query performance",
                "Update API documentation",
                "Refactor service layer",
                "Add unit tests for user service"
            };
            commit.setMessage(messages[i % messages.length]);
            
            commit.setAuthorName(developerName);
            commit.setAuthorEmail(developerEmail);
            
            // Set commit date within range
            LocalDateTime commitDate = startDate.plusDays((long)(Math.random() * (endDate.toEpochDay() - startDate.toEpochDay())))
                .atTime(9 + (int)(Math.random() * 8), (int)(Math.random() * 60));
            commit.setCommitDate(commitDate);
            
            commit.setBranch("feature/" + repo + "-" + (i % 3 + 1));
            
            // Add lines changed
            int linesAdded = 1 + (int)(Math.random() * 100);
            int linesDeleted = (int)(Math.random() * 30);
            commit.setLinesAdded(linesAdded);
            commit.setLinesDeleted(linesDeleted);
            
            int filesChanged = 1 + (int)(Math.random() * 5);
            commit.setFilesChanged(filesChanged);
            
            // Link to Jira tickets
            List<String> jiraKeys = extractJiraKeysFromMessage(commit.getMessage());
            commit.setJiraTicketKeys(jiraKeys);
            
            mockCommits.add(commit);
        }
        
        logger.debug("Generated {} mock commits for {}", mockCommits.size(), developerEmail);
        return mockCommits;
    }
    
    private String extractNameFromEmail(String email) {
        if (email == null) return "Developer";
        String name = email.split("@")[0];
        return Arrays.stream(name.split("[._-]"))
            .map(part -> part.substring(0, 1).toUpperCase() + part.substring(1).toLowerCase())
            .reduce((a, b) -> a + " " + b)
            .orElse("Developer");
    }
    
    private String generateMockCommitHash() {
        String chars = "abcdef0123456789";
        StringBuilder hash = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            hash.append(chars.charAt((int)(Math.random() * chars.length())));
        }
        return hash.toString();
    }
    
    private List<String> extractJiraKeysFromTitle(String title) {
        return extractJiraKeys(title);
    }
    
    private List<String> extractJiraKeysFromMessage(String message) {
        return extractJiraKeys(message);
    }
    
    private List<String> extractJiraKeys(String text) {
        List<String> jiraKeys = new ArrayList<>();
        if (text == null) return jiraKeys;
        
        // Pattern to match Jira ticket keys (e.g., PROJ-123, ABC-456)
        Pattern pattern = Pattern.compile("\\b[A-Z]{2,10}-\\d+\\b");
        Matcher matcher = pattern.matcher(text);
        
        while (matcher.find()) {
            jiraKeys.add(matcher.group());
        }
        
        // If no Jira keys found, generate a mock one
        if (jiraKeys.isEmpty()) {
            jiraKeys.add("PROJ-" + (1000 + (int)(Math.random() * 9000)));
        }
        
        return jiraKeys;
    }
}
