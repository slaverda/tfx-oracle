package com.tfx.oracle.ui.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);
    private static final String DATABASE_URL = "jdbc:sqlite:tfx-oracle.db";
    private static DatabaseManager instance;
    private Connection connection;
    
    private DatabaseManager() {
        initializeDatabase();
    }
    
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }
    
    private void initializeDatabase() {
        try {
            // Load SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");
            
            // Create connection
            connection = DriverManager.getConnection(DATABASE_URL);
            connection.setAutoCommit(true);
            
            logger.info("SQLite database connection established: {}", DATABASE_URL);
            
            // Create tables if they don't exist
            createTables();
            
        } catch (ClassNotFoundException e) {
            logger.error("SQLite JDBC driver not found", e);
            throw new RuntimeException("SQLite JDBC driver not found", e);
        } catch (SQLException e) {
            logger.error("Failed to initialize database", e);
            throw new RuntimeException("Failed to initialize database", e);
        }
    }
    
    private void createTables() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            
            // Create developers table
            String createDevelopersTable = """
                CREATE TABLE IF NOT EXISTS developers (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id TEXT UNIQUE NOT NULL,
                    first_name TEXT NOT NULL,
                    last_name TEXT NOT NULL,
                    email TEXT NOT NULL,
                    department TEXT,
                    job_title TEXT,
                    manager_id TEXT,
                    hire_date TEXT,
                    status TEXT DEFAULT 'Active',
                    jira_username TEXT,
                    bitbucket_username TEXT,
                    sonarqube_username TEXT,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """;
            
            // Create developer_metrics table
            String createMetricsTable = """
                CREATE TABLE IF NOT EXISTS developer_metrics (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    developer_id INTEGER NOT NULL,
                    metric_date DATE NOT NULL,
                    
                    -- Jira Metrics
                    jira_tasks_completed INTEGER DEFAULT 0,
                    jira_tasks_reopened INTEGER DEFAULT 0,
                    jira_story_points REAL DEFAULT 0,
                    jira_avg_resolution_time REAL DEFAULT 0,
                    
                    -- Bitbucket Metrics
                    commits_count INTEGER DEFAULT 0,
                    pull_requests_created INTEGER DEFAULT 0,
                    pull_requests_merged INTEGER DEFAULT 0,
                    lines_of_code_added INTEGER DEFAULT 0,
                    lines_of_code_removed INTEGER DEFAULT 0,
                    
                    -- SonarQube Metrics
                    code_coverage REAL DEFAULT 0,
                    bugs_introduced INTEGER DEFAULT 0,
                    code_smells INTEGER DEFAULT 0,
                    technical_debt_ratio REAL DEFAULT 0,
                    duplicated_lines_density REAL DEFAULT 0,
                    
                    -- BambooHR Metrics
                    days_present INTEGER DEFAULT 0,
                    days_remote INTEGER DEFAULT 0,
                    days_vacation INTEGER DEFAULT 0,
                    days_sick INTEGER DEFAULT 0,
                    
                    -- Calculated Score
                    daily_score REAL DEFAULT 0,
                    
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    
                    FOREIGN KEY (developer_id) REFERENCES developers(id),
                    UNIQUE(developer_id, metric_date)
                )
            """;
            
            // Create configuration table for API settings
            String createConfigTable = """
                CREATE TABLE IF NOT EXISTS configuration (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    config_key TEXT UNIQUE NOT NULL,
                    config_value TEXT,
                    encrypted BOOLEAN DEFAULT FALSE,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """;
            
            stmt.execute(createDevelopersTable);
            stmt.execute(createMetricsTable);
            stmt.execute(createConfigTable);
            
            logger.info("Database tables created successfully");
        }
    }
    
    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                initializeDatabase();
            }
            return connection;
        } catch (SQLException e) {
            logger.error("Failed to get database connection", e);
            throw new RuntimeException("Failed to get database connection", e);
        }
    }
    
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed");
            }
        } catch (SQLException e) {
            logger.error("Error closing database connection", e);
        }
    }
}
