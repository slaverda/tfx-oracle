package com.tfx.oracle.people.config;

import com.tfx.oracle.people.database.DatabaseManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class ConfigurationManager {
    
    private static final Logger logger = LoggerFactory.getLogger(ConfigurationManager.class);
    private final DatabaseManager databaseManager;
    
    public ConfigurationManager(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }
    
    public void setConfig(String key, String value) {
        setConfig(key, value, false);
    }
    
    public void setConfig(String key, String value, boolean encrypted) {
        String sql = """
            INSERT OR REPLACE INTO configuration (config_key, config_value, encrypted, updated_at)
            VALUES (?, ?, ?, CURRENT_TIMESTAMP)
        """;
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, key);
            stmt.setString(2, value);
            stmt.setBoolean(3, encrypted);
            
            stmt.executeUpdate();
            logger.debug("Configuration saved: {}", key);
            
        } catch (SQLException e) {
            logger.error("Failed to save configuration: {}", key, e);
            throw new RuntimeException("Failed to save configuration", e);
        }
    }
    
    public Optional<String> getConfig(String key) {
        String sql = "SELECT config_value FROM configuration WHERE config_key = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, key);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(rs.getString("config_value"));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to get configuration: {}", key, e);
        }
        
        return Optional.empty();
    }
    
    public String getConfig(String key, String defaultValue) {
        return getConfig(key).orElse(defaultValue);
    }
    
    public void removeConfig(String key) {
        String sql = "DELETE FROM configuration WHERE config_key = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, key);
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                logger.info("Configuration removed: {}", key);
            }
            
        } catch (SQLException e) {
            logger.error("Failed to remove configuration: {}", key, e);
            throw new RuntimeException("Failed to remove configuration", e);
        }
    }
    
    // BambooHR specific configuration methods
    public void setBambooHRConfig(String apiKey, String companyDomain, String managerId) {
        setConfig("bamboohr.api.key", apiKey, true);
        setConfig("bamboohr.company.domain", companyDomain);
        setConfig("bamboohr.manager.id", managerId);
    }
    
    public Optional<String> getBambooHRApiKey() {
        return getConfig("bamboohr.api.key");
    }
    
    public Optional<String> getBambooHRCompanyDomain() {
        return getConfig("bamboohr.company.domain");
    }
    
    public Optional<String> getBambooHRManagerId() {
        return getConfig("bamboohr.manager.id");
    }
    
    public boolean isBambooHRConfigured() {
        return getBambooHRApiKey().isPresent() && 
               getBambooHRCompanyDomain().isPresent() && 
               getBambooHRManagerId().isPresent();
    }
    
    // Jira specific configuration methods
    public void setJiraConfig(String baseUrl, String username, String apiToken) {
        setConfig("jira.base.url", baseUrl);
        setConfig("jira.username", username);
        setConfig("jira.api.token", apiToken, true); // Store API token encrypted
    }
    
    public Optional<String> getJiraBaseUrl() {
        return getConfig("jira.base.url");
    }
    
    public Optional<String> getJiraUsername() {
        return getConfig("jira.username");
    }
    
    public Optional<String> getJiraApiToken() {
        return getConfig("jira.api.token");
    }
    
    public boolean isJiraConfigured() {
        return getJiraBaseUrl().isPresent() && 
               getJiraUsername().isPresent() && 
               getJiraApiToken().isPresent();
    }
}
