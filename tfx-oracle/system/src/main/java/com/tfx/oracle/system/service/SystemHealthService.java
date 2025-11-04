package com.tfx.oracle.system.service;

import com.tfx.oracle.system.model.ServerInfo;
import com.tfx.oracle.system.model.ServiceInfo;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.ArrayList;

public class SystemHealthService {

    private final SshConnectionService sshConnectionService;
    private final List<ServerInfo> mockServers;

    public SystemHealthService() {
        this.sshConnectionService = new SshConnectionService();
        this.mockServers = new ArrayList<>();
        initializeMockServers();
    }

    public List<ServerInfo> getAllServers() {
        return new ArrayList<>(mockServers);
    }

    public ServerInfo updateServerHealth(Long serverId) {
        ServerInfo server = mockServers.stream()
                .filter(s -> s.getId().equals(serverId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Server not found"));

        // Mock health check - in real implementation, this would use SSH
        updateServerMetrics(server);
        server.setLastCheck(LocalDateTime.now());
        
        return server;
    }

    public List<ServiceInfo> getServerServices(Long serverId) {
        ServerInfo server = mockServers.stream()
                .filter(s -> s.getId().equals(serverId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Server not found"));
        
        // Mock service data - in real implementation, this would query via SSH
        return generateMockServices(server);
    }

    public void restartService(Long serverId, String serviceName) {
        // Mock implementation - in real implementation, this would execute SSH command
        System.out.println("Restarting service " + serviceName + " on server " + serverId);
        // sshConnectionService.executeCommand(serverId, "sudo systemctl restart " + serviceName);
    }

    public void stopService(Long serverId, String serviceName) {
        // Mock implementation
        System.out.println("Stopping service " + serviceName + " on server " + serverId);
        // sshConnectionService.executeCommand(serverId, "sudo systemctl stop " + serviceName);
    }

    public String getServiceLogs(Long serverId, String serviceName) {
        // Mock implementation - in real implementation, this would fetch logs via SSH
        return generateMockLogs(serviceName);
    }

    private void initializeMockServers() {
        List<ServerInfo> servers = Arrays.asList(
            new ServerInfo("Production Server 1", "prod-server-1.tfx.com", 22, "admin"),
            new ServerInfo("Production Server 2", "prod-server-2.tfx.com", 22, "admin"),
            new ServerInfo("Staging Server", "staging.tfx.com", 22, "deploy"),
            new ServerInfo("Database Server", "db.tfx.com", 22, "dbadmin")
        );

        // Assign mock IDs and initialize metrics
        long id = 1L;
        for (ServerInfo server : servers) {
            server.setId(id++);
            updateServerMetrics(server);
            server.setLastCheck(LocalDateTime.now());
            mockServers.add(server);
        }
    }

    private void updateServerMetrics(ServerInfo server) {
        Random random = new Random();
        
        // Generate realistic mock metrics
        server.setCpuUsage(15.0 + random.nextDouble() * 70.0);
        server.setMemoryUsage(30.0 + random.nextDouble() * 50.0);
        server.setDiskUsage(20.0 + random.nextDouble() * 60.0);
        
        // Determine status based on metrics
        if (server.getCpuUsage() > 80 || server.getMemoryUsage() > 85 || server.getDiskUsage() > 90) {
            server.setStatus(ServerInfo.ServerStatus.WARNING);
        } else if (server.getCpuUsage() > 95 || server.getMemoryUsage() > 95) {
            server.setStatus(ServerInfo.ServerStatus.OFFLINE);
        } else {
            server.setStatus(ServerInfo.ServerStatus.ONLINE);
        }
    }

    private List<ServiceInfo> generateMockServices(ServerInfo server) {
        return Arrays.asList(
            createMockService("Trading Engine", "trading-engine", server, ServiceInfo.ServiceStatus.ACTIVE),
            createMockService("Market Data Feed", "market-data", server, ServiceInfo.ServiceStatus.ACTIVE),
            createMockService("Risk Manager", "risk-manager", server, ServiceInfo.ServiceStatus.ACTIVE),
            createMockService("Order Gateway", "order-gateway", server, ServiceInfo.ServiceStatus.INACTIVE),
            createMockService("Database", "postgresql", server, ServiceInfo.ServiceStatus.ACTIVE)
        );
    }

    private ServiceInfo createMockService(String name, String serviceName, ServerInfo server, ServiceInfo.ServiceStatus status) {
        ServiceInfo service = new ServiceInfo(name, serviceName, server);
        service.setStatus(status);
        service.setLastCheck(LocalDateTime.now());
        service.setDescription("Mock service for " + name);
        return service;
    }

    private String generateMockLogs(String serviceName) {
        return String.format("""
            [%s] INFO  - Service %s started successfully
            [%s] INFO  - Processing request batch #1234
            [%s] WARN  - High memory usage detected: 78%%
            [%s] INFO  - Request processed successfully
            [%s] INFO  - Health check passed
            [%s] DEBUG - Connection pool status: 8/10 active
            [%s] INFO  - Scheduled maintenance completed
            """, 
            LocalDateTime.now().minusMinutes(10),
            serviceName,
            LocalDateTime.now().minusMinutes(8),
            LocalDateTime.now().minusMinutes(5),
            LocalDateTime.now().minusMinutes(3),
            LocalDateTime.now().minusMinutes(2),
            LocalDateTime.now().minusMinutes(1),
            LocalDateTime.now()
        );
    }
}
