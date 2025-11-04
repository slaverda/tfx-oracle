package com.tfx.oracle.people.service;

import com.tfx.oracle.people.model.Developer;
import com.tfx.oracle.people.model.DeveloperMetrics;
import com.tfx.oracle.people.database.DatabaseManager;
import com.tfx.oracle.people.database.DeveloperDao;
import com.tfx.oracle.people.database.DeveloperMetricsDao;
import com.tfx.oracle.people.config.ConfigurationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.ArrayList;
import java.util.Optional;

public class PeopleMetricsService {

    private static final Logger logger = LoggerFactory.getLogger(PeopleMetricsService.class);
    
    private final List<Developer> mockDevelopers;
    private final JiraIntegrationService jiraIntegrationService;
    private final BitbucketIntegrationService bitbucketIntegrationService;
    private final SonarQubeIntegrationService sonarQubeIntegrationService;
    private final BambooHrIntegrationService bambooHrIntegrationService;
    
    // Database components
    private final DatabaseManager databaseManager;
    private final DeveloperDao developerDao;
    private final DeveloperMetricsDao metricsDao;
    private final ConfigurationManager configManager;
    private final CacheService cacheService;

    public PeopleMetricsService() {
        this.mockDevelopers = new ArrayList<>();
        this.jiraIntegrationService = new JiraIntegrationService();
        this.bitbucketIntegrationService = new BitbucketIntegrationService();
        this.sonarQubeIntegrationService = new SonarQubeIntegrationService();
        this.bambooHrIntegrationService = new BambooHrIntegrationService();
        
        // Initialize database components
        this.databaseManager = DatabaseManager.getInstance();
        this.developerDao = new DeveloperDao(databaseManager);
        this.metricsDao = new DeveloperMetricsDao(databaseManager);
        this.configManager = new ConfigurationManager(databaseManager);
        this.cacheService = new CacheService();
        
        initializeServices();
        loadDevelopersFromDatabase();
    }
    
    private void initializeServices() {
        // Configure BambooHR if credentials are available
        if (configManager.isBambooHRConfigured()) {
            String apiKey = configManager.getBambooHRApiKey().orElse("");
            String companyDomain = configManager.getBambooHRCompanyDomain().orElse("");
            String managerId = configManager.getBambooHRManagerId().orElse("");
            
            bambooHrIntegrationService.configure(apiKey, companyDomain, managerId);
            logger.info("BambooHR integration configured");
        } else {
            logger.info("BambooHR not configured, using mock data");
        }
    }
    
    private void loadDevelopersFromDatabase() {
        try {
            // Smart caching strategy: only sync from BambooHR if cache is stale
            if (configManager.isBambooHRConfigured()) {
                logger.info("BambooHR is configured, checking cache staleness...");
                boolean employeeCacheStale = cacheService.isCacheStale(CacheService.BAMBOO_HR_EMPLOYEES_CACHE);
                boolean timeoffCacheStale = cacheService.isCacheStale(CacheService.BAMBOO_HR_TIMEOFF_CACHE);
                
                logger.info("Cache staleness check results: employees={}, timeoff={}", employeeCacheStale, timeoffCacheStale);
                
                if (employeeCacheStale || timeoffCacheStale) {
                    logger.info("BambooHR cache is stale (employees={}, timeoff={}), syncing fresh data...", employeeCacheStale, timeoffCacheStale);
                    List<Developer> bambooHRDevelopers = syncDevelopersFromBambooHR();
                    if (!bambooHRDevelopers.isEmpty()) {
                        logger.info("Successfully synced {} developers from BambooHR", bambooHRDevelopers.size());
                        return; // Exit early since we have fresh data from BambooHR
                    } else {
                        logger.warn("BambooHR sync returned no developers, falling back to database");
                    }
                } else {
                    logger.info("BambooHR cache is fresh, loading from database for fast startup");
                }
            }
            
            // Load from database (fast path)
            List<Developer> dbDevelopers = developerDao.findAll();
            if (dbDevelopers.isEmpty()) {
                logger.info("No developers found in database, initializing with mock data");
                initializeMockDevelopers();
            } else {
                logger.info("Loaded {} developers from database (cached)", dbDevelopers.size());
                
                // If BambooHR is configured but only time-off cache is stale, refresh just time-off data
                if (configManager.isBambooHRConfigured() && 
                    !cacheService.isCacheStale(CacheService.BAMBOO_HR_EMPLOYEES_CACHE) &&
                    cacheService.isCacheStale(CacheService.BAMBOO_HR_TIMEOFF_CACHE)) {
                    
                    logger.info("Refreshing only time-off data (employee cache is fresh)");
                    refreshTimeOffStatusForDevelopers(dbDevelopers);
                }
            }
        } catch (Exception e) {
            logger.error("Failed to load developers from database, using mock data", e);
            initializeMockDevelopers();
        }
    }

    public List<Developer> getAllDevelopers() {
        try {
            List<Developer> dbDevelopers = developerDao.findAll();
            if (!dbDevelopers.isEmpty()) {
                logger.debug("Returning {} developers from database", dbDevelopers.size());
                
                // Refresh time-off status for existing developers if BambooHR is configured
                if (configManager.isBambooHRConfigured()) {
                    logger.info("Refreshing time-off status for existing developers...");
                    refreshTimeOffStatusForDevelopers(dbDevelopers);
                }
                
                return dbDevelopers;
            } else {
                logger.debug("No developers in database, returning {} mock developers", mockDevelopers.size());
                return new ArrayList<>(mockDevelopers);
            }
        } catch (Exception e) {
            logger.error("Failed to load developers from database, falling back to mock data", e);
            return new ArrayList<>(mockDevelopers);
        }
    }
    
    /**
     * Refresh time-off status for existing developers from BambooHR
     */
    private void refreshTimeOffStatusForDevelopers(List<Developer> developers) {
        try {
            logger.info("Refreshing time-off status for {} developers", developers.size());
            long startTime = System.currentTimeMillis();
            
            // Use the BambooHR integration to get fresh time-off data
            Map<String, BambooHrIntegrationService.TimeOffStatus> timeOffData = bambooHrIntegrationService.fetchTimeOffData();
            
            boolean hasUpdates = false;
            for (Developer developer : developers) {
                BambooHrIntegrationService.TimeOffStatus timeOffStatus = timeOffData.get(developer.getEmployeeId());
                if (timeOffStatus != null) {
                    // Update the developer's status if it has changed
                    if (!timeOffStatus.status.equals(developer.getCurrentStatus()) || 
                        !java.util.Objects.equals(timeOffStatus.endDate, developer.getStatusUntil())) {
                        
                        developer.setCurrentStatus(timeOffStatus.status);
                        developer.setStatusUntil(timeOffStatus.endDate);
                        hasUpdates = true;
                        
                        logger.info("Updated time-off status for {}: {} until {}", 
                                   developer.getName(), timeOffStatus.status, timeOffStatus.endDate);
                    }
                } else {
                    // No active time-off, set to office if not already
                    if (!Developer.EmployeeStatus.OFFICE.equals(developer.getCurrentStatus())) {
                        developer.setCurrentStatus(Developer.EmployeeStatus.OFFICE);
                        developer.setStatusUntil(null);
                        hasUpdates = true;
                        logger.debug("Set {} status to Office (no active time-off)", developer.getName());
                    }
                }
            }
            
            // Save updates to database if there were changes
            if (hasUpdates) {
                developerDao.saveAll(developers);
                logger.info("Saved updated time-off statuses to database");
            }
            
            // Update time-off cache metadata
            long syncDuration = System.currentTimeMillis() - startTime;
            cacheService.updateCacheMetadata(CacheService.BAMBOO_HR_TIMEOFF_CACHE, syncDuration, developers.size());
            
        } catch (Exception e) {
            logger.error("Failed to refresh time-off status for developers", e);
        }
    }
    
    /**
     * Force refresh of all BambooHR data (for manual refresh button)
     */
    public List<Developer> forceRefreshFromBambooHR() {
        logger.info("Force refreshing all data from BambooHR...");
        
        // Invalidate all caches to force fresh sync
        cacheService.invalidateCache(CacheService.BAMBOO_HR_EMPLOYEES_CACHE);
        cacheService.invalidateCache(CacheService.BAMBOO_HR_TIMEOFF_CACHE);
        
        // Perform full sync
        return syncDevelopersFromBambooHR();
    }

    public List<Developer> getTopPerformers() {
        return mockDevelopers.stream()
                .filter(dev -> dev.getQuarterlyScore() != null)
                .sorted((d1, d2) -> Double.compare(d2.getQuarterlyScore(), d1.getQuarterlyScore()))
                .toList();
    }

    public Developer updateDeveloperMetrics(Long developerId) {
        Developer developer = mockDevelopers.stream()
                .filter(dev -> dev.getId().equals(developerId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Developer not found"));

        // Update quarterly score based on latest metrics
        calculateQuarterlyScore(developer);
        developer.setLastUpdated(LocalDateTime.now());
        
        return developer;
    }
    
    /**
     * Update developer team assignment and category
     */
    public Developer updateDeveloperTeamAssignment(Long developerId, String teamName, 
                                                   Developer.DeveloperCategory category) {
        Developer developer = null;
        
        // First try to find in database
        try {
            Optional<Developer> dbDeveloper = developerDao.findById(developerId);
            if (dbDeveloper.isPresent()) {
                developer = dbDeveloper.get();
                logger.debug("Found developer in database: {}", developer.getName());
            }
        } catch (Exception e) {
            logger.warn("Failed to find developer in database, checking mock data", e);
        }
        
        // If not found in database, try mock developers
        if (developer == null) {
            developer = mockDevelopers.stream()
                    .filter(dev -> dev.getId().equals(developerId))
                    .findFirst()
                    .orElse(null);
            if (developer != null) {
                logger.debug("Found developer in mock data: {}", developer.getName());
            }
        }
        
        if (developer == null) {
            throw new RuntimeException("Developer not found with ID: " + developerId);
        }
        
        // Update the developer's team assignment
        developer.setTeamName(teamName);
        developer.setCategory(category);
        developer.setLastUpdated(LocalDateTime.now());
        
        // Save to database
        try {
            developerDao.save(developer);
            logger.info("Successfully updated team assignment for developer: {} to team: {}, category: {}", 
                       developer.getName(), developer.getEffectiveTeamName(), category);
        } catch (Exception e) {
            logger.error("Failed to save team assignment to database for developer: {}", developer.getName(), e);
            // Still return the updated developer even if database save failed
        }
        
        return developer;
    }
    
    /**
     * Get developers by category (Frontend/Backend)
     */
    public List<Developer> getDevelopersByCategory(Developer.DeveloperCategory category) {
        return getAllDevelopers().stream()
                .filter(dev -> dev.getCategory() == category)
                .toList();
    }
    
    /**
     * Get developers by team name
     */
    public List<Developer> getDevelopersByTeam(String teamName) {
        return getAllDevelopers().stream()
                .filter(dev -> teamName.equals(dev.getTeamName()))
                .toList();
    }
    
    /**
     * Get all unique team names
     */
    public List<String> getAllTeamNames() {
        return getAllDevelopers().stream()
                .map(Developer::getTeamName)
                .filter(name -> name != null && !name.trim().isEmpty())
                .distinct()
                .sorted()
                .toList();
    }

    public DeveloperMetrics getDeveloperMetricsForDate(Long developerId, LocalDate date) {
        try {
            Optional<DeveloperMetrics> metrics = metricsDao.findByDeveloperAndDate(developerId, date);
            if (metrics.isPresent()) {
                return metrics.get();
            }
        } catch (Exception e) {
            logger.error("Failed to load metrics from database for developer {} on date {}", developerId, date, e);
        }
        
        // Fallback to mock data if not found in database
        Developer developer = mockDevelopers.stream()
                .filter(dev -> dev.getId().equals(developerId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Developer not found"));
        
        return generateMockMetrics(developer, date);
    }

    public void refreshAllMetrics() {
        // First, try to sync fresh data from BambooHR if configured
        if (configManager.isBambooHRConfigured()) {
            logger.info("Refreshing data from BambooHR...");
            List<Developer> bambooHRDevelopers = syncDevelopersFromBambooHR();
            if (!bambooHRDevelopers.isEmpty()) {
                logger.info("Successfully refreshed {} developers from BambooHR", bambooHRDevelopers.size());
                // Update quarterly scores for the fresh data
                for (Developer developer : bambooHRDevelopers) {
                    calculateQuarterlyScore(developer);
                    developer.setLastUpdated(LocalDateTime.now());
                }
                return;
            } else {
                logger.warn("BambooHR refresh returned no developers, updating existing data");
            }
        }
        
        // Fallback: update existing data (mock or database)
        List<Developer> allDevelopers = getAllDevelopers();
        for (Developer developer : allDevelopers) {
            calculateQuarterlyScore(developer);
            developer.setLastUpdated(LocalDateTime.now());
            
            // Try to save updated developer to database
            try {
                developerDao.save(developer);
            } catch (Exception e) {
                logger.warn("Failed to save updated developer to database: {}", developer.getName(), e);
            }
        }
        
        // Also update mock developers if they exist
        for (Developer developer : mockDevelopers) {
            calculateQuarterlyScore(developer);
            developer.setLastUpdated(LocalDateTime.now());
        }
    }

    private void initializeMockDevelopers() {
        List<Developer> developers = Arrays.asList(
            createMockDeveloper("Alice Johnson", "alice.johnson@tfx.com", Developer.DeveloperRole.SENIOR_DEVELOPER, "Backend Team"),
            createMockDeveloper("Bob Smith", "bob.smith@tfx.com", Developer.DeveloperRole.REGULAR_DEVELOPER, "Frontend Team"),
            createMockDeveloper("Carol Davis", "carol.davis@tfx.com", Developer.DeveloperRole.LEAD_DEVELOPER, "Full Stack Team"),
            createMockDeveloper("David Wilson", "david.wilson@tfx.com", Developer.DeveloperRole.JUNIOR_DEVELOPER, "Backend Team"),
            createMockDeveloper("Eva Martinez", "eva.martinez@tfx.com", Developer.DeveloperRole.SENIOR_DEVELOPER, "DevOps Team"),
            createMockDeveloper("Frank Brown", "frank.brown@tfx.com", Developer.DeveloperRole.REGULAR_DEVELOPER, "QA Team"),
            createMockDeveloper("Grace Lee", "grace.lee@tfx.com", Developer.DeveloperRole.LEAD_DEVELOPER, "Full Stack Team"),
            createMockDeveloper("Henry Taylor", "henry.taylor@tfx.com", Developer.DeveloperRole.REGULAR_DEVELOPER, "Mobile Team")
        );

        // Assign mock IDs and initialize scores
        long id = 1L;
        for (Developer developer : developers) {
            developer.setId(id++);
            calculateQuarterlyScore(developer);
            mockDevelopers.add(developer);
        }
        
        // Add some developers with custom team names for demonstration
        Developer customTeamDev1 = createMockDeveloper("Sarah Connor", "sarah.connor@tfx.com", 
                                                      Developer.DeveloperRole.SENIOR_DEVELOPER, "Platform Team");
        customTeamDev1.setId(9L);
        customTeamDev1.setCategory(Developer.DeveloperCategory.BACKEND);
        calculateQuarterlyScore(customTeamDev1);
        mockDevelopers.add(customTeamDev1);
        
        Developer customTeamDev2 = createMockDeveloper("John Connor", "john.connor@tfx.com", 
                                                      Developer.DeveloperRole.REGULAR_DEVELOPER, "Platform Team");
        customTeamDev2.setId(10L);
        customTeamDev2.setCategory(Developer.DeveloperCategory.FRONTEND);
        calculateQuarterlyScore(customTeamDev2);
        mockDevelopers.add(customTeamDev2);
    }

    private Developer createMockDeveloper(String name, String email, Developer.DeveloperRole role, String teamName) {
        Developer developer = new Developer(name, email, role, teamName);
        Random random = new Random();
        
        // Parse the name into first and last name for proper handling
        String[] nameParts = name.split(" ", 2);
        if (nameParts.length >= 1) {
            developer.setFirstName(nameParts[0]);
        }
        if (nameParts.length >= 2) {
            developer.setLastName(nameParts[1]);
        }
        // The setFirstName and setLastName methods will automatically update the full name
        
        developer.setJiraUsername(name.toLowerCase().replace(" ", "."));
        developer.setBitbucketUsername(name.toLowerCase().replace(" ", "."));
        developer.setSonarqubeUsername(name.toLowerCase().replace(" ", "."));
        developer.setBambooEmployeeId("EMP" + String.format("%04d", random.nextInt(9999)));
        
        // Enhanced employee information for better testing
        addEnhancedMockData(developer, name, random);
        
        return developer;
    }
    
    private void addEnhancedMockData(Developer developer, String name, Random random) {
        // Sample locations and corresponding data
        String[][] locationData = {
            {"Sofia, Bulgaria", "Europe/Sofia", "+359 88 123 4567", "Product Development"},
            {"Berlin, Germany", "Europe/Berlin", "+49 30 12345678", "Engineering"},
            {"London, UK", "Europe/London", "+44 20 1234 5678", "Product Development"},
            {"New York, USA", "America/New_York", "+1 212 555 0123", "Engineering"},
            {"San Francisco, USA", "America/Los_Angeles", "+1 415 555 0456", "Product Development"},
            {"Toronto, Canada", "America/Toronto", "+1 416 555 0789", "Engineering"},
            {"Amsterdam, Netherlands", "Europe/Amsterdam", "+31 20 123 4567", "Product Development"},
            {"Sydney, Australia", "Australia/Sydney", "+61 2 1234 5678", "Engineering"}
        };
        
        // Randomly assign location data
        String[] selectedLocation = locationData[random.nextInt(locationData.length)];
        developer.setLocation(selectedLocation[0]);
        developer.setTimezone(selectedLocation[1]);
        developer.setPhoneNumber(selectedLocation[2]);
        developer.setDivision(selectedLocation[3]);
        
        // Assign realistic employee status with some variety
        Developer.EmployeeStatus[] statuses = Developer.EmployeeStatus.values();
        int statusChoice = random.nextInt(100);
        
        if (statusChoice < 70) {
            // 70% chance of being in office
            developer.setCurrentStatus(Developer.EmployeeStatus.OFFICE);
        } else if (statusChoice < 85) {
            // 15% chance of working from home
            developer.setCurrentStatus(Developer.EmployeeStatus.WFH);
        } else if (statusChoice < 95) {
            // 10% chance of being on vacation
            developer.setCurrentStatus(Developer.EmployeeStatus.VACATION);
            // Set return date 1-7 days from now
            developer.setStatusUntil(LocalDate.now().plusDays(1 + random.nextInt(7)));
        } else {
            // 5% chance of other status
            Developer.EmployeeStatus randomStatus = statuses[random.nextInt(statuses.length)];
            developer.setCurrentStatus(randomStatus);
            if (randomStatus == Developer.EmployeeStatus.SICK_LEAVE) {
                developer.setStatusUntil(LocalDate.now().plusDays(1 + random.nextInt(3)));
            }
        }
        
        // Set department based on team
        String teamName = developer.getTeamName();
        if (teamName != null) {
            switch (teamName.toLowerCase()) {
                case "backend team", "frontend team", "full stack team" -> developer.setDepartment("Engineering");
                case "devops team" -> developer.setDepartment("Infrastructure");
                case "qa team" -> developer.setDepartment("Quality Assurance");
                case "mobile team" -> developer.setDepartment("Mobile Development");
                case "platform team" -> developer.setDepartment("Platform Engineering");
                default -> developer.setDepartment("Engineering");
            }
        }
        
        // Set job title based on role and team
        String jobTitle = switch (developer.getRole()) {
            case JUNIOR_DEVELOPER -> "Junior " + getJobTitleSuffix(teamName);
            case REGULAR_DEVELOPER -> getJobTitleSuffix(teamName);
            case SENIOR_DEVELOPER -> "Senior " + getJobTitleSuffix(teamName);
            case LEAD_DEVELOPER -> "Lead " + getJobTitleSuffix(teamName);
            case JUNIOR_QA_ENGINEER, QA_ENGINEER, SENIOR_QA_ENGINEER, LEAD_QA_ENGINEER -> "QA Engineer";
        };
        developer.setJobTitle(jobTitle);
    }
    
    private String getJobTitleSuffix(String teamName) {
        if (teamName == null) return "Software Developer";
        
        return switch (teamName.toLowerCase()) {
            case "frontend team" -> "Frontend Developer";
            case "backend team" -> "Backend Developer";
            case "full stack team" -> "Full Stack Developer";
            case "devops team" -> "DevOps Engineer";
            case "qa team" -> "QA Engineer";
            case "mobile team" -> "Mobile Developer";
            case "platform team" -> "Platform Engineer";
            default -> "Software Developer";
        };
    }

    private void calculateQuarterlyScore(Developer developer) {
        // Mock scoring algorithm - in real implementation, this would use actual metrics
        Random random = new Random();
        
        double baseScore = switch (developer.getRole()) {
            case JUNIOR_DEVELOPER -> 60.0 + random.nextDouble() * 25.0;
            case REGULAR_DEVELOPER -> 70.0 + random.nextDouble() * 20.0;
            case SENIOR_DEVELOPER -> 80.0 + random.nextDouble() * 15.0;
            case LEAD_DEVELOPER -> 85.0 + random.nextDouble() * 12.0;
            case JUNIOR_QA_ENGINEER -> 65.0 + random.nextDouble() * 20.0;
            case QA_ENGINEER -> 75.0 + random.nextDouble() * 18.0;
            case SENIOR_QA_ENGINEER -> 82.0 + random.nextDouble() * 15.0;
            case LEAD_QA_ENGINEER -> 87.0 + random.nextDouble() * 10.0;
        };
        
        // Add some team-based variation based on team name
        double teamModifier = 1.0; // Default modifier
        String teamName = developer.getTeamName();
        if (teamName != null) {
            teamModifier = switch (teamName.toLowerCase()) {
                case "backend team", "full stack team", "platform team" -> 1.0;
                case "frontend team" -> 0.95;
                case "devops team" -> 1.05;
                case "qa team" -> 0.9;
                case "mobile team" -> 0.98;
                default -> 1.0;
            };
        }
        
        developer.setQuarterlyScore(Math.round(baseScore * teamModifier * 100.0) / 100.0);
    }

    private DeveloperMetrics generateMockMetrics(Developer developer, LocalDate date) {
        DeveloperMetrics metrics = new DeveloperMetrics(developer, date);
        Random random = new Random();
        
        // Generate realistic mock metrics based on role
        int baseProductivity = switch (developer.getRole()) {
            case JUNIOR_DEVELOPER -> 3;
            case REGULAR_DEVELOPER -> 5;
            case SENIOR_DEVELOPER -> 7;
            case LEAD_DEVELOPER -> 6; // Less coding, more reviewing
            case JUNIOR_QA_ENGINEER -> 4;
            case QA_ENGINEER -> 5;
            case SENIOR_QA_ENGINEER -> 6;
            case LEAD_QA_ENGINEER -> 5; // More coordination, less hands-on testing
        };
        
        metrics.setJiraTasksCompleted(baseProductivity + random.nextInt(3));
        metrics.setJiraTasksReopened(random.nextInt(2));
        metrics.setJiraStoryPoints((double) (baseProductivity * 2 + random.nextInt(5)));
        metrics.setJiraAvgResolutionTime(8.0 + random.nextDouble() * 16.0);
        
        metrics.setCommitsCount(baseProductivity * 2 + random.nextInt(10));
        metrics.setPullRequestsCreated(baseProductivity + random.nextInt(3));
        metrics.setPullRequestsMerged(metrics.getPullRequestsCreated() - random.nextInt(2));
        metrics.setLinesOfCodeAdded(50 + random.nextInt(200));
        metrics.setLinesOfCodeRemoved(10 + random.nextInt(50));
        
        metrics.setCodeCoverage(70.0 + random.nextDouble() * 25.0);
        metrics.setBugsIntroduced(random.nextInt(3));
        metrics.setCodeSmells(random.nextInt(5));
        metrics.setTechnicalDebtRatio(random.nextDouble() * 5.0);
        metrics.setDuplicatedLinesDensity(random.nextDouble() * 3.0);
        
        metrics.setDaysPresent(random.nextInt(2) == 0 ? 1 : 0);
        metrics.setDaysRemote(random.nextInt(3) == 0 ? 1 : 0);
        metrics.setDaysVacation(random.nextInt(20) == 0 ? 1 : 0);
        metrics.setDaysSick(random.nextInt(30) == 0 ? 1 : 0);
        
        // Calculate daily score
        double score = calculateDailyScore(metrics);
        metrics.setDailyScore(score);
        
        return metrics;
    }

    private double calculateDailyScore(DeveloperMetrics metrics) {
        // Mock scoring formula
        double score = 0.0;
        
        // Jira contribution (40%)
        score += (metrics.getJiraTasksCompleted() * 10.0) * 0.4;
        score -= (metrics.getJiraTasksReopened() * 5.0) * 0.4;
        
        // Code contribution (35%)
        score += (metrics.getCommitsCount() * 2.0) * 0.35;
        score += (metrics.getPullRequestsMerged() * 5.0) * 0.35;
        
        // Quality (20%)
        score += (metrics.getCodeCoverage() / 10.0) * 0.2;
        score -= (metrics.getBugsIntroduced() * 3.0) * 0.2;
        
        // Attendance (5%)
        score += (metrics.getDaysPresent() * 10.0) * 0.05;
        
        return Math.max(0.0, Math.min(100.0, score));
    }
    
    // BambooHR Integration Methods
    
    /**
     * Configure BambooHR integration with API credentials
     */
    public void configureBambooHR(String apiKey, String companyDomain, String managerId) {
        configManager.setBambooHRConfig(apiKey, companyDomain, managerId);
        bambooHrIntegrationService.configure(apiKey, companyDomain, managerId);
        logger.info("BambooHR integration configured for company: {}", companyDomain);
    }
    
    /**
     * Sync developers from BambooHR and save to local database
     */
    public List<Developer> syncDevelopersFromBambooHR() {
        if (!bambooHrIntegrationService.isConfigured()) {
            logger.warn("BambooHR not configured, cannot sync developers");
            return new ArrayList<>();
        }
        
        try {
            logger.info("Syncing developers from BambooHR...");
            long startTime = System.currentTimeMillis();
            
            List<Developer> bambooHRDevelopers = bambooHrIntegrationService.fetchDevelopersUnderManager();
            
            if (!bambooHRDevelopers.isEmpty()) {
                // Merge BambooHR data with existing local customizations
                List<Developer> mergedDevelopers = mergeBambooHRDataWithLocalCustomizations(bambooHRDevelopers);
                
                // Save merged developers to database
                developerDao.saveAll(mergedDevelopers);
                
                // Update cache metadata
                long syncDuration = System.currentTimeMillis() - startTime;
                cacheService.updateCacheMetadata(CacheService.BAMBOO_HR_EMPLOYEES_CACHE, syncDuration, mergedDevelopers.size());
                cacheService.updateCacheMetadata(CacheService.BAMBOO_HR_TIMEOFF_CACHE, syncDuration, mergedDevelopers.size());
                
                logger.info("Successfully synced {} developers from BambooHR with local customizations preserved ({}ms)", 
                           mergedDevelopers.size(), syncDuration);
                
                // Clear mock data since we now have real data
                mockDevelopers.clear();
                
                return mergedDevelopers;
            } else {
                logger.warn("No developers found in BambooHR under the specified manager");
                return new ArrayList<>();
            }
            
        } catch (Exception e) {
            logger.error("Failed to sync developers from BambooHR", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Merge BambooHR data with existing local customizations (team and category assignments)
     */
    private List<Developer> mergeBambooHRDataWithLocalCustomizations(List<Developer> bambooHRDevelopers) {
        List<Developer> mergedDevelopers = new ArrayList<>();
        
        for (Developer bambooHRDeveloper : bambooHRDevelopers) {
            try {
                // Try to find existing developer in database by employee ID
                Optional<Developer> existingDeveloper = developerDao.findByEmployeeId(bambooHRDeveloper.getEmployeeId());
                
                if (existingDeveloper.isPresent()) {
                    Developer existing = existingDeveloper.get();
                    
                    // Preserve local customizations for team and category
                    String preservedTeamName = existing.getTeamName();
                    Developer.DeveloperCategory preservedCategory = existing.getCategory();
                    
                    // Update BambooHR developer with preserved local customizations
                    if (preservedTeamName != null && !preservedTeamName.trim().isEmpty()) {
                        bambooHRDeveloper.setTeamName(preservedTeamName);
                        logger.debug("Preserved team assignment for {}: {}", bambooHRDeveloper.getName(), preservedTeamName);
                    }
                    
                    if (preservedCategory != null) {
                        bambooHRDeveloper.setCategory(preservedCategory);
                        logger.debug("Preserved category assignment for {}: {}", bambooHRDeveloper.getName(), preservedCategory);
                    }
                    
                    // Preserve the database ID
                    bambooHRDeveloper.setId(existing.getId());
                }
                
                mergedDevelopers.add(bambooHRDeveloper);
                
            } catch (Exception e) {
                logger.warn("Failed to merge customizations for developer {}, using BambooHR data only", 
                           bambooHRDeveloper.getName(), e);
                mergedDevelopers.add(bambooHRDeveloper);
            }
        }
        
        logger.info("Merged {} developers with local customizations preserved", mergedDevelopers.size());
        return mergedDevelopers;
    }
    
    /**
     * Get developers under your management from database
     */
    public List<Developer> getDevelopersUnderManagement(String managerId) {
        try {
            return developerDao.findActiveByManagerId(managerId);
        } catch (Exception e) {
            logger.error("Failed to get developers under management for manager: {}", managerId, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Save developer metrics to database
     */
    public void saveDeveloperMetrics(DeveloperMetrics metrics) {
        try {
            metricsDao.save(metrics);
            logger.debug("Saved metrics for developer {} on date {}", 
                        metrics.getDeveloper().getId(), metrics.getMetricDate());
        } catch (Exception e) {
            logger.error("Failed to save developer metrics", e);
            throw new RuntimeException("Failed to save developer metrics", e);
        }
    }
    
    /**
     * Get metrics for a developer over a date range
     */
    public List<DeveloperMetrics> getDeveloperMetricsRange(Long developerId, LocalDate startDate, LocalDate endDate) {
        try {
            return metricsDao.findByDateRange(startDate, endDate).stream()
                    .filter(metrics -> metrics.getDeveloper().getId().equals(developerId))
                    .toList();
        } catch (Exception e) {
            logger.error("Failed to get metrics range for developer {}", developerId, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Get top performers for a specific date
     */
    public List<DeveloperMetrics> getTopPerformersForDate(LocalDate date, int limit) {
        try {
            return metricsDao.findTopPerformersForDate(date, limit);
        } catch (Exception e) {
            logger.error("Failed to get top performers for date {}", date, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Get average team score for a specific date
     */
    public Double getAverageTeamScore(LocalDate date) {
        try {
            return metricsDao.getAverageScoreForDate(date);
        } catch (Exception e) {
            logger.error("Failed to get average team score for date {}", date, e);
            return null;
        }
    }
    
    /**
     * Check if BambooHR is configured
     */
    public boolean isBambooHRConfigured() {
        return bambooHrIntegrationService.isConfigured();
    }
    
    /**
     * Get BambooHR configuration status
     */
    public String getBambooHRStatus() {
        if (bambooHrIntegrationService.isConfigured()) {
            String companyDomain = configManager.getBambooHRCompanyDomain().orElse("Unknown");
            return "Configured for: " + companyDomain;
        } else {
            return "Not configured";
        }
    }
}
