package com.tfx.oracle.people.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfx.oracle.people.model.Developer;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class BambooHrIntegrationService {
    
    private static final Logger logger = LoggerFactory.getLogger(BambooHrIntegrationService.class);
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    
    private String apiKey;
    private String companyDomain;
    private String managerId;
    
    public BambooHrIntegrationService() {
        this.httpClient = new OkHttpClient();
        this.objectMapper = new ObjectMapper();
    }
    
    public void configure(String apiKey, String companyDomain, String managerId) {
        this.apiKey = apiKey;
        this.companyDomain = companyDomain;
        this.managerId = managerId;
        logger.info("BambooHR integration configured for company: {}", companyDomain);
    }
    
    public boolean isConfigured() {
        return apiKey != null && companyDomain != null && managerId != null;
    }
    
    /**
     * Fetch all developers under the specified manager from BambooHR
     */
    public List<Developer> fetchDevelopersUnderManager() {
        if (!isConfigured()) {
            logger.warn("BambooHR not configured, returning empty list");
            return new ArrayList<>();
        }
        
        try {
            // First, get all employees
            List<Developer> allEmployees = fetchAllEmployees();
            
            // Fetch time-off data for all employees
            logger.info("Fetching time-off data for all employees...");
            Map<String, TimeOffStatus> timeOffData = fetchAllEmployeesTimeOff();
            logger.info("Retrieved time-off data for {} employees", timeOffData.size());
            
            // Apply time-off status to employees
            int statusUpdates = 0;
            for (Developer employee : allEmployees) {
                TimeOffStatus timeOffStatus = timeOffData.get(employee.getEmployeeId());
                if (timeOffStatus != null) {
                    employee.setCurrentStatus(timeOffStatus.status);
                    employee.setStatusUntil(timeOffStatus.endDate);
                    statusUpdates++;
                    logger.info("Applied time-off status for {}: {} until {}", 
                               employee.getName(), timeOffStatus.status, timeOffStatus.endDate);
                } else {
                    // Set default status to Office if no time-off data
                    employee.setCurrentStatus(Developer.EmployeeStatus.OFFICE);
                    employee.setStatusUntil(null);
                }
            }
            logger.info("Applied time-off status to {} out of {} employees", statusUpdates, allEmployees.size());
            
            // Get the manager's full name for matching
            String managerFullName = getManagerFullName(managerId, allEmployees);
            logger.info("Looking for employees under manager: {} (ID: {})", managerFullName, managerId);
            
            // Filter employees under the specified manager
            List<Developer> managedDevelopers = new ArrayList<>();
            for (Developer employee : allEmployees) {
                boolean isUnderManager = false;
                
                // Try matching by manager ID first (if available)
                if (managerId.equals(employee.getManagerId())) {
                    isUnderManager = true;
                }
                // If no manager ID match, try matching by manager name
                else if (managerFullName != null && managerFullName.equals(employee.getManagerName())) {
                    isUnderManager = true;
                }
                
                if (isUnderManager && isDeveloper(employee)) {
                    managedDevelopers.add(employee);
                    logger.info("Found managed developer: {} {} - {}", 
                        employee.getFirstName(), employee.getLastName(), employee.getJobTitle());
                }
            }
            
            logger.info("Found {} developers under manager ID: {}", managedDevelopers.size(), managerId);
            return managedDevelopers;
            
        } catch (Exception e) {
            logger.error("Failed to fetch developers from BambooHR", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Fetch all employees from BambooHR
     */
    private List<Developer> fetchAllEmployees() throws IOException {
        String url = String.format("https://api.bamboohr.com/api/gateway.php/%s/v1/employees/directory", companyDomain);
        
        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Basic " + Base64.getEncoder().encodeToString((apiKey + ":x").getBytes()))
                .header("Accept", "application/json")
                .build();
        
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Failed to fetch employees: " + response.code() + " " + response.message());
            }
            
            String responseBody = response.body().string();
            JsonNode rootNode = objectMapper.readTree(responseBody);
            JsonNode employeesNode = rootNode.get("employees");
            
            List<Developer> developers = new ArrayList<>();
            if (employeesNode != null && employeesNode.isArray()) {
                for (JsonNode employeeNode : employeesNode) {
                    Developer developer = mapJsonToDeveloper(employeeNode);
                    if (developer != null) {
                        developers.add(developer);
                    }
                }
            }
            
            return developers;
        }
    }
    
    /**
     * Fetch detailed employee information by ID
     */
    public Developer fetchEmployeeDetails(String employeeId) {
        if (!isConfigured()) {
            logger.warn("BambooHR not configured");
            return null;
        }
        
        try {
            String url = String.format("https://api.bamboohr.com/api/gateway.php/%s/v1/employees/%s", 
                                     companyDomain, employeeId);
            
            Request request = new Request.Builder()
                    .url(url + "?fields=firstName,lastName,workEmail,department,jobTitle,supervisor,hireDate,employmentStatus")
                    .header("Authorization", "Basic " + Base64.getEncoder().encodeToString((apiKey + ":x").getBytes()))
                    .header("Accept", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    logger.error("Failed to fetch employee details for ID {}: {} {}", 
                               employeeId, response.code(), response.message());
                    return null;
                }
                
                String responseBody = response.body().string();
                JsonNode employeeNode = objectMapper.readTree(responseBody);
                
                return mapJsonToDeveloper(employeeNode);
            }
            
        } catch (Exception e) {
            logger.error("Failed to fetch employee details for ID: {}", employeeId, e);
            return null;
        }
    }
    
    /**
     * Fetch attendance metrics for a specific employee and date range
     */
    public void fetchAttendanceMetrics(String employeeId, LocalDate startDate, LocalDate endDate) {
        if (!isConfigured()) {
            logger.warn("BambooHR not configured");
            return;
        }
        
        try {
            String url = String.format("https://api.bamboohr.com/api/gateway.php/%s/v1/time_off/requests", companyDomain);
            
            Request request = new Request.Builder()
                    .url(url + "?employeeId=" + employeeId + 
                         "&start=" + startDate.format(DateTimeFormatter.ISO_LOCAL_DATE) +
                         "&end=" + endDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
                    .header("Authorization", "Basic " + Base64.getEncoder().encodeToString((apiKey + ":x").getBytes()))
                    .header("Accept", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful()) {
                    String responseBody = response.body().string();
                    logger.debug("Attendance data for employee {}: {}", employeeId, responseBody);
                    // TODO: Parse and process attendance data
                } else {
                    logger.error("Failed to fetch attendance for employee {}: {} {}", 
                               employeeId, response.code(), response.message());
                }
            }
            
        } catch (Exception e) {
            logger.error("Failed to fetch attendance metrics for employee: {}", employeeId, e);
        }
    }
    
    /**
     * Map JSON response to Developer object
     */
    private Developer mapJsonToDeveloper(JsonNode employeeNode) {
        try {
            Developer developer = new Developer();
            
            // Basic information
            developer.setEmployeeId(employeeNode.path("id").asText());
            String firstName = employeeNode.path("firstName").asText();
            String lastName = employeeNode.path("lastName").asText();
            developer.setFirstName(firstName);
            developer.setLastName(lastName);
            
            // Combine first and last name for display
            if (!firstName.isEmpty() && !lastName.isEmpty()) {
                developer.setName(firstName + " " + lastName);
            } else if (!firstName.isEmpty()) {
                developer.setName(firstName);
            } else if (!lastName.isEmpty()) {
                developer.setName(lastName);
            }
            
            developer.setEmail(employeeNode.path("workEmail").asText());
            developer.setDepartment(employeeNode.path("department").asText());
            String jobTitle = employeeNode.path("jobTitle").asText();
            developer.setJobTitle(jobTitle);
            
            // Assign team based on job title and department
            developer.setTeamName(determineTeamFromJobTitle(jobTitle, developer.getDepartment()));
            
            // Assign role based on job title
            developer.setRole(determineRoleFromJobTitle(jobTitle));
            
            // Manager information
            JsonNode supervisorNode = employeeNode.path("supervisor");
            if (!supervisorNode.isMissingNode()) {
                // Handle both nested object format and simple text format
                if (supervisorNode.isObject() && supervisorNode.has("id")) {
                    // Nested format: {"supervisor": {"id": "905"}}
                    developer.setManagerId(supervisorNode.path("id").asText());
                } else if (supervisorNode.isTextual()) {
                    // Simple text format: {"supervisor": "Slavi Mihaylov"}
                    String supervisorName = supervisorNode.asText();
                    developer.setManagerName(supervisorName);
                    // For now, we'll match by name instead of ID
                }
            }
            
            // Hire date
            String hireDateStr = employeeNode.path("hireDate").asText();
            if (!hireDateStr.isEmpty()) {
                developer.setHireDate(LocalDate.parse(hireDateStr));
            }
            
            // Employment status
            developer.setStatus(employeeNode.path("employmentStatus").asText("Active"));
            
            // Enhanced employee information from BambooHR
            developer.setPhoneNumber(employeeNode.path("mobilePhone").asText());
            if (developer.getPhoneNumber() == null || developer.getPhoneNumber().isEmpty()) {
                developer.setPhoneNumber(employeeNode.path("workPhone").asText());
            }
            
            // Location information
            String city = employeeNode.path("city").asText();
            String country = employeeNode.path("country").asText();
            if (!city.isEmpty() && !country.isEmpty()) {
                developer.setLocation(city + ", " + country);
            } else if (!city.isEmpty()) {
                developer.setLocation(city);
            } else if (!country.isEmpty()) {
                developer.setLocation(country);
            }
            
            // Timezone - try to infer from location or use a default
            developer.setTimezone(inferTimezoneFromLocation(city, country));
            
            // Division/Department information
            String division = employeeNode.path("division").asText();
            if (!division.isEmpty()) {
                developer.setDivision(division);
            } else {
                // Fallback to department if division is not available
                developer.setDivision(developer.getDepartment());
            }
            
            // Current status - default to office, could be enhanced with time-off data
            developer.setCurrentStatus(Developer.EmployeeStatus.OFFICE);
            
            // Check for time-off information (if available in BambooHR response)
            JsonNode timeOffNode = employeeNode.path("timeOff");
            if (!timeOffNode.isMissingNode() && timeOffNode.isArray()) {
                // Process current time-off requests
                for (JsonNode timeOff : timeOffNode) {
                    String status = timeOff.path("status").asText();
                    String startDate = timeOff.path("start").asText();
                    String endDate = timeOff.path("end").asText();
                    
                    if ("approved".equalsIgnoreCase(status) && !startDate.isEmpty() && !endDate.isEmpty()) {
                        try {
                            LocalDate start = LocalDate.parse(startDate);
                            LocalDate end = LocalDate.parse(endDate);
                            LocalDate today = LocalDate.now();
                            
                            if (!today.isBefore(start) && !today.isAfter(end)) {
                                // Employee is currently on time off
                                developer.setCurrentStatus(Developer.EmployeeStatus.VACATION);
                                developer.setStatusUntil(end);
                                break;
                            }
                        } catch (Exception e) {
                            logger.warn("Failed to parse time-off dates for employee: {}", developer.getEmployeeId());
                        }
                    }
                }
            }
            
            return developer;
            
        } catch (Exception e) {
            logger.error("Failed to map JSON to Developer object", e);
            return null;
        }
    }
    
    /**
     * Check if an employee is a developer based on job title or department
     */
    private boolean isDeveloper(Developer employee) {
        String jobTitle = employee.getJobTitle() != null ? employee.getJobTitle().toLowerCase() : "";
        String department = employee.getDepartment() != null ? employee.getDepartment().toLowerCase() : "";
        
        // Define keywords that indicate a developer role
        String[] developerKeywords = {
            "developer", "engineer", "programmer", "architect", "dev", "software", 
            "frontend", "backend", "fullstack", "full-stack", "mobile", "web",
            "senior developer", "junior developer", "lead developer", "principal engineer"
        };
        
        for (String keyword : developerKeywords) {
            if (jobTitle.contains(keyword) || department.contains(keyword)) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Determine team name based on job title and department
     */
    private String determineTeamFromJobTitle(String jobTitle, String department) {
        if (jobTitle == null && department == null) {
            return "Backend Team"; // Default
        }
        
        String title = (jobTitle != null ? jobTitle.toLowerCase() : "");
        String dept = (department != null ? department.toLowerCase() : "");
        String combined = title + " " + dept;
        
        // Frontend keywords
        if (combined.contains("frontend") || combined.contains("front-end") || 
            combined.contains("react") || combined.contains("angular") || 
            combined.contains("vue") || combined.contains("ui") || 
            combined.contains("ux")) {
            return "Frontend Team";
        }
        
        // Backend keywords
        if (combined.contains("backend") || combined.contains("back-end") || 
            combined.contains("api") || combined.contains("server") || 
            combined.contains("database") || combined.contains("java") ||
            combined.contains("spring") || combined.contains("microservice")) {
            return "Backend Team";
        }
        
        // DevOps keywords
        if (combined.contains("devops") || combined.contains("infrastructure") || 
            combined.contains("deployment") || combined.contains("cloud") || 
            combined.contains("aws") || combined.contains("docker") || 
            combined.contains("kubernetes") || combined.contains("ci/cd")) {
            return "DevOps Team";
        }
        
        // QA keywords
        if (combined.contains("qa") || combined.contains("quality") || 
            combined.contains("test") || combined.contains("automation")) {
            return "QA Team";
        }
        
        // Mobile keywords
        if (combined.contains("mobile") || combined.contains("android") || 
            combined.contains("ios") || combined.contains("flutter") || 
            combined.contains("react native")) {
            return "Mobile Team";
        }
        
        // Default to Full Stack for general developer roles
        return "Full Stack Team";
    }
    
    /**
     * Infer timezone from location information
     */
    private String inferTimezoneFromLocation(String city, String country) {
        if (country == null || country.isEmpty()) {
            return "UTC"; // Default fallback
        }
        
        String countryLower = country.toLowerCase();
        String cityLower = city != null ? city.toLowerCase() : "";
        
        // Common timezone mappings based on country/city
        if (countryLower.contains("bulgaria") || cityLower.contains("sofia")) {
            return "Europe/Sofia";
        } else if (countryLower.contains("germany") || cityLower.contains("berlin") || cityLower.contains("munich")) {
            return "Europe/Berlin";
        } else if (countryLower.contains("united kingdom") || countryLower.contains("uk") || cityLower.contains("london")) {
            return "Europe/London";
        } else if (countryLower.contains("france") || cityLower.contains("paris")) {
            return "Europe/Paris";
        } else if (countryLower.contains("netherlands") || cityLower.contains("amsterdam")) {
            return "Europe/Amsterdam";
        } else if (countryLower.contains("united states") || countryLower.contains("usa")) {
            // Default to Eastern Time for US, could be enhanced with city-specific logic
            if (cityLower.contains("new york") || cityLower.contains("boston") || cityLower.contains("miami")) {
                return "America/New_York";
            } else if (cityLower.contains("los angeles") || cityLower.contains("san francisco") || cityLower.contains("seattle")) {
                return "America/Los_Angeles";
            } else if (cityLower.contains("chicago") || cityLower.contains("dallas")) {
                return "America/Chicago";
            } else {
                return "America/New_York"; // Default to Eastern
            }
        } else if (countryLower.contains("canada")) {
            if (cityLower.contains("toronto") || cityLower.contains("montreal")) {
                return "America/Toronto";
            } else if (cityLower.contains("vancouver")) {
                return "America/Vancouver";
            } else {
                return "America/Toronto"; // Default to Eastern
            }
        } else if (countryLower.contains("australia")) {
            if (cityLower.contains("sydney") || cityLower.contains("melbourne")) {
                return "Australia/Sydney";
            } else {
                return "Australia/Sydney"; // Default
            }
        } else if (countryLower.contains("india")) {
            return "Asia/Kolkata";
        } else if (countryLower.contains("japan")) {
            return "Asia/Tokyo";
        } else if (countryLower.contains("china")) {
            return "Asia/Shanghai";
        }
        
        // Default fallback to UTC if country not recognized
        return "UTC";
    }
    
    /**
     * Fetch time-off data for all employees
     */
    private Map<String, TimeOffStatus> fetchAllEmployeesTimeOff() {
        Map<String, TimeOffStatus> timeOffData = new HashMap<>();
        
        if (!isConfigured()) {
            logger.warn("BambooHR not configured, cannot fetch time-off data");
            return timeOffData;
        }
        
        try {
            LocalDate today = LocalDate.now();
            LocalDate startDate = today.minusDays(90); // Look back 90 days for ongoing requests
            LocalDate endDate = today.plusDays(30); // Look ahead 30 days
            
            String url = String.format("https://api.bamboohr.com/api/gateway.php/%s/v1/time_off/requests", companyDomain);
            String queryParams = String.format("?start=%s&end=%s", 
                                             startDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                             endDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
            
            logger.info("Calling BambooHR time-off API: {}{}", url, queryParams);
            
            Request request = new Request.Builder()
                    .url(url + queryParams)
                    .header("Authorization", "Basic " + Base64.getEncoder().encodeToString((apiKey + ":x").getBytes()))
                    .header("Accept", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                logger.info("BambooHR time-off API response: {} {}", response.code(), response.message());
                
                if (!response.isSuccessful()) {
                    logger.warn("Failed to fetch time-off data: {} {}", response.code(), response.message());
                    return timeOffData;
                }
                
                String responseBody = response.body().string();
                logger.debug("BambooHR time-off API response body: {}", responseBody);
                JsonNode rootNode = objectMapper.readTree(responseBody);
                
                if (rootNode.isArray()) {
                    logger.info("Processing {} time-off requests from BambooHR", rootNode.size());
                    for (JsonNode requestNode : rootNode) {
                        String employeeId = requestNode.path("employeeId").asText();
                        String startDateStr = requestNode.path("start").asText();
                        String endDateStr = requestNode.path("end").asText();
                        String type = requestNode.path("type").path("name").asText();
                        String status = requestNode.path("status").asText();
                        
                        logger.debug("Time-off request: employeeId={}, start={}, end={}, type={}, status={}", 
                                   employeeId, startDateStr, endDateStr, type, status);
                        
                        if (!employeeId.isEmpty() && !startDateStr.isEmpty()) {
                            LocalDate requestStartDate = LocalDate.parse(startDateStr);
                            LocalDate requestEndDate = endDateStr.isEmpty() ? requestStartDate : LocalDate.parse(endDateStr);
                            
                            // Check if the time-off is currently active (today is within the range)
                            // and if it's approved or any other valid status
                            boolean isActive = !today.isBefore(requestStartDate) && !today.isAfter(requestEndDate);
                            // If status is empty or null, treat it as approved (BambooHR might not return status for approved requests)
                            boolean isValidStatus = status == null || status.isEmpty() || 
                                                  "approved".equalsIgnoreCase(status) || 
                                                  "active".equalsIgnoreCase(status) ||
                                                  "confirmed".equalsIgnoreCase(status);
                            
                            logger.debug("Time-off evaluation for employee {}: isActive={}, isValidStatus={}, status='{}', today={}", 
                                       employeeId, isActive, isValidStatus, status, today);
                            
                            if (isActive && isValidStatus) {
                                Developer.EmployeeStatus employeeStatus = mapTimeOffTypeToStatus(type);
                                timeOffData.put(employeeId, new TimeOffStatus(employeeStatus, requestEndDate));
                                logger.info("Found active time-off for employee {}: {} ({}) until {}", 
                                           employeeId, employeeStatus, type, requestEndDate);
                            }
                        }
                    }
                } else {
                    logger.warn("BambooHR time-off API response is not an array: {}", rootNode.getNodeType());
                }
                
                logger.info("Fetched time-off data for {} employees", timeOffData.size());
                
            }
        } catch (Exception e) {
            logger.error("Failed to fetch time-off data from BambooHR", e);
        }
        
        return timeOffData;
    }
    
    /**
     * Map BambooHR time-off type to our EmployeeStatus enum
     */
    private Developer.EmployeeStatus mapTimeOffTypeToStatus(String timeOffType) {
        if (timeOffType == null) {
            return Developer.EmployeeStatus.OFFICE;
        }
        
        String type = timeOffType.toLowerCase();
        if (type.contains("vacation") || type.contains("holiday") || type.contains("pto")) {
            return Developer.EmployeeStatus.VACATION;
        } else if (type.contains("sick") || type.contains("medical")) {
            return Developer.EmployeeStatus.SICK_LEAVE;
        } else if (type.contains("work from home") || type.contains("wfh") || type.contains("remote")) {
            return Developer.EmployeeStatus.WFH;
        } else if (type.contains("business") || type.contains("travel")) {
            return Developer.EmployeeStatus.BUSINESS_TRIP;
        }
        
        // Default to WFH for unknown time-off types that aren't clearly vacation/sick
        return Developer.EmployeeStatus.WFH;
    }
    
    /**
     * Public method to fetch time-off data for use by other services
     */
    public Map<String, TimeOffStatus> fetchTimeOffData() {
        return fetchAllEmployeesTimeOff();
    }
    
    /**
     * Helper class to hold time-off status information
     */
    public static class TimeOffStatus {
        public final Developer.EmployeeStatus status;
        public final LocalDate endDate;
        
        public TimeOffStatus(Developer.EmployeeStatus status, LocalDate endDate) {
            this.status = status;
            this.endDate = endDate;
        }
    }
    
    /**
     * Determine developer role based on job title
     */
    private Developer.DeveloperRole determineRoleFromJobTitle(String jobTitle) {
        if (jobTitle == null) {
            return Developer.DeveloperRole.REGULAR_DEVELOPER; // Default
        }
        
        String title = jobTitle.toLowerCase();
        
        if (title.contains("junior") || title.contains("jr")) {
            return Developer.DeveloperRole.JUNIOR_DEVELOPER;
        }
        
        if (title.contains("senior") || title.contains("sr")) {
            return Developer.DeveloperRole.SENIOR_DEVELOPER;
        }
        
        if (title.contains("lead") || title.contains("team lead") || 
            title.contains("tech lead") || title.contains("technical lead")) {
            return Developer.DeveloperRole.LEAD_DEVELOPER;
        }
        
        if (title.contains("architect") || title.contains("principal")) {
            return Developer.DeveloperRole.LEAD_DEVELOPER;
        }
        
        // Default to REGULAR_DEVELOPER for general roles
        return Developer.DeveloperRole.REGULAR_DEVELOPER;
    }
    
    /**
     * Get the full name of a manager by their employee ID
     */
    private String getManagerFullName(String managerId, List<Developer> allEmployees) {
        for (Developer employee : allEmployees) {
            if (managerId.equals(employee.getEmployeeId())) {
                return employee.getFirstName() + " " + employee.getLastName();
            }
        }
        return null;
    }
    
    public void fetchEmployeeInfo(String employeeId) {
        // Mock: Fetch employee details, department, hire date
        System.out.println("Fetching BambooHR employee info for: " + employeeId);
    }
}
