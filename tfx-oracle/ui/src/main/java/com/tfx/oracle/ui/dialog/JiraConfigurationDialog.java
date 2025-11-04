package com.tfx.oracle.ui.dialog;

import com.tfx.oracle.people.config.ConfigurationManager;
import com.tfx.oracle.people.database.DatabaseManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dialog for configuring Jira integration settings
 */
public class JiraConfigurationDialog {
    private static final Logger logger = LoggerFactory.getLogger(JiraConfigurationDialog.class);
    
    private final ConfigurationManager configManager;
    private Stage dialogStage;
    private TextField baseUrlField;
    private TextField usernameField;
    private PasswordField apiTokenField;
    private Label statusLabel;
    private boolean configurationSaved = false;
    
    public JiraConfigurationDialog() {
        this.configManager = new ConfigurationManager(DatabaseManager.getInstance());
        createDialog();
    }
    
    private void createDialog() {
        dialogStage = new Stage();
        dialogStage.setTitle("Jira Configuration");
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setResizable(false);
        
        GridPane grid = new GridPane();
        grid.setPadding(new Insets(20));
        grid.setHgap(10);
        grid.setVgap(15);
        
        // Title
        Label titleLabel = new Label("Configure Jira Integration");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        grid.add(titleLabel, 0, 0, 2, 1);
        
        // Instructions
        Label instructionsLabel = new Label(
            "To connect to your Jira instance, you'll need:\n" +
            "1. Your Jira base URL (e.g., https://yourcompany.atlassian.net)\n" +
            "2. Your Jira username/email\n" +
            "3. A Jira API token (create one at id.atlassian.com)"
        );
        instructionsLabel.setStyle("-fx-text-fill: #666666; -fx-font-size: 11px;");
        instructionsLabel.setWrapText(true);
        instructionsLabel.setMaxWidth(400);
        grid.add(instructionsLabel, 0, 1, 2, 1);
        
        // Base URL field
        Label baseUrlLabel = new Label("Jira Base URL:");
        baseUrlField = new TextField();
        baseUrlField.setPromptText("https://yourcompany.atlassian.net");
        baseUrlField.setPrefWidth(300);
        grid.add(baseUrlLabel, 0, 2);
        grid.add(baseUrlField, 1, 2);
        
        // Username field
        Label usernameLabel = new Label("Username/Email:");
        usernameField = new TextField();
        usernameField.setPromptText("your.email@company.com");
        usernameField.setPrefWidth(300);
        grid.add(usernameLabel, 0, 3);
        grid.add(usernameField, 1, 3);
        
        // API Token field
        Label apiTokenLabel = new Label("API Token:");
        apiTokenField = new PasswordField();
        apiTokenField.setPromptText("Your Jira API token");
        apiTokenField.setPrefWidth(300);
        grid.add(apiTokenLabel, 0, 4);
        grid.add(apiTokenField, 1, 4);
        
        // API Token help link
        Hyperlink apiTokenHelp = new Hyperlink("How to get an API token?");
        apiTokenHelp.setOnAction(e -> {
            // Open browser to Atlassian API token page
            try {
                java.awt.Desktop.getDesktop().browse(
                    java.net.URI.create("https://id.atlassian.com/manage-profile/security/api-tokens")
                );
            } catch (Exception ex) {
                logger.warn("Failed to open browser for API token help", ex);
                showAlert("Info", "Go to: https://id.atlassian.com/manage-profile/security/api-tokens\nto create an API token");
            }
        });
        grid.add(apiTokenHelp, 1, 5);
        
        // Status label
        statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: #666666;");
        grid.add(statusLabel, 0, 6, 2, 1);
        
        // Buttons
        HBox buttonBox = new HBox(10);
        Button testButton = new Button("Test Connection");
        Button saveButton = new Button("Save");
        Button cancelButton = new Button("Cancel");
        
        testButton.setOnAction(e -> testConnection());
        saveButton.setOnAction(e -> saveConfiguration());
        cancelButton.setOnAction(e -> dialogStage.close());
        
        buttonBox.getChildren().addAll(testButton, saveButton, cancelButton);
        grid.add(buttonBox, 0, 7, 2, 1);
        
        // Load existing configuration if available
        loadExistingConfiguration();
        
        Scene scene = new Scene(grid, 450, 400);
        dialogStage.setScene(scene);
    }
    
    private void loadExistingConfiguration() {
        configManager.getJiraBaseUrl().ifPresent(baseUrlField::setText);
        configManager.getJiraUsername().ifPresent(usernameField::setText);
        // Don't load API token for security reasons
        
        if (configManager.isJiraConfigured()) {
            statusLabel.setText("✓ Jira is currently configured");
            statusLabel.setStyle("-fx-text-fill: green;");
        } else {
            statusLabel.setText("⚠ Jira is not configured");
            statusLabel.setStyle("-fx-text-fill: orange;");
        }
    }
    
    private void testConnection() {
        String baseUrl = baseUrlField.getText().trim();
        String username = usernameField.getText().trim();
        String apiToken = apiTokenField.getText().trim();
        
        if (baseUrl.isEmpty() || username.isEmpty() || apiToken.isEmpty()) {
            showAlert("Error", "Please fill in all fields before testing the connection.");
            return;
        }
        
        statusLabel.setText("Testing connection...");
        statusLabel.setStyle("-fx-text-fill: blue;");
        
        // Test the connection in a background thread
        new Thread(() -> {
            try {
                // Create a temporary JiraIntegrationService to test
                com.tfx.oracle.people.service.JiraIntegrationService testService = 
                    new com.tfx.oracle.people.service.JiraIntegrationService();
                testService.configure(baseUrl, username, apiToken);
                
                // Try to fetch a small amount of data to test the connection
                java.time.LocalDate today = java.time.LocalDate.now();
                java.time.LocalDate lastWeek = today.minusWeeks(1);
                
                var tickets = testService.fetchTicketsByEmail(username, lastWeek, today);
                
                Platform.runLater(() -> {
                    statusLabel.setText("✓ Connection successful! Found " + tickets.size() + " tickets in the last week.");
                    statusLabel.setStyle("-fx-text-fill: green;");
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusLabel.setText("✗ Connection failed: " + e.getMessage());
                    statusLabel.setStyle("-fx-text-fill: red;");
                });
                logger.error("Jira connection test failed", e);
            }
        }).start();
    }
    
    private void saveConfiguration() {
        String baseUrl = baseUrlField.getText().trim();
        String username = usernameField.getText().trim();
        String apiToken = apiTokenField.getText().trim();
        
        if (baseUrl.isEmpty() || username.isEmpty() || apiToken.isEmpty()) {
            showAlert("Error", "Please fill in all fields before saving.");
            return;
        }
        
        try {
            configManager.setJiraConfig(baseUrl, username, apiToken);
            configurationSaved = true;
            statusLabel.setText("✓ Configuration saved successfully!");
            statusLabel.setStyle("-fx-text-fill: green;");
            
            showAlert("Success", "Jira configuration saved successfully!\n\n" +
                     "The system will now fetch real Jira data instead of mock data.");
            
            dialogStage.close();
            
        } catch (Exception e) {
            logger.error("Failed to save Jira configuration", e);
            showAlert("Error", "Failed to save configuration: " + e.getMessage());
        }
    }
    
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    public boolean showAndWait() {
        dialogStage.showAndWait();
        return configurationSaved;
    }
    
    public static void main(String[] args) {
        // For testing the dialog standalone
        javafx.application.Platform.runLater(() -> {
            new JiraConfigurationDialog().showAndWait();
        });
    }
}
