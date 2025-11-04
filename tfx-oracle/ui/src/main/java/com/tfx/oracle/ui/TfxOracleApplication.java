package com.tfx.oracle.ui;

import com.tfx.oracle.ui.service.ServiceFactory;
import com.tfx.oracle.ui.config.PropertiesLoader;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class TfxOracleApplication extends Application {

    private ServiceFactory serviceFactory;

    @Override
    public void init() {
        // Initialize service factory for dependency injection
        serviceFactory = new ServiceFactory();
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Configure BambooHR integration (uncomment and fill in your details)
        configureBambooHR();
        
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main-dashboard.fxml"));
        loader.setControllerFactory(clazz -> {
            try {
                Object controller = clazz.getDeclaredConstructor().newInstance();
                // Inject services into controllers
                serviceFactory.injectServices(controller);
                
                // Special handling for MainDashboardController - pass ServiceFactory reference
                if (controller instanceof com.tfx.oracle.ui.controller.MainDashboardController) {
                    ((com.tfx.oracle.ui.controller.MainDashboardController) controller).setServiceFactory(serviceFactory);
                    System.out.println("DEBUG: Passed ServiceFactory to MainDashboardController");
                }
                
                return controller;
            } catch (Exception e) {
                throw new RuntimeException("Failed to create controller: " + clazz.getName(), e);
            }
        });
        
        Scene scene = new Scene(loader.load(), 1200, 800);
        scene.getStylesheets().add(getClass().getResource("/css/application.css").toExternalForm());
        
        primaryStage.setTitle("TFX Oracle - Control Center");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(700);
        primaryStage.show();
    }
    
    /**
     * Configure BambooHR integration with your credentials
     * Supports both properties file and direct code configuration
     */
    private void configureBambooHR() {
        String apiKey = null;
        String companyDomain = null;
        String managerId = null;
        
        // Option 1: Try to load from properties file first
        if (PropertiesLoader.isBambooHRConfigured()) {
            apiKey = PropertiesLoader.getBambooHRApiKey();
            companyDomain = PropertiesLoader.getBambooHRCompanyDomain();
            managerId = PropertiesLoader.getBambooHRManagerId();
            System.out.println("Loading BambooHR configuration from application.properties");
        } else {
            // Option 2: Direct configuration (fallback)
            // TODO: Replace with your actual BambooHR credentials if not using properties file
            apiKey = "YOUR_BAMBOO_HR_API_KEY";           // Get from BambooHR Settings > API Keys
            companyDomain = "YOUR_COMPANY_DOMAIN";       // e.g., "yourcompany" from yourcompany.bamboohr.com
            managerId = "YOUR_MANAGER_ID";               // Your employee ID in BambooHR
        }
        
        // Only configure if valid credentials are provided
        if (apiKey != null && companyDomain != null && managerId != null &&
            !apiKey.equals("YOUR_BAMBOO_HR_API_KEY") && 
            !companyDomain.equals("YOUR_COMPANY_DOMAIN") && 
            !managerId.equals("YOUR_MANAGER_ID")) {
            
            try {
                serviceFactory.configureBambooHR(apiKey, companyDomain, managerId);
                serviceFactory.syncDevelopersFromBambooHR();
                System.out.println("✅ BambooHR integration configured and developers synced!");
            } catch (Exception e) {
                System.err.println("❌ Failed to configure BambooHR: " + e.getMessage());
            }
        } else {
            System.out.println("ℹ️  BambooHR not configured - using mock data.");
            System.out.println("   To configure BambooHR:");
            System.out.println("   1. Edit application.properties and uncomment BambooHR settings, OR");
            System.out.println("   2. Update configureBambooHR() method with your credentials");
        }
    }

    @Override
    public void stop() {
        if (serviceFactory != null) {
            serviceFactory.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
