package com.tfx.oracle.ui.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class PropertiesLoader {
    
    private static final Logger logger = LoggerFactory.getLogger(PropertiesLoader.class);
    private static Properties properties;
    
    static {
        loadProperties();
    }
    
    private static void loadProperties() {
        properties = new Properties();
        try (InputStream input = PropertiesLoader.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            
            if (input != null) {
                properties.load(input);
                logger.info("Application properties loaded successfully");
            } else {
                logger.warn("application.properties file not found, using defaults");
            }
        } catch (IOException e) {
            logger.error("Failed to load application properties", e);
        }
    }
    
    public static String getProperty(String key) {
        return properties.getProperty(key);
    }
    
    public static String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }
    
    public static boolean hasProperty(String key) {
        return properties.containsKey(key);
    }
    
    // BambooHR specific getters
    public static String getBambooHRApiKey() {
        return getProperty("bamboohr.api.key");
    }
    
    public static String getBambooHRCompanyDomain() {
        return getProperty("bamboohr.company.domain");
    }
    
    public static String getBambooHRManagerId() {
        return getProperty("bamboohr.manager.id");
    }
    
    public static boolean isBambooHRConfigured() {
        return hasProperty("bamboohr.api.key") && 
               hasProperty("bamboohr.company.domain") && 
               hasProperty("bamboohr.manager.id");
    }
}
