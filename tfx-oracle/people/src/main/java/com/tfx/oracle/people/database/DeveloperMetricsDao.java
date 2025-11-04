package com.tfx.oracle.people.database;

import com.tfx.oracle.people.model.DeveloperMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DeveloperMetricsDao {
    
    private static final Logger logger = LoggerFactory.getLogger(DeveloperMetricsDao.class);
    private final DatabaseManager databaseManager;
    
    public DeveloperMetricsDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }
    
    public void save(DeveloperMetrics metrics) {
        String sql = """
            INSERT OR REPLACE INTO developer_metrics 
            (developer_id, metric_date, jira_tasks_completed, jira_tasks_reopened, 
             jira_story_points, jira_avg_resolution_time, commits_count, 
             pull_requests_created, pull_requests_merged, lines_of_code_added, 
             lines_of_code_removed, code_coverage, bugs_introduced, code_smells, 
             technical_debt_ratio, duplicated_lines_density, days_present, 
             days_remote, days_vacation, days_sick, daily_score, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
        """;
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, metrics.getDeveloper().getId());
            stmt.setString(2, metrics.getMetricDate().toString());
            stmt.setObject(3, metrics.getJiraTasksCompleted());
            stmt.setObject(4, metrics.getJiraTasksReopened());
            stmt.setObject(5, metrics.getJiraStoryPoints());
            stmt.setObject(6, metrics.getJiraAvgResolutionTime());
            stmt.setObject(7, metrics.getCommitsCount());
            stmt.setObject(8, metrics.getPullRequestsCreated());
            stmt.setObject(9, metrics.getPullRequestsMerged());
            stmt.setObject(10, metrics.getLinesOfCodeAdded());
            stmt.setObject(11, metrics.getLinesOfCodeRemoved());
            stmt.setObject(12, metrics.getCodeCoverage());
            stmt.setObject(13, metrics.getBugsIntroduced());
            stmt.setObject(14, metrics.getCodeSmells());
            stmt.setObject(15, metrics.getTechnicalDebtRatio());
            stmt.setObject(16, metrics.getDuplicatedLinesDensity());
            stmt.setObject(17, metrics.getDaysPresent());
            stmt.setObject(18, metrics.getDaysRemote());
            stmt.setObject(19, metrics.getDaysVacation());
            stmt.setObject(20, metrics.getDaysSick());
            stmt.setObject(21, metrics.getDailyScore());
            
            stmt.executeUpdate();
            logger.debug("Saved metrics for developer ID: {} on date: {}", 
                        metrics.getDeveloper().getId(), metrics.getMetricDate());
            
        } catch (SQLException e) {
            logger.error("Failed to save developer metrics", e);
            throw new RuntimeException("Failed to save developer metrics", e);
        }
    }
    
    public Optional<DeveloperMetrics> findByDeveloperAndDate(Long developerId, LocalDate date) {
        String sql = "SELECT * FROM developer_metrics WHERE developer_id = ? AND metric_date = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, developerId);
            stmt.setString(2, date.toString());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToMetrics(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find metrics for developer {} on date {}", developerId, date, e);
        }
        
        return Optional.empty();
    }
    
    public List<DeveloperMetrics> findByDeveloper(Long developerId) {
        String sql = "SELECT * FROM developer_metrics WHERE developer_id = ? ORDER BY metric_date DESC";
        List<DeveloperMetrics> metrics = new ArrayList<>();
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, developerId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                metrics.add(mapResultSetToMetrics(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find metrics for developer {}", developerId, e);
            throw new RuntimeException("Failed to find developer metrics", e);
        }
        
        return metrics;
    }
    
    public List<DeveloperMetrics> findByDateRange(LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT * FROM developer_metrics WHERE metric_date BETWEEN ? AND ? ORDER BY metric_date DESC, developer_id";
        List<DeveloperMetrics> metrics = new ArrayList<>();
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, startDate.toString());
            stmt.setString(2, endDate.toString());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                metrics.add(mapResultSetToMetrics(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find metrics for date range {} to {}", startDate, endDate, e);
            throw new RuntimeException("Failed to find metrics by date range", e);
        }
        
        return metrics;
    }
    
    public List<DeveloperMetrics> findTopPerformersForDate(LocalDate date, int limit) {
        String sql = """
            SELECT * FROM developer_metrics 
            WHERE metric_date = ? AND daily_score IS NOT NULL 
            ORDER BY daily_score DESC 
            LIMIT ?
        """;
        List<DeveloperMetrics> metrics = new ArrayList<>();
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, date.toString());
            stmt.setInt(2, limit);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                metrics.add(mapResultSetToMetrics(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find top performers for date {}", date, e);
            throw new RuntimeException("Failed to find top performers", e);
        }
        
        return metrics;
    }
    
    public Double getAverageScoreForDate(LocalDate date) {
        String sql = "SELECT AVG(daily_score) as avg_score FROM developer_metrics WHERE metric_date = ? AND daily_score IS NOT NULL";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, date.toString());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                double avgScore = rs.getDouble("avg_score");
                return rs.wasNull() ? null : avgScore;
            }
            
        } catch (SQLException e) {
            logger.error("Failed to get average score for date {}", date, e);
        }
        
        return null;
    }
    
    private DeveloperMetrics mapResultSetToMetrics(ResultSet rs) throws SQLException {
        DeveloperMetrics metrics = new DeveloperMetrics();
        
        // Note: We'll need to set the developer object separately since we only have the ID here
        // This would typically be done by joining with the developers table or fetching separately
        
        metrics.setId(rs.getLong("id"));
        metrics.setMetricDate(LocalDate.parse(rs.getString("metric_date")));
        
        // Jira metrics
        metrics.setJiraTasksCompleted(getIntegerOrNull(rs, "jira_tasks_completed"));
        metrics.setJiraTasksReopened(getIntegerOrNull(rs, "jira_tasks_reopened"));
        metrics.setJiraStoryPoints(getDoubleOrNull(rs, "jira_story_points"));
        metrics.setJiraAvgResolutionTime(getDoubleOrNull(rs, "jira_avg_resolution_time"));
        
        // Bitbucket metrics
        metrics.setCommitsCount(getIntegerOrNull(rs, "commits_count"));
        metrics.setPullRequestsCreated(getIntegerOrNull(rs, "pull_requests_created"));
        metrics.setPullRequestsMerged(getIntegerOrNull(rs, "pull_requests_merged"));
        metrics.setLinesOfCodeAdded(getIntegerOrNull(rs, "lines_of_code_added"));
        metrics.setLinesOfCodeRemoved(getIntegerOrNull(rs, "lines_of_code_removed"));
        
        // SonarQube metrics
        metrics.setCodeCoverage(getDoubleOrNull(rs, "code_coverage"));
        metrics.setBugsIntroduced(getIntegerOrNull(rs, "bugs_introduced"));
        metrics.setCodeSmells(getIntegerOrNull(rs, "code_smells"));
        metrics.setTechnicalDebtRatio(getDoubleOrNull(rs, "technical_debt_ratio"));
        metrics.setDuplicatedLinesDensity(getDoubleOrNull(rs, "duplicated_lines_density"));
        
        // BambooHR metrics
        metrics.setDaysPresent(getIntegerOrNull(rs, "days_present"));
        metrics.setDaysRemote(getIntegerOrNull(rs, "days_remote"));
        metrics.setDaysVacation(getIntegerOrNull(rs, "days_vacation"));
        metrics.setDaysSick(getIntegerOrNull(rs, "days_sick"));
        
        // Calculated score
        metrics.setDailyScore(getDoubleOrNull(rs, "daily_score"));
        
        return metrics;
    }
    
    private Integer getIntegerOrNull(ResultSet rs, String columnName) throws SQLException {
        int value = rs.getInt(columnName);
        return rs.wasNull() ? null : value;
    }
    
    private Double getDoubleOrNull(ResultSet rs, String columnName) throws SQLException {
        double value = rs.getDouble(columnName);
        return rs.wasNull() ? null : value;
    }
}
