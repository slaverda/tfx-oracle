package com.tfx.oracle.ui.service;

import com.tfx.oracle.people.service.PeopleMetricsService;
import com.tfx.oracle.people.service.TeamReportService;
import com.tfx.oracle.people.service.ExecutiveReportService;
import com.tfx.oracle.people.service.PdfExportService;
import com.tfx.oracle.people.service.BambooHrIntegrationService;
import com.tfx.oracle.system.service.SystemHealthService;
import com.tfx.oracle.ui.controller.MainDashboardController;
import com.tfx.oracle.ui.controller.PeopleDashboardController;
import com.tfx.oracle.ui.controller.ExecutiveReportingController;
import com.tfx.oracle.ui.controller.SystemDashboardController;
import com.tfx.oracle.ui.database.DatabaseManager;
import com.tfx.oracle.ui.config.ConfigurationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;

/**
 * Simple service factory for dependency injection without Spring
 */
public class ServiceFactory {
    
    private static final Logger logger = LoggerFactory.getLogger(ServiceFactory.class);
    
    private final SystemHealthService systemHealthService;
    private final PeopleMetricsService peopleMetricsService;
    private final TeamReportService teamReportService;
    private final ExecutiveReportService executiveReportService;
    private final PdfExportService pdfExportService;
    private final BambooHrIntegrationService bambooHrService;
    private final DatabaseManager databaseManager;
    private final ConfigurationManager configurationManager;
    
    public ServiceFactory() {
        logger.info("Initializing ServiceFactory with database support...");
        
        // Initialize database first
        this.databaseManager = DatabaseManager.getInstance();
        this.configurationManager = new ConfigurationManager(databaseManager);
        
        // Initialize services
        this.systemHealthService = new SystemHealthService();
        this.peopleMetricsService = new PeopleMetricsService();
        this.teamReportService = new TeamReportService();
        // Inject PeopleMetricsService into TeamReportService to ensure single source of truth
        this.teamReportService.setPeopleMetricsService(peopleMetricsService);
        
        // Initialize ExecutiveReportService for project-centric reporting
        this.executiveReportService = new ExecutiveReportService();
        this.executiveReportService.setPeopleMetricsService(peopleMetricsService);
        
        // Initialize BambooHR service
        this.bambooHrService = new BambooHrIntegrationService();
        
        // Initialize PDF export service with BambooHR dependency
        this.pdfExportService = new PdfExportService(bambooHrService);
        
        logger.info("ServiceFactory initialized successfully");
    }
    
    public void injectServices(Object controller) {
        try {
            logger.info("Injecting services into controller: {}", controller.getClass().getSimpleName());
            
            if (controller instanceof SystemDashboardController) {
                injectField(controller, "systemHealthService", systemHealthService);
                logger.info("Injected systemHealthService into SystemDashboardController");
            } else if (controller instanceof PeopleDashboardController) {
                injectField(controller, "peopleMetricsService", peopleMetricsService);
                logger.info("Injected peopleMetricsService into PeopleDashboardController");
                System.out.println("DEBUG: Successfully injected peopleMetricsService into PeopleDashboardController");
            } else if (controller instanceof ExecutiveReportingController) {
                ExecutiveReportingController execController = (ExecutiveReportingController) controller;
                execController.setServiceFactory(this);
                logger.info("Injected ServiceFactory into ExecutiveReportingController");
                System.out.println("DEBUG: Successfully injected services into ExecutiveReportingController");
            } else if (controller instanceof MainDashboardController) {
                // MainDashboardController doesn't need service injection
                logger.info("MainDashboardController doesn't need service injection");
            } else {
                logger.warn("Unknown controller type: {}", controller.getClass().getSimpleName());
            }
        } catch (Exception e) {
            logger.error("Failed to inject services into controller: {}", controller.getClass().getSimpleName(), e);
            throw new RuntimeException("Failed to inject services into controller", e);
        }
    }
    
    private void injectField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
    
    public void shutdown() {
        logger.info("ServiceFactory shutting down...");
        
        try {
            if (databaseManager != null) {
                databaseManager.close();
                logger.info("Database connection closed");
            }
        } catch (Exception e) {
            logger.error("Error during ServiceFactory shutdown", e);
        }
        
        logger.info("ServiceFactory shutdown complete");
    }
    
    // Getters for services if needed elsewhere
    public SystemHealthService getSystemHealthService() {
        return systemHealthService;
    }
    
    public PeopleMetricsService getPeopleMetricsService() {
        return peopleMetricsService;
    }
    
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
    
    public ConfigurationManager getConfigurationManager() {
        return configurationManager;
    }
    
    public TeamReportService getTeamReportService() {
        return teamReportService;
    }
    
    public ExecutiveReportService getExecutiveReportService() {
        return executiveReportService;
    }
    
    public PdfExportService getPdfExportService() {
        return pdfExportService;
    }
    
    public BambooHrIntegrationService getBambooHrService() {
        return bambooHrService;
    }
    
    /**
     * Configure BambooHR integration
     */
    public void configureBambooHR(String apiKey, String companyDomain, String managerId) {
        peopleMetricsService.configureBambooHR(apiKey, companyDomain, managerId);
        bambooHrService.configure(apiKey, companyDomain, managerId);
        logger.info("BambooHR configured through ServiceFactory for both PeopleMetricsService and PdfExportService");
    }
    
    /**
     * Sync developers from BambooHR
     */
    public void syncDevelopersFromBambooHR() {
        peopleMetricsService.syncDevelopersFromBambooHR();
        logger.info("Developer sync initiated through ServiceFactory");
    }
}
