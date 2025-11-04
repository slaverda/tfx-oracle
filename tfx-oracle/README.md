# TFX Oracle - Control Center

A comprehensive desktop application built with **Java 21** and **JavaFX 21** for managing and monitoring trading systems and developer performance.

## Overview

TFX Oracle is an internal control center tool with two main modules:

### 🖥️ System Module
- **VPS Server Monitoring**: Real-time health monitoring (CPU, memory, disk usage)
- **Service Management**: Control systemd services with start/stop/restart capabilities
- **Live Logs Viewer**: Monitor application logs with auto-refresh
- **SSH Integration**: Secure connections to VPS servers using JSch
- **Health Indicators**: Red/yellow/green status indicators for quick assessment

### 👥 People Management Module
- **Developer Performance Tracking**: Comprehensive metrics from multiple sources
- **API Integrations**: 
  - **Jira**: Task completion, reopen rates, story points, resolution times
  - **Bitbucket**: Commits, pull requests, code changes
  - **SonarQube**: Code quality metrics, bugs, coverage, technical debt
  - **BambooHR**: Attendance, vacation, sick leave tracking
- **Scoring System**: Configurable quarterly performance scoring
- **Analytics Dashboard**: Performance trends, velocity charts, quality metrics
- **HR Calendar**: Office presence, remote work, and leave tracking

## Technology Stack

- **Language**: Java 21
- **UI Framework**: JavaFX 21
- **Build System**: Gradle (Kotlin DSL)
- **Database**: SQLite JDBC (lightweight, no ORM)
- **SSH**: JSch and Apache Mina SSHD
- **HTTP Client**: OkHttp for API integrations
- **JSON Processing**: Jackson
- **Logging**: SLF4J + Logback
- **Dependency Injection**: Custom ServiceFactory (lightweight)
- **Security**: Java Keystore for encrypted credentials (planned)

## Project Structure

```
tfx-oracle/
├── system/                 # System monitoring module
│   └── src/main/java/com/tfx/oracle/system/
│       ├── model/         # Server and service POJOs
│       └── service/       # Business logic and SSH integration
├── people/                # People management module
│   └── src/main/java/com/tfx/oracle/people/
│       ├── model/         # Developer and metrics POJOs
│       └── service/       # API integrations and scoring
├── ui/                    # JavaFX frontend
│   ├── src/main/java/com/tfx/oracle/ui/
│   │   ├── controller/    # JavaFX controllers
│   │   └── service/       # ServiceFactory for dependency injection
│   └── src/main/resources/
│       ├── fxml/          # UI layouts
│       └── css/           # Styling
└── build.gradle.kts       # Root build configuration
```

## Prerequisites

- **Java 21** or higher
- **Gradle 8.0+** (or use included wrapper)
- **Git** for version control

## Quick Start

### 1. Clone and Build

```bash
git clone <repository-url>
cd tfx-oracle
./gradlew build
```

### 2. Run the Application

```bash
./gradlew :ui:run
```

### 3. First Launch

On first launch, the application will:
- Initialize with mock server and developer data
- Display the main dashboard with navigation
- Show system and people dashboards with sample data

## Configuration

### Current Implementation

The application currently uses **mock data** for development and demonstration purposes. All services are implemented with sample data to showcase the UI and functionality.

### Future Database Configuration

For production use, SQLite integration can be added:

```properties
# SQLite Configuration (when implemented)
database.url=jdbc:sqlite:tfx-oracle.db
database.driver=org.sqlite.JDBC
```

### API Integration Setup

To enable real API integrations, implement the placeholder methods in:

- `JiraIntegrationService`
- `BitbucketIntegrationService` 
- `SonarQubeIntegrationService`
- `BambooHrIntegrationService`

Configuration properties can be added as needed:

```properties
# API Configuration (when implemented)
jira.base.url=https://your-jira-instance.atlassian.net
jira.api.token=your-jira-token

bitbucket.base.url=https://api.bitbucket.org/2.0
bitbucket.api.token=your-bitbucket-token

sonarqube.base.url=https://your-sonarqube-instance.com
sonarqube.api.token=your-sonar-token

bamboohr.base.url=https://api.bamboohr.com/api/gateway.php
bamboohr.api.key=your-bamboo-key
```

### SSH Configuration

For SSH connections to VPS servers:

1. Store SSH keys in Java Keystore
2. Configure server details in the System dashboard
3. Test connections before deployment

## Features

### System Dashboard
- **Server Overview**: Table showing all monitored servers
- **Real-time Metrics**: CPU, memory, and disk usage with color coding
- **Service Control**: Start, stop, restart services with one click
- **Log Monitoring**: Live log viewer with filtering capabilities
- **Health Alerts**: Automatic notifications for critical issues

### People Dashboard
- **Performance Metrics**: Comprehensive developer scoring system
- **Team Analytics**: Performance trends and comparisons
- **Individual Profiles**: Detailed metrics for each developer
- **Filtering**: By team, role, performance level
- **Trend Analysis**: Historical performance charts

## Development

### Building from Source

```bash
# Clean build
./gradlew clean build

# Run tests
./gradlew test

# Generate reports
./gradlew jacocoTestReport
```

### Module Development

Each module can be developed independently:

```bash
# System module only
./gradlew :system:build

# People module only
./gradlew :people:build

# UI module only
./gradlew :ui:build
```

### Adding New Features

1. **System Module**: Add new monitoring capabilities or SSH commands
2. **People Module**: Integrate additional APIs or metrics
3. **UI Module**: Create new dashboards or enhance existing ones

## Security Considerations

- **API Tokens**: Store in encrypted Java Keystore
- **SSH Keys**: Use key-based authentication, avoid passwords
- **Role-Based Access**: Implement user roles (Admin, Manager, Support)
- **Audit Logging**: Track all system changes and access

## Troubleshooting

### Common Issues

1. **JavaFX Module Issues**: Ensure JavaFX is properly configured in your IDE
2. **Database Lock**: Close any existing connections to SQLite database
3. **SSH Connection Failures**: Verify network connectivity and credentials
4. **API Rate Limits**: Implement proper retry mechanisms and caching

### Logs

Application logs are available in:
- Console output during development
- Log files in `logs/` directory (production)

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests for new functionality
5. Submit a pull request

## License

Internal use only - TFX Trading Systems

## Support

For technical support or feature requests, contact the development team.

---

**Version**: 1.0.0  
**Last Updated**: January 2024  
**Maintainer**: TFX Development Team
