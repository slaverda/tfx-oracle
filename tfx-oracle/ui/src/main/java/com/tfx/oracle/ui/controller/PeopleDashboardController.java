package com.tfx.oracle.ui.controller;

import com.tfx.oracle.people.model.Developer;
import com.tfx.oracle.people.model.DeveloperMetrics;
import com.tfx.oracle.people.service.PeopleMetricsService;
import com.tfx.oracle.ui.dialog.TeamManagementDialog;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.util.Duration;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class PeopleDashboardController implements Initializable {

    @FXML
    private TableView<Developer> developersTable;
    
    @FXML
    private TableColumn<Developer, String> nameColumn;
    
    @FXML
    private TableColumn<Developer, String> roleColumn;
    
    @FXML
    private TableColumn<Developer, String> teamColumn;
    
    @FXML
    private TableColumn<Developer, String> categoryColumn;
    
    @FXML
    private TableColumn<Developer, String> statusColumn;
    
    @FXML
    private TableColumn<Developer, Void> actionsColumn;
    
    
    @FXML
    private ComboBox<Developer.DeveloperRole> roleFilter;
    
    @FXML
    private ComboBox<Developer.DeveloperCategory> categoryFilter;
    
    @FXML
    private ComboBox<String> teamFilter;
    
    @FXML
    private TextField unifiedSearchField;
    
    @FXML
    private Button refreshButton;
    
    @FXML
    private Label totalDevelopersLabel;
    
    @FXML
    private Label avgScoreLabel;
    
    @FXML
    private Label topPerformerLabel;
    
    @FXML
    private TextArea developerDetailsArea;
    
    @FXML
    private TextArea teamDetailsArea;

    private PeopleMetricsService peopleMetricsService;
    private Timeline timeRefreshTimer;

    private ObservableList<Developer> developersList = FXCollections.observableArrayList();
    private ObservableList<Developer> filteredDevelopersList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupDevelopersTable();
        setupFilters();
        loadDevelopersData();
        setupTimeRefreshTimer();
        
        // Initialize Developer Details area with placeholder text
        developerDetailsArea.setText("Select a developer from the table to view detailed information...");
        
        // Initialize Team Details area with placeholder text
        teamDetailsArea.setText("Select a developer to view team information...");
        
        // Set up developer selection listener
        developersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            System.out.println("DEBUG: Selection changed. Old: " + (oldSelection != null ? oldSelection.getName() : "null") + 
                             ", New: " + (newSelection != null ? newSelection.getName() : "null"));
            if (newSelection != null) {
                showDeveloperDetails(newSelection);
                showTeamDetails(newSelection);
            } else {
                // Clear details when no selection
                Platform.runLater(() -> {
                    developerDetailsArea.setText("Select a developer to view details...");
                    teamDetailsArea.setText("Select a developer to view team information...");
                });
            }
        });
    }

    private void setupDevelopersTable() {
        // Set responsive column resize policy
        developersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        roleColumn.setCellValueFactory(new PropertyValueFactory<>("role"));
        
        // Custom cell factory for team to show effective team name
        teamColumn.setCellValueFactory(cellData -> {
            Developer developer = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(developer.getEffectiveTeamName());
        });
        
        // Custom cell factory for category
        categoryColumn.setCellValueFactory(cellData -> {
            Developer developer = cellData.getValue();
            Developer.DeveloperCategory category = developer.getCategory();
            return new javafx.beans.property.SimpleStringProperty(
                category != null ? category.getDisplayName() : "Unassigned"
            );
        });
        
        // Custom cell factory for status with formatted display and color coding
        statusColumn.setCellValueFactory(cellData -> {
            Developer developer = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(developer.getFormattedStatus());
        });
        statusColumn.setCellFactory(column -> new TableCell<Developer, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    // BambooHR-style color coding based on status
                    if (status.toLowerCase().contains("work from home") || status.toLowerCase().contains("wfh")) {
                        setStyle("-fx-text-fill: #4caf50; -fx-font-weight: bold;"); // Green for WFH (BambooHR style)
                    } else if (status.toLowerCase().contains("vacation")) {
                        setStyle("-fx-text-fill: #9c27b0; -fx-font-weight: bold;"); // Purple for Vacation (BambooHR style)
                    } else if (status.toLowerCase().contains("office")) {
                        setStyle("-fx-text-fill: #607d8b; -fx-font-weight: bold;"); // Blue-gray for Office
                    } else if (status.toLowerCase().contains("sick")) {
                        setStyle("-fx-text-fill: #f44336; -fx-font-weight: bold;"); // Red for Sick Leave
                    } else if (status.toLowerCase().contains("business trip")) {
                        setStyle("-fx-text-fill: #ff9800; -fx-font-weight: bold;"); // Orange for Business Trip
                    } else {
                        setStyle("-fx-text-fill: #424242; -fx-font-weight: normal;"); // Default gray
                    }
                }
            }
        });
        
        // Actions column with buttons
        actionsColumn.setCellFactory(column -> new TableCell<Developer, Void>() {
            private final Button refreshBtn = new Button("↻");
            private final Button detailsBtn = new Button("👁");
            private final Button teamBtn = new Button("👥");
            
            {
                // Style buttons for better readability
                refreshBtn.setMinWidth(30);
                refreshBtn.setPrefWidth(30);
                refreshBtn.setMaxWidth(30);
                refreshBtn.setTooltip(new Tooltip("Refresh developer metrics"));
                refreshBtn.setStyle("-fx-font-size: 12px; -fx-padding: 2 4 2 4;");
                
                detailsBtn.setMinWidth(30);
                detailsBtn.setPrefWidth(30);
                detailsBtn.setMaxWidth(30);
                detailsBtn.setTooltip(new Tooltip("View developer details"));
                detailsBtn.setStyle("-fx-font-size: 12px; -fx-padding: 2 4 2 4;");
                
                teamBtn.setMinWidth(30);
                teamBtn.setPrefWidth(30);
                teamBtn.setMaxWidth(30);
                teamBtn.setTooltip(new Tooltip("Manage team assignment"));
                teamBtn.setStyle("-fx-font-size: 12px; -fx-padding: 2 4 2 4;");
                
                refreshBtn.setOnAction(event -> {
                    Developer developer = getTableView().getItems().get(getIndex());
                    refreshDeveloperMetrics(developer);
                });
                
                detailsBtn.setOnAction(event -> {
                    Developer developer = getTableView().getItems().get(getIndex());
                    showDeveloperDetails(developer);
                });
                
                teamBtn.setOnAction(event -> {
                    Developer developer = getTableView().getItems().get(getIndex());
                    showTeamManagementDialog(developer);
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    HBox buttons = new HBox(2);
                    buttons.setAlignment(javafx.geometry.Pos.CENTER);
                    buttons.getChildren().addAll(refreshBtn, detailsBtn, teamBtn);
                    setGraphic(buttons);
                }
            }
        });
        
        developersTable.setItems(filteredDevelopersList);
    }
    
    private void setupTimeRefreshTimer() {
        // Create a timeline that refreshes the local time column every minute
        timeRefreshTimer = new Timeline(new KeyFrame(Duration.minutes(1), e -> {
            // Refresh the table to update local time displays
            Platform.runLater(() -> {
                developersTable.refresh();
            });
        }));
        timeRefreshTimer.setCycleCount(Animation.INDEFINITE);
        timeRefreshTimer.play();
    }

    private void setupFilters() {
        // Setup team filter (will be populated dynamically)
        teamFilter.getItems().add(null); // Add "All" option
        teamFilter.setValue(null);
        teamFilter.setConverter(new StringConverter<String>() {
            @Override
            public String toString(String teamName) {
                return teamName == null ? "All Teams" : teamName;
            }
            
            @Override
            public String fromString(String string) {
                return "All Teams".equals(string) ? null : string;
            }
        });
        
        // Setup role filter
        roleFilter.getItems().addAll(Developer.DeveloperRole.values());
        roleFilter.getItems().add(0, null); // Add "All" option
        roleFilter.setValue(null);
        roleFilter.setConverter(new StringConverter<Developer.DeveloperRole>() {
            @Override
            public String toString(Developer.DeveloperRole role) {
                return role == null ? "All Roles" : role.toString();
            }
            
            @Override
            public Developer.DeveloperRole fromString(String string) {
                return "All Roles".equals(string) ? null : Developer.DeveloperRole.valueOf(string);
            }
        });
        
        // Setup category filter
        categoryFilter.getItems().addAll(Developer.DeveloperCategory.values());
        categoryFilter.getItems().add(0, null); // Add "All" option
        categoryFilter.setValue(null);
        categoryFilter.setConverter(new StringConverter<Developer.DeveloperCategory>() {
            @Override
            public String toString(Developer.DeveloperCategory category) {
                return category == null ? "All Categories" : category.getDisplayName();
            }
            
            @Override
            public Developer.DeveloperCategory fromString(String string) {
                return "All Categories".equals(string) ? null : Developer.DeveloperCategory.valueOf(string);
            }
        });
        
        // Add listeners for filters
        teamFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        roleFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        categoryFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        
        // Add listener for unified search field
        unifiedSearchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }


    @FXML
    private void onRefreshClick() {
        // Force refresh from BambooHR (invalidates cache and syncs fresh data)
        if (peopleMetricsService != null) {
            // Run in background thread to avoid blocking UI
            Task<Void> refreshTask = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    peopleMetricsService.forceRefreshFromBambooHR();
                    return null;
                }
                
                @Override
                protected void succeeded() {
                    Platform.runLater(() -> {
                        loadDevelopersData();
                        refreshAllMetrics();
                    });
                }
                
                @Override
                protected void failed() {
                    Platform.runLater(() -> {
                        // Fallback to regular load if force refresh fails
                        loadDevelopersData();
                        refreshAllMetrics();
                    });
                }
            };
            
            new Thread(refreshTask).start();
        } else {
            // Fallback if service is not available
            loadDevelopersData();
            refreshAllMetrics();
        }
    }

    private void loadDevelopersData() {
        System.out.println("DEBUG: loadDevelopersData() called");
        System.out.println("DEBUG: peopleMetricsService is " + (peopleMetricsService != null ? "NOT NULL" : "NULL"));
        
        if (peopleMetricsService == null) {
            System.err.println("ERROR: peopleMetricsService is null! Service injection failed.");
            Platform.runLater(() -> {
                totalDevelopersLabel.setText("ERROR");
                avgScoreLabel.setText("Service not injected");
            });
            return;
        }
        
        Task<List<Developer>> task = new Task<List<Developer>>() {
            @Override
            protected List<Developer> call() {
                List<Developer> developers = peopleMetricsService.getAllDevelopers();
                System.out.println("DEBUG: Retrieved " + (developers != null ? developers.size() : 0) + " developers from service");
                return developers;
            }
        };
        
        task.setOnSucceeded(e -> {
            developersList.clear();
            developersList.addAll(task.getValue());
            updateTeamFilter(); // Update team filter options
            applyFilters();
            updateSummaryStats();
        });
        
        new Thread(task).start();
    }
    
    private void updateTeamFilter() {
        if (peopleMetricsService != null) {
            // Get current selection
            String currentSelection = teamFilter.getValue();
            
            // Clear and rebuild options
            teamFilter.getItems().clear();
            teamFilter.getItems().add("All Teams"); // Add "All Teams" option as default
            teamFilter.getItems().addAll(peopleMetricsService.getAllTeamNames());
            
            // Restore selection if it still exists, otherwise default to "All Teams"
            if (currentSelection != null && teamFilter.getItems().contains(currentSelection)) {
                teamFilter.setValue(currentSelection);
            } else {
                teamFilter.setValue("All Teams"); // Set default to "All Teams"
            }
        }
    }
    
    private void showTeamManagementDialog(Developer developer) {
        TeamManagementDialog dialog = new TeamManagementDialog(developer, 
                (javafx.stage.Stage) developersTable.getScene().getWindow());
        
        dialog.showAndWait().ifPresent(result -> {
            // Update the developer with new team assignment
            if (peopleMetricsService != null) {
                peopleMetricsService.updateDeveloperTeamAssignment(
                    developer.getId(),
                    result.getTeamName(),
                    result.getCategory()
                );
                
                // Refresh the data
                loadDevelopersData();
            }
        });
    }

    private void applyFilters() {
        filteredDevelopersList.clear();
        
        String searchText = unifiedSearchField.getText() != null ? unifiedSearchField.getText().toLowerCase().trim() : "";
        
        for (Developer developer : developersList) {
            boolean matchesTeam = teamFilter.getValue() == null || 
                                 "All Teams".equals(teamFilter.getValue()) ||
                                 teamFilter.getValue().equals(developer.getTeamName());
            boolean matchesRole = roleFilter.getValue() == null || developer.getRole() == roleFilter.getValue();
            boolean matchesCategory = categoryFilter.getValue() == null || developer.getCategory() == categoryFilter.getValue();
            
            // Unified search filter - searches both name and email
            boolean matchesSearch = searchText.isEmpty() || 
                                   (developer.getName() != null && developer.getName().toLowerCase().contains(searchText)) ||
                                   (developer.getEmail() != null && developer.getEmail().toLowerCase().contains(searchText));
            
            if (matchesTeam && matchesRole && matchesCategory && matchesSearch) {
                filteredDevelopersList.add(developer);
            }
        }
        
        updateSummaryStats();
    }

    private void updateSummaryStats() {
        Platform.runLater(() -> {
            totalDevelopersLabel.setText(String.valueOf(filteredDevelopersList.size()));
            
            double avgScore = filteredDevelopersList.stream()
                    .filter(d -> d.getQuarterlyScore() != null)
                    .mapToDouble(Developer::getQuarterlyScore)
                    .average()
                    .orElse(0.0);
            avgScoreLabel.setText(String.format("%.1f", avgScore));
            
            Developer topPerformer = filteredDevelopersList.stream()
                    .filter(d -> d.getQuarterlyScore() != null)
                    .max((d1, d2) -> Double.compare(d1.getQuarterlyScore(), d2.getQuarterlyScore()))
                    .orElse(null);
            
            if (topPerformer != null) {
                topPerformerLabel.setText(topPerformer.getName() + " (" + String.format("%.1f", topPerformer.getQuarterlyScore()) + ")");
            } else {
                topPerformerLabel.setText("N/A");
            }
        });
    }


    private void refreshDeveloperMetrics(Developer developer) {
        Task<Developer> task = new Task<Developer>() {
            @Override
            protected Developer call() {
                return peopleMetricsService.updateDeveloperMetrics(developer.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            Developer updatedDeveloper = task.getValue();
            int index = developersList.indexOf(developer);
            if (index >= 0) {
                developersList.set(index, updatedDeveloper);
                applyFilters();
                updateSummaryStats();
            }
        });
        
        new Thread(task).start();
    }

    private void refreshAllMetrics() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() {
                peopleMetricsService.refreshAllMetrics();
                return null;
            }
        };
        
        task.setOnSucceeded(e -> loadDevelopersData());
        
        new Thread(task).start();
    }

    private void showDeveloperDetails(Developer developer) {
        System.out.println("DEBUG: showDeveloperDetails called for: " + developer.getName());
        
        // First, immediately show basic info while metrics load
        Platform.runLater(() -> {
            StringBuilder details = new StringBuilder();
            
            // Basic Information
            details.append("👤 ").append(developer.getName()).append("\n");
            details.append("📧 Email: ").append(developer.getEmail()).append("\n");
            
            // Contact & Location Information
            String phone = developer.getPhoneNumber();
            if (phone != null && !phone.isEmpty()) {
                details.append("📱 Phone: ").append(phone).append("\n");
            }
            
            details.append("🕒 Local time: ").append(developer.getLocalTime()).append("\n");
            
            String location = developer.getLocation();
            if (location != null && !location.isEmpty()) {
                details.append("📍 Location: ").append(location).append("\n");
            }
            
            // Working Status
            details.append("🏢 Status: ").append(developer.getFormattedStatus()).append("\n\n");
            
            // Role & Department Information
            details.append("Role / Department Info:\n");
            String jobTitle = developer.getJobTitle();
            if (jobTitle != null && !jobTitle.isEmpty()) {
                details.append("💻 Job Title: ").append(jobTitle).append("\n");
            } else {
                details.append("💻 Role: ").append(developer.getRole()).append("\n");
            }
            
            String division = developer.getDivision();
            if (division != null && !division.isEmpty()) {
                details.append("🏢 Division: ").append(division).append("\n");
            }
            
            String department = developer.getDepartment();
            if (department != null && !department.isEmpty() && !department.equals(division)) {
                details.append("🏛️ Department: ").append(department).append("\n");
            }
            
            details.append("👥 Team: ").append(developer.getEffectiveTeamName()).append("\n");
            details.append("🎯 Category: ").append(developer.getCategory() != null ? developer.getCategory().getDisplayName() : "Unassigned").append("\n");
            details.append("⭐ Quarterly Score: ").append(String.format("%.1f", developer.getQuarterlyScore())).append("\n");
            
            System.out.println("DEBUG: Setting details text: " + details.toString().substring(0, Math.min(100, details.length())));
            developerDetailsArea.setText(details.toString());
            developerDetailsArea.requestFocus();
            System.out.println("DEBUG: TextArea text after setting: " + developerDetailsArea.getText().substring(0, Math.min(50, developerDetailsArea.getText().length())));
        });
        
        Task<DeveloperMetrics> task = new Task<DeveloperMetrics>() {
            @Override
            protected DeveloperMetrics call() {
                System.out.println("DEBUG: Loading metrics for developer ID: " + developer.getId());
                return peopleMetricsService.getDeveloperMetricsForDate(developer.getId(), LocalDate.now());
            }
        };
        
        task.setOnSucceeded(e -> {
            DeveloperMetrics metrics = task.getValue();
            Platform.runLater(() -> {
                StringBuilder details = new StringBuilder();
                
                // Basic Information
                details.append("👤 ").append(developer.getName()).append("\n");
                details.append("📧 Email: ").append(developer.getEmail()).append("\n");
                
                // Contact & Location Information
                String phone = developer.getPhoneNumber();
                if (phone != null && !phone.isEmpty()) {
                    details.append("📱 Phone: ").append(phone).append("\n");
                }
                
                details.append("🕒 Local time: ").append(developer.getLocalTime()).append("\n");
                
                String location = developer.getLocation();
                if (location != null && !location.isEmpty()) {
                    details.append("📍 Location: ").append(location).append("\n");
                }
                
                // Working Status
                details.append("🏢 Status: ").append(developer.getFormattedStatus()).append("\n\n");
                
                // Role & Department Information
                details.append("Role / Department Info:\n");
                String jobTitle = developer.getJobTitle();
                if (jobTitle != null && !jobTitle.isEmpty()) {
                    details.append("💻 Job Title: ").append(jobTitle).append("\n");
                } else {
                    details.append("💻 Role: ").append(developer.getRole()).append("\n");
                }
                
                String division = developer.getDivision();
                if (division != null && !division.isEmpty()) {
                    details.append("🏢 Division: ").append(division).append("\n");
                }
                
                String department = developer.getDepartment();
                if (department != null && !department.isEmpty() && !department.equals(division)) {
                    details.append("🏛️ Department: ").append(department).append("\n");
                }
                
                details.append("👥 Team: ").append(developer.getEffectiveTeamName()).append("\n");
                details.append("🎯 Category: ").append(developer.getCategory() != null ? developer.getCategory().getDisplayName() : "Unassigned").append("\n");
                details.append("⭐ Quarterly Score: ").append(String.format("%.1f", developer.getQuarterlyScore())).append("\n\n");
                
                // Today's Performance Metrics
                details.append("📊 Today's Metrics:\n");
                details.append("• Jira Tasks Completed: ").append(metrics.getJiraTasksCompleted()).append("\n");
                details.append("• Commits: ").append(metrics.getCommitsCount()).append("\n");
                details.append("• Pull Requests: ").append(metrics.getPullRequestsCreated()).append("\n");
                details.append("• Code Coverage: ").append(String.format("%.1f%%", metrics.getCodeCoverage())).append("\n");
                details.append("• Bugs Introduced: ").append(metrics.getBugsIntroduced()).append("\n");
                details.append("• Daily Score: ").append(String.format("%.1f", metrics.getDailyScore())).append("\n");
                
                developerDetailsArea.setText(details.toString());
            });
        });
        
        new Thread(task).start();
    }
    
    private void showTeamDetails(Developer developer) {
        Platform.runLater(() -> {
            StringBuilder teamDetails = new StringBuilder();
            
            String teamName = developer.getEffectiveTeamName();
            teamDetails.append("🏆 Team: ").append(teamName).append("\n\n");
            
            // Team projects and information (manual data for now)
            teamDetails.append("📋 Main Projects:\n");
            
            // Add team-specific project information based on team name
            if (teamName.toLowerCase().contains("platform")) {
                teamDetails.append("• Core Platform Infrastructure\n");
                teamDetails.append("• API Gateway Development\n");
                teamDetails.append("• Microservices Architecture\n\n");
                teamDetails.append("📊 Team Focus:\n");
                teamDetails.append("Building scalable platform services and maintaining core infrastructure components.\n\n");
            } else if (teamName.toLowerCase().contains("frontend")) {
                teamDetails.append("• React Application Development\n");
                teamDetails.append("• User Interface Components\n");
                teamDetails.append("• Mobile Responsive Design\n\n");
                teamDetails.append("📊 Team Focus:\n");
                teamDetails.append("Creating engaging user experiences and modern web interfaces.\n\n");
            } else if (teamName.toLowerCase().contains("backend")) {
                teamDetails.append("• API Development\n");
                teamDetails.append("• Database Optimization\n");
                teamDetails.append("• Server-side Logic\n\n");
                teamDetails.append("📊 Team Focus:\n");
                teamDetails.append("Building robust backend services and data processing systems.\n\n");
            } else if (teamName.toLowerCase().contains("qa")) {
                teamDetails.append("• Test Automation Framework\n");
                teamDetails.append("• Quality Assurance Processes\n");
                teamDetails.append("• Bug Tracking & Resolution\n\n");
                teamDetails.append("📊 Team Focus:\n");
                teamDetails.append("Ensuring product quality through comprehensive testing strategies.\n\n");
            } else if (teamName.toLowerCase().contains("mobile")) {
                teamDetails.append("• iOS/Android Applications\n");
                teamDetails.append("• Cross-platform Development\n");
                teamDetails.append("• Mobile Performance Optimization\n\n");
                teamDetails.append("📊 Team Focus:\n");
                teamDetails.append("Delivering high-quality mobile applications across platforms.\n\n");
            } else {
                teamDetails.append("• Project details to be configured\n");
                teamDetails.append("• Team-specific initiatives\n");
                teamDetails.append("• Collaborative development work\n\n");
                teamDetails.append("📊 Team Focus:\n");
                teamDetails.append("Working on assigned projects and team objectives.\n\n");
            }
            
            // General team information
            teamDetails.append("👥 Team Members:\n");
            
            // Count team members from current developer list
            long teamMemberCount = developersList.stream()
                .filter(d -> teamName.equals(d.getEffectiveTeamName()))
                .count();
            
            teamDetails.append("Total Members: ").append(teamMemberCount).append("\n");
            
            if (teamMemberCount > 1) {
                teamDetails.append("Collaboration: Active team with multiple contributors\n");
            } else {
                teamDetails.append("Individual Contributor: Single team member\n");
            }
            
            teamDetailsArea.setText(teamDetails.toString());
        });
    }
    
    public void setPeopleMetricsService(PeopleMetricsService peopleMetricsService) {
        this.peopleMetricsService = peopleMetricsService;
        System.out.println("DEBUG: PeopleMetricsService injected: " + (peopleMetricsService != null));
    }
}
