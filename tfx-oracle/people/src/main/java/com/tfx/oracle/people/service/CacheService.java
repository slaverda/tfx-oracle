package com.tfx.oracle.people.service;

import com.tfx.oracle.people.database.DatabaseManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Service for managing cache metadata and determining when to refresh data from external sources
 */
public class CacheService {
    
    private static final Logger logger = LoggerFactory.getLogger(CacheService.class);
    
    // Cache keys for different data types
    public static final String BAMBOO_HR_EMPLOYEES_CACHE = "bamboo_hr_employees";
    public static final String BAMBOO_HR_TIMEOFF_CACHE = "bamboo_hr_timeoff";
    
    // Cache expiration settings (in hours)
    private static final int EMPLOYEE_CACHE_EXPIRY_HOURS = 12; // 12 hours for employee data
    private static final int TIMEOFF_CACHE_EXPIRY_HOURS = 2;   // 2 hours for time-off data (more frequent)
    
    private final DatabaseManager databaseManager;
    
    public CacheService() {
        this.databaseManager = DatabaseManager.getInstance();
    }
    
    /**
     * Check if cache is stale and needs refresh
     */
    public boolean isCacheStale(String cacheKey) {
        try {
            logger.debug("Checking cache staleness for key: {}", cacheKey);
            LocalDateTime lastSync = getLastSyncTime(cacheKey);
            if (lastSync == null) {
                logger.info("No cache found for key: {}, needs initial sync", cacheKey);
                return true; // No cache exists, needs sync
            }
            
            int expiryHours = getExpiryHours(cacheKey);
            LocalDateTime expiryTime = lastSync.plusHours(expiryHours);
            LocalDateTime now = LocalDateTime.now();
            boolean isStale = now.isAfter(expiryTime);
            
            logger.info("Cache staleness check for {}: lastSync={}, now={}, expiryTime={}, isStale={}", 
                       cacheKey, lastSync, now, expiryTime, isStale);
            
            if (isStale) {
                logger.info("Cache for {} is stale (last sync: {}, expiry: {} hours)", 
                           cacheKey, lastSync, expiryHours);
            } else {
                logger.info("Cache for {} is fresh (last sync: {}, expires in {} hours)", 
                            cacheKey, lastSync, expiryHours);
            }
            
            return isStale;
            
        } catch (Exception e) {
            logger.error("Error checking cache staleness for key: " + cacheKey, e);
            return true; // Assume stale on error
        }
    }
    
    /**
     * Update cache metadata after successful sync
     */
    public void updateCacheMetadata(String cacheKey, long syncDurationMs, int recordCount) {
        String sql = """
            INSERT OR REPLACE INTO cache_metadata 
            (cache_key, last_sync_timestamp, sync_duration_ms, record_count, updated_at) 
            VALUES (?, ?, ?, ?, ?)
        """;
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            LocalDateTime now = LocalDateTime.now();
            stmt.setString(1, cacheKey);
            stmt.setString(2, now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            stmt.setLong(3, syncDurationMs);
            stmt.setInt(4, recordCount);
            stmt.setString(5, now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            stmt.executeUpdate();
            
            logger.info("Updated cache metadata for {}: {} records synced in {}ms", 
                       cacheKey, recordCount, syncDurationMs);
            
        } catch (SQLException e) {
            logger.error("Failed to update cache metadata for key: " + cacheKey, e);
        }
    }
    
    /**
     * Get the last sync time for a cache key
     */
    private LocalDateTime getLastSyncTime(String cacheKey) {
        String sql = "SELECT last_sync_timestamp FROM cache_metadata WHERE cache_key = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            logger.debug("Querying cache metadata for key: {}", cacheKey);
            stmt.setString(1, cacheKey);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String timestamp = rs.getString("last_sync_timestamp");
                logger.debug("Found cache timestamp for {}: {}", cacheKey, timestamp);
                return LocalDateTime.parse(timestamp, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } else {
                logger.debug("No cache metadata found for key: {}", cacheKey);
            }
            
        } catch (SQLException e) {
            logger.error("Failed to get last sync time for key: " + cacheKey, e);
        }
        
        return null;
    }
    
    /**
     * Get cache expiry hours based on cache key
     */
    private int getExpiryHours(String cacheKey) {
        return switch (cacheKey) {
            case BAMBOO_HR_EMPLOYEES_CACHE -> EMPLOYEE_CACHE_EXPIRY_HOURS;
            case BAMBOO_HR_TIMEOFF_CACHE -> TIMEOFF_CACHE_EXPIRY_HOURS;
            default -> EMPLOYEE_CACHE_EXPIRY_HOURS; // Default fallback
        };
    }
    
    /**
     * Get cache statistics for monitoring
     */
    public CacheStats getCacheStats(String cacheKey) {
        String sql = """
            SELECT last_sync_timestamp, sync_duration_ms, record_count 
            FROM cache_metadata WHERE cache_key = ?
        """;
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, cacheKey);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String timestamp = rs.getString("last_sync_timestamp");
                long duration = rs.getLong("sync_duration_ms");
                int count = rs.getInt("record_count");
                
                LocalDateTime lastSync = LocalDateTime.parse(timestamp, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                return new CacheStats(cacheKey, lastSync, duration, count);
            }
            
        } catch (SQLException e) {
            logger.error("Failed to get cache stats for key: " + cacheKey, e);
        }
        
        return null;
    }
    
    /**
     * Force cache invalidation for a specific key
     */
    public void invalidateCache(String cacheKey) {
        String sql = "DELETE FROM cache_metadata WHERE cache_key = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, cacheKey);
            int deleted = stmt.executeUpdate();
            
            if (deleted > 0) {
                logger.info("Invalidated cache for key: {}", cacheKey);
            }
            
        } catch (SQLException e) {
            logger.error("Failed to invalidate cache for key: " + cacheKey, e);
        }
    }
    
    /**
     * Cache statistics holder
     */
    public static class CacheStats {
        public final String cacheKey;
        public final LocalDateTime lastSync;
        public final long syncDurationMs;
        public final int recordCount;
        
        public CacheStats(String cacheKey, LocalDateTime lastSync, long syncDurationMs, int recordCount) {
            this.cacheKey = cacheKey;
            this.lastSync = lastSync;
            this.syncDurationMs = syncDurationMs;
            this.recordCount = recordCount;
        }
        
        @Override
        public String toString() {
            return String.format("CacheStats{key='%s', lastSync=%s, duration=%dms, records=%d}", 
                               cacheKey, lastSync, syncDurationMs, recordCount);
        }
    }
}
