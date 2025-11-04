package com.tfx.oracle.people.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class Developer {
    
    private Long id;
    private String employeeId;
    private String firstName;
    private String lastName;
    private String name;
    private String email;
    private String department;
    private String jobTitle;
    private String managerId;
    private String managerName;
    private LocalDate hireDate;
    private String status;
    private String jiraUsername;
    private String bitbucketUsername;
    private String sonarqubeUsername;
    private String bambooEmployeeId;
    private DeveloperRole role;
    private String teamName; // Team assignment (formerly customTeamName)
    private DeveloperCategory category; // Frontend/Backend categorization
    private Double quarterlyScore;
    private LocalDateTime lastUpdated;
    private List<DeveloperMetrics> metrics;
    
    // Enhanced employee information
    private String phoneNumber;
    private String location; // e.g., "Sofia, Bulgaria"
    private String timezone; // e.g., "Europe/Sofia"
    private EmployeeStatus currentStatus; // WFH, VACATION, OFFICE
    private LocalDate statusUntil; // Return date for vacation/leave
    private String division; // e.g., "Product Development"
    
    // Constructors
    public Developer() {}
    
    public Developer(String name, String email, DeveloperRole role, String teamName) {
        this.name = name;
        this.email = email;
        this.role = role;
        this.teamName = teamName;
        this.hireDate = LocalDate.now();
        this.lastUpdated = LocalDateTime.now();
        this.status = "Active";
        // Set default category as unassigned
        this.category = DeveloperCategory.UNASSIGNED;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { 
        this.firstName = firstName; 
        updateFullName();
    }
    
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { 
        this.lastName = lastName; 
        updateFullName();
    }
    
    /**
     * Update the full name when firstName or lastName changes
     */
    private void updateFullName() {
        if (firstName != null && lastName != null && !firstName.trim().isEmpty() && !lastName.trim().isEmpty()) {
            this.name = firstName.trim() + " " + lastName.trim();
        } else if (firstName != null && !firstName.trim().isEmpty()) {
            this.name = firstName.trim();
        } else if (lastName != null && !lastName.trim().isEmpty()) {
            this.name = lastName.trim();
        }
    }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    
    public String getManagerId() { return managerId; }
    public void setManagerId(String managerId) { this.managerId = managerId; }
    
    public String getManagerName() { return managerName; }
    public void setManagerName(String managerName) { this.managerName = managerName; }
    
    public LocalDate getHireDate() { return hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public String getJiraUsername() { return jiraUsername; }
    public void setJiraUsername(String jiraUsername) { this.jiraUsername = jiraUsername; }
    
    public String getBitbucketUsername() { return bitbucketUsername; }
    public void setBitbucketUsername(String bitbucketUsername) { this.bitbucketUsername = bitbucketUsername; }
    
    public String getSonarqubeUsername() { return sonarqubeUsername; }
    public void setSonarqubeUsername(String sonarqubeUsername) { this.sonarqubeUsername = sonarqubeUsername; }
    
    public String getBambooEmployeeId() { return bambooEmployeeId; }
    public void setBambooEmployeeId(String bambooEmployeeId) { this.bambooEmployeeId = bambooEmployeeId; }
    
    public DeveloperRole getRole() { return role; }
    public void setRole(DeveloperRole role) { this.role = role; }
    
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    
    public Double getQuarterlyScore() { return quarterlyScore; }
    public void setQuarterlyScore(Double quarterlyScore) { this.quarterlyScore = quarterlyScore; }
    
    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }
    
    public List<DeveloperMetrics> getMetrics() { return metrics; }
    public void setMetrics(List<DeveloperMetrics> metrics) { this.metrics = metrics; }
    
    public DeveloperCategory getCategory() { return category; }
    public void setCategory(DeveloperCategory category) { this.category = category; }
    
    // Enhanced employee information getters and setters
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    
    public EmployeeStatus getCurrentStatus() { return currentStatus; }
    public void setCurrentStatus(EmployeeStatus currentStatus) { this.currentStatus = currentStatus; }
    
    public LocalDate getStatusUntil() { return statusUntil; }
    public void setStatusUntil(LocalDate statusUntil) { this.statusUntil = statusUntil; }
    
    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }
    
    /**
     * Get the effective team name - returns teamName or "Unassigned" if null/empty
     */
    public String getEffectiveTeamName() {
        return teamName != null && !teamName.trim().isEmpty() 
            ? teamName 
            : "Unassigned";
    }
    
    /**
     * Get formatted status display with return date if applicable
     */
    public String getFormattedStatus() {
        if (currentStatus == null) {
            return "Office"; // Default
        }
        
        if (statusUntil != null && (currentStatus == EmployeeStatus.VACATION || currentStatus == EmployeeStatus.SICK_LEAVE)) {
            return currentStatus.getDisplayName() + " (Until " + statusUntil + ")";
        }
        
        return currentStatus.getDisplayName();
    }
    
    /**
     * Get the current local time for the employee based on their timezone
     */
    public String getLocalTime() {
        if (timezone == null || timezone.trim().isEmpty()) {
            return "N/A";
        }
        
        try {
            ZoneId zoneId = ZoneId.of(timezone);
            ZonedDateTime zonedDateTime = ZonedDateTime.now(zoneId);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("h:mm a");
            return zonedDateTime.format(formatter);
        } catch (Exception e) {
            return "N/A";
        }
    }
    
    public enum DeveloperRole {
        JUNIOR_DEVELOPER("Junior Java Developer"),
        REGULAR_DEVELOPER("Regular Developer"),
        SENIOR_DEVELOPER("Senior Java Developer"),
        LEAD_DEVELOPER("Lead Developer"),
        JUNIOR_QA_ENGINEER("Junior QA Engineer"),
        QA_ENGINEER("QA Engineer"),
        SENIOR_QA_ENGINEER("Senior QA Engineer"),
        LEAD_QA_ENGINEER("Lead QA Engineer");
        
        private final String displayName;
        
        DeveloperRole(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        @Override
        public String toString() {
            return displayName;
        }
    }
    
    public enum DeveloperCategory {
        FRONTEND("Frontend (FE)"),
        BACKEND("Backend (BE)"),
        FULLSTACK("Full Stack"),
        MOBILE("Mobile"),
        QA("Quality Assurance (QA)"),
        UNASSIGNED("Unassigned");
        
        private final String displayName;
        
        DeveloperCategory(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        @Override
        public String toString() {
            return displayName;
        }
    }
    
    public enum EmployeeStatus {
        OFFICE("Office"),
        WFH("Work From Home"),
        VACATION("Vacation"),
        SICK_LEAVE("Sick Leave"),
        BUSINESS_TRIP("Business Trip");
        
        private final String displayName;
        
        EmployeeStatus(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        @Override
        public String toString() {
            return displayName;
        }
    }
}
