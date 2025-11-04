package com.tfx.oracle.system.model;

import java.time.LocalDateTime;

public class ServerInfo {
    
    private Long id;
    private String name;
    private String hostname;
    private Integer port;
    private String username;
    private ServerStatus status;
    private Double cpuUsage;
    private Double memoryUsage;
    private Double diskUsage;
    private LocalDateTime lastCheck;
    
    // Constructors
    public ServerInfo() {}
    
    public ServerInfo(String name, String hostname, Integer port, String username) {
        this.name = name;
        this.hostname = hostname;
        this.port = port;
        this.username = username;
        this.status = ServerStatus.UNKNOWN;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getHostname() { return hostname; }
    public void setHostname(String hostname) { this.hostname = hostname; }
    
    public Integer getPort() { return port; }
    public void setPort(Integer port) { this.port = port; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public ServerStatus getStatus() { return status; }
    public void setStatus(ServerStatus status) { this.status = status; }
    
    public Double getCpuUsage() { return cpuUsage; }
    public void setCpuUsage(Double cpuUsage) { this.cpuUsage = cpuUsage; }
    
    public Double getMemoryUsage() { return memoryUsage; }
    public void setMemoryUsage(Double memoryUsage) { this.memoryUsage = memoryUsage; }
    
    public Double getDiskUsage() { return diskUsage; }
    public void setDiskUsage(Double diskUsage) { this.diskUsage = diskUsage; }
    
    public LocalDateTime getLastCheck() { return lastCheck; }
    public void setLastCheck(LocalDateTime lastCheck) { this.lastCheck = lastCheck; }
    
    public enum ServerStatus {
        ONLINE, OFFLINE, WARNING, UNKNOWN
    }
}
