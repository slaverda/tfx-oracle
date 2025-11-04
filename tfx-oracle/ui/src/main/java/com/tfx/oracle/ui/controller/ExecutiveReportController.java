package com.tfx.oracle.ui.controller;

import com.tfx.oracle.people.model.*;
import com.tfx.oracle.people.model.ExecutiveReport.*;
import com.tfx.oracle.people.service.ExecutiveReportService;
import com.tfx.oracle.people.service.PeopleMetricsService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Executive Report Controller for project-centric organizational updates
 * Focuses on business projects and high-level executive summaries
 */
public class ExecutiveReportController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(ExecutiveReportController.class);
    
    // Services (injected by ServiceFactory)
    private PeopleMetricsService peopleMetricsService;
    private ExecutiveReportService executiveReportService;
    
    // Current data
    private ExecutiveReport currentExecutiveReport;
    
    // FXML Controls - Filters
    @FXML private ComboBox<String> timeRangeComboBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private Button generateReportButton;
    @FXML private Button exportButton;
    
    // FXML Controls - Team Overview
    @FXML private VBox teamOverviewContainer;
    @FXML private Label teamNameLabel;
    @FXML private Label reportPeriodLabel;
    @FXML private TextArea teamMembersArea;
    @FXML private TextArea businessSystemsArea;
    
    // FXML Controls - Executive Summary
    @FXML private VBox executiveSummaryContainer;
    @FXML private Label totalProjectsLabel;
    @FXML private Label activeProjectsLabel;
    @FXML private Label projectCompletionRateLabel;
    @FXML private Label totalSprintTasksLabel;
    @FXML private Label sprintCompletionRateLabel;
    @FXML private Label totalBugsLabel;
    @FXML private Label bugResolutionRateLabel;
    
    // FXML Controls - Project Sections
    @FXML private VBox projectSectionsContainer;
    @FXML private TabPane projectTabPane;
    
    // Empty state
    @FXML private VBox emptyStateContainer;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        logger.info("Initializing ExecutiveReportController");
        
        setupFilters();
        showEmptyState();
        
        logger.info("ExecutiveReportController initialized successfully");
    }
    
    /**
     * Method for service injection by ServiceFactory
     */
    public void setPeopleMetricsService(PeopleMetricsService peopleMetricsService) {
        this.peopleMetricsService = peopleMetricsService;
        logger.debug("PeopleMetricsService injected into ExecutiveReportController");
    }
    
    /**
     * Method for ExecutiveReportService injection by ServiceFactory
     */
    public void setExecutiveReportService(ExecutiveReportService executiveReportService) {
        this.executiveReportService = executiveReportService;
        logger.debug("ExecutiveReportService injected into ExecutiveReportController");
    }
    
    private void setupFilters() {
        // Setup time range ComboBox
        ObservableList<String> timeRanges = FXCollections.observableArrayList(
            "This Week", "Last Week", "This Month", "Last Month", 
            "Last 30 Days", "This Quarter", "Custom Range"
        );
        timeRangeComboBox.setItems(timeRanges);
        timeRangeComboBox.setValue("This Month");
        
        // Setup date pickers
        startDatePicker.setValue(LocalDate.now().withDayOfMonth(1));
        endDatePicker.setValue(LocalDate.now());
        startDatePicker.setDisable(true);
        endDatePicker.setDisable(true);
        
        // Add listeners
        timeRangeComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                if (newVal.equals("Custom Range")) {
                    startDatePicker.setDisable(false);
                    endDatePicker.setDisable(false);
                } else {
                    startDatePicker.setDisable(true);
                    endDatePicker.setDisable(true);
                    updateDatePickersFromRange(newVal);
                }
            }
        });
        
        updateDatePickersFromRange("This Month");
    }
    
    private void updateDatePickersFromRange(String range) {
        LocalDate today = LocalDate.now();
        LocalDate[] dates;
        
        switch (range) {
            case "This Week":
                dates = new LocalDate[]{today.minusDays(today.getDayOfWeek().getValue() - 1), today};
                break;
            case "Last Week":
                LocalDate lastWeekStart = today.minusDays(today.getDayOfWeek().getValue() + 6);
                dates = new LocalDate[]{lastWeekStart, lastWeekStart.plusDays(6)};
                break;
            case "This Month":
                dates = new LocalDate[]{today.withDayOfMonth(1), today};
                break;
            case "Last Month":
                LocalDate lastMonth = today.minusMonths(1);
                dates = new LocalDate[]{lastMonth.withDayOfMonth(1), lastMonth.withDayOfMonth(lastMonth.lengthOfMonth())};
                break;
            case "Last 30 Days":
                dates = new LocalDate[]{today.minusDays(30), today};
                break;
            case "This Quarter":
                LocalDate quarterStart = today.withDayOfMonth(1).minusMonths((today.getMonthValue() - 1) % 3);
                dates = new LocalDate[]{quarterStart, today};
                break;
            default:
                dates = new LocalDate[]{today.withDayOfMonth(1), today};
        }
        
        startDatePicker.setValue(dates[0]);
        endDatePicker.setValue(dates[1]);
    }
    
    @FXML
    private void onGenerateReportClick() {
        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();
        
        if (startDate == null || endDate == null) {
            showAlert("Validation Error", "Please select both start and end dates.");
            return;
        }
        
        if (startDate.isAfter(endDate)) {
            showAlert("Validation Error", "Start date must be before or equal to end date.");
            return;
        }
        
        generateExecutiveReport(startDate, endDate);
    }
    
    private void generateExecutiveReport(LocalDate startDate, LocalDate endDate) {
        logger.info("Generating executive report from {} to {}", startDate, endDate);
        
        if (executiveReportService == null) {
            showAlert("Service Error", "ExecutiveReportService not available. Please restart the application.");
            return;
        }
        
        generateReportButton.setDisable(true);
        generateReportButton.setText("Generating Executive Report...");
        
        Task<ExecutiveReport> reportTask = new Task<ExecutiveReport>() {
            @Override
            protected ExecutiveReport call() throws Exception {
                return executiveReportService.generateExecutiveReport(startDate, endDate);
            }
            
            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    currentExecutiveReport = getValue();
                    displayExecutiveReport(currentExecutiveReport);
                    
                    generateReportButton.setDisable(false);
                    generateReportButton.setText("Generate Executive Report");
                    
                    logger.info("Successfully generated executive report with {} project sections", 
                               currentExecutiveReport.getProjectSections().size());
                });
            }
            
            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    logger.error("Failed to generate executive report", getException());
                    showAlert("Error", "Failed to generate executive report: " + getException().getMessage());
                    
                    generateReportButton.setDisable(false);
                    generateReportButton.setText("Generate Executive Report");
                });
            }
        };
        
        new Thread(reportTask).start();
    }
    
    private void displayExecutiveReport(ExecutiveReport report) {
        emptyStateContainer.setVisible(false);
        teamOverviewContainer.setVisible(true);
        executiveSummaryContainer.setVisible(true);
        projectSectionsContainer.setVisible(true);
        
        updateTeamOverview(report.getTeamOverview());
        updateExecutiveSummary(report.getExecutiveSummary());
        updateProjectSections(report.getProjectSections());
        
        logger.debug("Executive report display updated");
    }
    
    private void updateTeamOverview(TeamOverview overview) {
        if (overview == null) return;
        
        teamNameLabel.setText(overview.getTeamName() != null ? overview.getTeamName() : "Development Team");
        reportPeriodLabel.setText(overview.getReportPeriod() != null ? overview.getReportPeriod() : "");
        
        // Display team members
        StringBuilder membersText = new StringBuilder();
        for (String member : overview.getTeamMembers()) {
            membersText.append("• ").append(member).append("\n");
        }
        teamMembersArea.setText(membersText.toString());
        
        // Display business systems
        StringBuilder systemsText = new StringBuilder();
        for (String system : overview.getBusinessSystemNames()) {
            systemsText.append("• ").append(system).append("\n");
        }
        businessSystemsArea.setText(systemsText.toString());
    }
    
    private void updateExecutiveSummary(ExecutiveSummary summary) {
        if (summary == null) return;
        
        totalProjectsLabel.setText(String.valueOf(summary.getTotalProjects()));
        activeProjectsLabel.setText(String.valueOf(summary.getActiveProjects()));
        projectCompletionRateLabel.setText(String.format("%.1f%%", summary.getProjectCompletionRate()));
        
        totalSprintTasksLabel.setText(String.valueOf(summary.getTotalSprintTasks()));
        sprintCompletionRateLabel.setText(String.format("%.1f%%", summary.getSprintTaskCompletionRate()));
        
        totalBugsLabel.setText(String.valueOf(summary.getTotalBugs()));
        bugResolutionRateLabel.setText(String.format("%.1f%%", summary.getBugResolutionRate()));
    }
    
    private void updateProjectSections(List<ProjectSection> projectSections) {
        projectTabPane.getTabs().clear();
        
        for (ProjectSection section : projectSections) {
            Tab projectTab = createProjectTab(section);
            projectTabPane.getTabs().add(projectTab);
        }
    }
    
    private Tab createProjectTab(ProjectSection section) {
        Tab tab = new Tab(section.getProjectName());
        
        VBox content = new VBox(10);
        content.setStyle("-fx-padding: 15;");
        
        // Project header
        Label projectTitle = new Label(section.getProjectName());
        projectTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        content.getChildren().add(projectTitle);
        
        if (section.getProjectDescription() != null && !section.getProjectDescription().isEmpty()) {
            Label description = new Label(section.getProjectDescription());
            description.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");
            content.getChildren().add(description);
        }
        
        // Sprint Tasks Section
        if (!section.getSprintTasks().isEmpty()) {
            Label sprintTasksHeader = new Label("Sprint Tasks This Week");
            sprintTasksHeader.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2E7D32;");
            content.getChildren().add(sprintTasksHeader);
            
            TableView<SprintTask> sprintTasksTable = createSprintTasksTable(section.getSprintTasks());
            content.getChildren().add(sprintTasksTable);
        }
        
        // Lifecycle Updates Section
        if (!section.getLifecycleUpdates().isEmpty()) {
            Label lifecycleHeader = new Label("Lifecycle Updates - Ongoing Tasks");
            lifecycleHeader.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1976D2;");
            content.getChildren().add(lifecycleHeader);
            
            TableView<LifecycleUpdate> lifecycleTable = createLifecycleUpdatesTable(section.getLifecycleUpdates());
            content.getChildren().add(lifecycleTable);
        }
        
        // Bugs Section
        if (!section.getBugs().isEmpty()) {
            Label bugsHeader = new Label("Bugs");
            bugsHeader.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #D32F2F;");
            content.getChildren().add(bugsHeader);
            
            TableView<Bug> bugsTable = createBugsTable(section.getBugs());
            content.getChildren().add(bugsTable);
        }
        
        // Technical Analyses Section
        if (!section.getTechnicalAnalyses().isEmpty()) {
            Label analysesHeader = new Label("Technical Analyses");
            analysesHeader.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #7B1FA2;");
            content.getChildren().add(analysesHeader);
            
            for (TechnicalAnalysis analysis : section.getTechnicalAnalyses()) {
                VBox analysisSection = createTechnicalAnalysisSection(analysis);
                content.getChildren().add(analysisSection);
            }
        }
        
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        tab.setContent(scrollPane);
        
        return tab;
    }
    
    private TableView<SprintTask> createSprintTasksTable(List<SprintTask> sprintTasks) {
        TableView<SprintTask> table = new TableView<>();
        table.setPrefHeight(200);
        
        TableColumn<SprintTask, String> labelCol = new TableColumn<>("Label/Sub-Project");
        labelCol.setCellValueFactory(new PropertyValueFactory<>("label"));
        labelCol.setPrefWidth(150);
        
        TableColumn<SprintTask, String> featuresCol = new TableColumn<>("Features/Projects");
        featuresCol.setCellValueFactory(new PropertyValueFactory<>("featuresProjects"));
        featuresCol.setPrefWidth(200);
        
        TableColumn<SprintTask, String> jiraCol = new TableColumn<>("Jira Epic");
        jiraCol.setCellValueFactory(new PropertyValueFactory<>("jiraEpic"));
        jiraCol.setPrefWidth(100);
        
        TableColumn<SprintTask, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(80);
        
        TableColumn<SprintTask, String> responsibleCol = new TableColumn<>("Responsible");
        responsibleCol.setCellValueFactory(new PropertyValueFactory<>("responsible"));
        responsibleCol.setPrefWidth(150);
        
        TableColumn<SprintTask, String> commentCol = new TableColumn<>("Comment");
        commentCol.setCellValueFactory(new PropertyValueFactory<>("comment"));
        commentCol.setPrefWidth(200);
        
        table.getColumns().addAll(labelCol, featuresCol, jiraCol, statusCol, responsibleCol, commentCol);
        table.setItems(FXCollections.observableArrayList(sprintTasks));
        
        return table;
    }
    
    private TableView<LifecycleUpdate> createLifecycleUpdatesTable(List<LifecycleUpdate> updates) {
        TableView<LifecycleUpdate> table = new TableView<>();
        table.setPrefHeight(150);
        
        TableColumn<LifecycleUpdate, String> featuresCol = new TableColumn<>("Features/Projects");
        featuresCol.setCellValueFactory(new PropertyValueFactory<>("featuresProjects"));
        featuresCol.setPrefWidth(200);
        
        TableColumn<LifecycleUpdate, String> jiraCol = new TableColumn<>("Jira");
        jiraCol.setCellValueFactory(new PropertyValueFactory<>("jira"));
        jiraCol.setPrefWidth(100);
        
        TableColumn<LifecycleUpdate, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(100);
        
        TableColumn<LifecycleUpdate, String> responsibleCol = new TableColumn<>("Responsible");
        responsibleCol.setCellValueFactory(new PropertyValueFactory<>("responsible"));
        responsibleCol.setPrefWidth(150);
        
        TableColumn<LifecycleUpdate, String> commentCol = new TableColumn<>("Comment");
        commentCol.setCellValueFactory(new PropertyValueFactory<>("comment"));
        commentCol.setPrefWidth(250);
        
        table.getColumns().addAll(featuresCol, jiraCol, statusCol, responsibleCol, commentCol);
        table.setItems(FXCollections.observableArrayList(updates));
        
        return table;
    }
    
    private TableView<Bug> createBugsTable(List<Bug> bugs) {
        TableView<Bug> table = new TableView<>();
        table.setPrefHeight(120);
        
        TableColumn<Bug, String> featuresCol = new TableColumn<>("Features/Projects");
        featuresCol.setCellValueFactory(new PropertyValueFactory<>("featuresProjects"));
        featuresCol.setPrefWidth(200);
        
        TableColumn<Bug, String> jiraCol = new TableColumn<>("Jira");
        jiraCol.setCellValueFactory(new PropertyValueFactory<>("jira"));
        jiraCol.setPrefWidth(100);
        
        TableColumn<Bug, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(100);
        
        TableColumn<Bug, String> responsibleCol = new TableColumn<>("Responsible");
        responsibleCol.setCellValueFactory(new PropertyValueFactory<>("responsible"));
        responsibleCol.setPrefWidth(150);
        
        TableColumn<Bug, String> commentCol = new TableColumn<>("Comment");
        commentCol.setCellValueFactory(new PropertyValueFactory<>("comment"));
        commentCol.setPrefWidth(250);
        
        table.getColumns().addAll(featuresCol, jiraCol, statusCol, responsibleCol, commentCol);
        table.setItems(FXCollections.observableArrayList(bugs));
        
        return table;
    }
    
    private VBox createTechnicalAnalysisSection(TechnicalAnalysis analysis) {
        VBox section = new VBox(5);
        section.setStyle("-fx-padding: 10; -fx-border-color: #E0E0E0; -fx-border-width: 1; -fx-background-color: #FAFAFA;");
        
        Label analystLabel = new Label(analysis.getAnalystName());
        analystLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #7B1FA2;");
        section.getChildren().add(analystLabel);
        
        TableView<TechnicalAnalysis.AnalysisTask> tasksTable = new TableView<>();
        tasksTable.setPrefHeight(100);
        
        TableColumn<TechnicalAnalysis.AnalysisTask, String> featuresCol = new TableColumn<>("Features/Projects");
        featuresCol.setCellValueFactory(new PropertyValueFactory<>("featuresProjects"));
        featuresCol.setPrefWidth(200);
        
        TableColumn<TechnicalAnalysis.AnalysisTask, String> jiraCol = new TableColumn<>("Jira");
        jiraCol.setCellValueFactory(new PropertyValueFactory<>("jira"));
        jiraCol.setPrefWidth(100);
        
        TableColumn<TechnicalAnalysis.AnalysisTask, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(100);
        
        TableColumn<TechnicalAnalysis.AnalysisTask, String> commentCol = new TableColumn<>("Comment");
        commentCol.setCellValueFactory(new PropertyValueFactory<>("comment"));
        commentCol.setPrefWidth(300);
        
        tasksTable.getColumns().addAll(featuresCol, jiraCol, statusCol, commentCol);
        tasksTable.setItems(FXCollections.observableArrayList(analysis.getTasks()));
        
        section.getChildren().add(tasksTable);
        
        return section;
    }
    
    @FXML
    private void onExportClick() {
        if (currentExecutiveReport == null) {
            showAlert("No Report", "Please generate an executive report first before exporting.");
            return;
        }
        
        // For now, export as text - PDF export can be added later
        exportToText();
    }
    
    private void exportToText() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Executive Report");
        fileChooser.setInitialFileName("executive-report-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".txt");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
        
        java.io.File file = fileChooser.showSaveDialog(exportButton.getScene().getWindow());
        if (file != null) {
            Task<Void> exportTask = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    String exportData = formatExecutiveReportForExport(currentExecutiveReport);
                    java.nio.file.Files.write(file.toPath(), exportData.getBytes());
                    return null;
                }
                
                @Override
                protected void succeeded() {
                    Platform.runLater(() -> {
                        showAlert("Export Successful", "Executive report exported successfully!\n\nFile: " + file.getAbsolutePath());
                        logger.info("Successfully exported executive report to: {}", file.getAbsolutePath());
                    });
                }
                
                @Override
                protected void failed() {
                    Platform.runLater(() -> {
                        Throwable exception = getException();
                        logger.error("Failed to export executive report", exception);
                        showAlert("Export Error", "Failed to export executive report: " + exception.getMessage());
                    });
                }
            };
            
            new Thread(exportTask).start();
        }
    }
    
    private String formatExecutiveReportForExport(ExecutiveReport report) {
        StringBuilder sb = new StringBuilder();
        
        // Header
        sb.append("=".repeat(80)).append("\n");
        sb.append("EXECUTIVE PROJECT REPORT\n");
        sb.append("=".repeat(80)).append("\n");
        sb.append(String.format("Generated: %s\n", LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))));
        sb.append(String.format("Period: %s to %s\n\n", report.getStartDate(), report.getEndDate()));
        
        // Team Overview
        if (report.getTeamOverview() != null) {
            sb.append("TEAM OVERVIEW\n");
            sb.append("-".repeat(40)).append("\n");
            sb.append(String.format("Team: %s\n", report.getTeamOverview().getTeamName()));
            sb.append("Team Members:\n");
            for (String member : report.getTeamOverview().getTeamMembers()) {
                sb.append(String.format("  • %s\n", member));
            }
            sb.append("\nBusiness Systems:\n");
            for (String system : report.getTeamOverview().getBusinessSystemNames()) {
                sb.append(String.format("  • %s\n", system));
            }
            sb.append("\n");
        }
        
        // Executive Summary
        if (report.getExecutiveSummary() != null) {
            ExecutiveSummary summary = report.getExecutiveSummary();
            sb.append("EXECUTIVE SUMMARY\n");
            sb.append("-".repeat(40)).append("\n");
            sb.append(String.format("Total Projects: %d (%d active)\n", summary.getTotalProjects(), summary.getActiveProjects()));
            sb.append(String.format("Project Completion Rate: %.1f%%\n", summary.getProjectCompletionRate()));
            sb.append(String.format("Sprint Tasks: %d total, %d completed (%.1f%%)\n", 
                     summary.getTotalSprintTasks(), summary.getCompletedSprintTasks(), summary.getSprintTaskCompletionRate()));
            sb.append(String.format("Bugs: %d total, %d resolved (%.1f%%)\n", 
                     summary.getTotalBugs(), summary.getResolvedBugs(), summary.getBugResolutionRate()));
            sb.append("\n");
        }
        
        // Project Sections
        for (ProjectSection section : report.getProjectSections()) {
            sb.append("=".repeat(80)).append("\n");
            sb.append(String.format("%s\n", section.getProjectName().toUpperCase()));
            sb.append("=".repeat(80)).append("\n\n");
            
            // Sprint Tasks
            if (!section.getSprintTasks().isEmpty()) {
                sb.append("Sprint Tasks This Week:\n");
                sb.append("-".repeat(30)).append("\n");
                for (SprintTask task : section.getSprintTasks()) {
                    sb.append(String.format("• %s [%s] - %s (%s)\n", 
                             task.getLabel(), task.getJiraEpic(), task.getStatus(), task.getResponsible()));
                    if (task.getComment() != null && !task.getComment().isEmpty()) {
                        sb.append(String.format("  Comment: %s\n", task.getComment()));
                    }
                }
                sb.append("\n");
            }
            
            // Lifecycle Updates
            if (!section.getLifecycleUpdates().isEmpty()) {
                sb.append("Lifecycle Updates - Ongoing Tasks:\n");
                sb.append("-".repeat(35)).append("\n");
                for (LifecycleUpdate update : section.getLifecycleUpdates()) {
                    sb.append(String.format("• %s [%s] - %s (%s)\n", 
                             update.getFeaturesProjects(), update.getJira(), update.getStatus(), update.getResponsible()));
                }
                sb.append("\n");
            }
            
            // Bugs
            if (!section.getBugs().isEmpty()) {
                sb.append("Bugs:\n");
                sb.append("-".repeat(10)).append("\n");
                for (Bug bug : section.getBugs()) {
                    sb.append(String.format("• %s [%s] - %s (%s)\n", 
                             bug.getFeaturesProjects(), bug.getJira(), bug.getStatus(), bug.getResponsible()));
                }
                sb.append("\n");
            }
            
            // Technical Analyses
            if (!section.getTechnicalAnalyses().isEmpty()) {
                sb.append("Technical Analyses:\n");
                sb.append("-".repeat(20)).append("\n");
                for (TechnicalAnalysis analysis : section.getTechnicalAnalyses()) {
                    sb.append(String.format("%s:\n", analysis.getAnalystName()));
                    for (TechnicalAnalysis.AnalysisTask task : analysis.getTasks()) {
                        sb.append(String.format("  • %s [%s] - %s\n", 
                                 task.getFeaturesProjects(), task.getJira(), task.getStatus()));
                    }
                }
                sb.append("\n");
            }
        }
        
        return sb.toString();
    }
    
    private void showEmptyState() {
        emptyStateContainer.setVisible(true);
        teamOverviewContainer.setVisible(false);
        executiveSummaryContainer.setVisible(false);
        projectSectionsContainer.setVisible(false);
    }
    
    @FXML
    private void onRefreshClick() {
        logger.info("Refreshing executive report data");
        
        if (currentExecutiveReport != null) {
            generateExecutiveReport(startDatePicker.getValue(), endDatePicker.getValue());
        }
    }
    
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
