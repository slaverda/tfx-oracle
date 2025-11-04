package com.tfx.oracle.system.model;

import java.time.LocalDateTime;

public class ServiceInfo {
    
    private Long id;
    private String name;
    private String serviceName; // systemd service name
    private ServerInfo server;
    private ServiceStatus status;
    private LocalDateTime lastCheck;
    private String description;
    
    // Constructors
    public ServiceInfo() {}
    
    public ServiceInfo(String name, String serviceName, ServerInfo server) {
        this.name = name;
        this.serviceName = serviceName;
        this.server = server;
        this.status = ServiceStatus.UNKNOWN;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    
    public ServerInfo getServer() { return server; }
    public void setServer(ServerInfo server) { this.server = server; }
    
    public ServiceStatus getStatus() { return status; }
    public void setStatus(ServiceStatus status) { this.status = status; }
    
    public LocalDateTime getLastCheck() { return lastCheck; }
    public void setLastCheck(LocalDateTime lastCheck) { this.lastCheck = lastCheck; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public enum ServiceStatus {
        ACTIVE, INACTIVE, FAILED, UNKNOWN
    }
}
