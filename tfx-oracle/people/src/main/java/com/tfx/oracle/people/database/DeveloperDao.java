package com.tfx.oracle.people.database;

import com.tfx.oracle.people.model.Developer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DeveloperDao {
    
    private static final Logger logger = LoggerFactory.getLogger(DeveloperDao.class);
    private final DatabaseManager databaseManager;
    
    public DeveloperDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }
    
    public void save(Developer developer) {
        String sql = """
            INSERT OR REPLACE INTO developers 
            (employee_id, first_name, last_name, email, department, job_title, 
             manager_id, manager_name, hire_date, status, jira_username, bitbucket_username, 
             sonarqube_username, role, team_name, category, phone_number, location, 
             timezone, current_status, status_until, division, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
        """;
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, developer.getEmployeeId());
            stmt.setString(2, developer.getFirstName());
            stmt.setString(3, developer.getLastName());
            stmt.setString(4, developer.getEmail());
            stmt.setString(5, developer.getDepartment());
            stmt.setString(6, developer.getJobTitle());
            stmt.setString(7, developer.getManagerId());
            stmt.setString(8, developer.getManagerName());
            stmt.setString(9, developer.getHireDate() != null ? developer.getHireDate().toString() : null);
            stmt.setString(10, developer.getStatus());
            stmt.setString(11, developer.getJiraUsername());
            stmt.setString(12, developer.getBitbucketUsername());
            stmt.setString(13, developer.getSonarqubeUsername());
            stmt.setString(14, developer.getRole() != null ? developer.getRole().name() : null);
            stmt.setString(15, developer.getTeamName());
            stmt.setString(16, developer.getCategory() != null ? developer.getCategory().name() : null);
            stmt.setString(17, developer.getPhoneNumber());
            stmt.setString(18, developer.getLocation());
            stmt.setString(19, developer.getTimezone());
            stmt.setString(20, developer.getCurrentStatus() != null ? developer.getCurrentStatus().name() : null);
            stmt.setString(21, developer.getStatusUntil() != null ? developer.getStatusUntil().toString() : null);
            stmt.setString(22, developer.getDivision());
            
            stmt.executeUpdate();
            logger.debug("Saved developer: {}", developer.getEmployeeId());
            
        } catch (SQLException e) {
            logger.error("Failed to save developer: {}", developer.getEmployeeId(), e);
            throw new RuntimeException("Failed to save developer", e);
        }
    }
    
    public void saveAll(List<Developer> developers) {
        for (Developer developer : developers) {
            save(developer);
        }
        logger.info("Saved {} developers to database", developers.size());
    }
    
    public Optional<Developer> findById(Long id) {
        String sql = "SELECT * FROM developers WHERE id = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToDeveloper(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find developer by ID: {}", id, e);
        }
        
        return Optional.empty();
    }

    public Optional<Developer> findByEmployeeId(String employeeId) {
        String sql = "SELECT * FROM developers WHERE employee_id = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, employeeId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToDeveloper(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find developer by employee ID: {}", employeeId, e);
        }
        
        return Optional.empty();
    }
    
    public List<Developer> findAll() {
        String sql = "SELECT * FROM developers ORDER BY last_name, first_name";
        List<Developer> developers = new ArrayList<>();
        
        try (Connection conn = databaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                developers.add(mapResultSetToDeveloper(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to fetch all developers", e);
            throw new RuntimeException("Failed to fetch developers", e);
        }
        
        return developers;
    }
    
    public List<Developer> findByManagerId(String managerId) {
        String sql = "SELECT * FROM developers WHERE manager_id = ? ORDER BY last_name, first_name";
        List<Developer> developers = new ArrayList<>();
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, managerId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                developers.add(mapResultSetToDeveloper(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find developers by manager ID: {}", managerId, e);
            throw new RuntimeException("Failed to find developers by manager", e);
        }
        
        return developers;
    }
    
    public List<Developer> findActiveByManagerId(String managerId) {
        String sql = "SELECT * FROM developers WHERE manager_id = ? AND status = 'Active' ORDER BY last_name, first_name";
        List<Developer> developers = new ArrayList<>();
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, managerId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                developers.add(mapResultSetToDeveloper(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Failed to find active developers by manager ID: {}", managerId, e);
            throw new RuntimeException("Failed to find active developers by manager", e);
        }
        
        return developers;
    }
    
    public void delete(String employeeId) {
        String sql = "DELETE FROM developers WHERE employee_id = ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, employeeId);
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                logger.info("Deleted developer: {}", employeeId);
            } else {
                logger.warn("No developer found to delete with ID: {}", employeeId);
            }
            
        } catch (SQLException e) {
            logger.error("Failed to delete developer: {}", employeeId, e);
            throw new RuntimeException("Failed to delete developer", e);
        }
    }
    
    private Developer mapResultSetToDeveloper(ResultSet rs) throws SQLException {
        Developer developer = new Developer();
        developer.setId((long) rs.getInt("id"));
        developer.setEmployeeId(rs.getString("employee_id"));
        developer.setFirstName(rs.getString("first_name"));
        developer.setLastName(rs.getString("last_name"));
        developer.setEmail(rs.getString("email"));
        developer.setDepartment(rs.getString("department"));
        developer.setJobTitle(rs.getString("job_title"));
        developer.setManagerId(rs.getString("manager_id"));
        developer.setManagerName(rs.getString("manager_name"));
        
        String hireDateStr = rs.getString("hire_date");
        if (hireDateStr != null) {
            developer.setHireDate(LocalDate.parse(hireDateStr));
        }
        
        developer.setStatus(rs.getString("status"));
        developer.setJiraUsername(rs.getString("jira_username"));
        developer.setBitbucketUsername(rs.getString("bitbucket_username"));
        developer.setSonarqubeUsername(rs.getString("sonarqube_username"));
        
        // Handle enum fields with null checks
        String roleStr = rs.getString("role");
        if (roleStr != null && !roleStr.isEmpty()) {
            try {
                developer.setRole(Developer.DeveloperRole.valueOf(roleStr));
            } catch (IllegalArgumentException e) {
                logger.warn("Invalid role value: {} for developer: {}", roleStr, developer.getEmployeeId());
            }
        }
        
        developer.setTeamName(rs.getString("team_name"));
        
        String categoryStr = rs.getString("category");
        if (categoryStr != null && !categoryStr.isEmpty()) {
            try {
                developer.setCategory(Developer.DeveloperCategory.valueOf(categoryStr));
            } catch (IllegalArgumentException e) {
                logger.warn("Invalid category value: {} for developer: {}", categoryStr, developer.getEmployeeId());
            }
        }
        
        // Map new employee information fields
        developer.setPhoneNumber(rs.getString("phone_number"));
        developer.setLocation(rs.getString("location"));
        developer.setTimezone(rs.getString("timezone"));
        developer.setDivision(rs.getString("division"));
        
        // Handle current status enum
        String currentStatusStr = rs.getString("current_status");
        if (currentStatusStr != null && !currentStatusStr.isEmpty()) {
            try {
                developer.setCurrentStatus(Developer.EmployeeStatus.valueOf(currentStatusStr));
            } catch (IllegalArgumentException e) {
                logger.warn("Invalid current status value: {} for developer: {}", currentStatusStr, developer.getEmployeeId());
            }
        }
        
        // Handle status until date
        String statusUntilStr = rs.getString("status_until");
        if (statusUntilStr != null && !statusUntilStr.isEmpty()) {
            try {
                developer.setStatusUntil(LocalDate.parse(statusUntilStr));
            } catch (Exception e) {
                logger.warn("Invalid status until date: {} for developer: {}", statusUntilStr, developer.getEmployeeId());
            }
        }
        
        return developer;
    }
}
