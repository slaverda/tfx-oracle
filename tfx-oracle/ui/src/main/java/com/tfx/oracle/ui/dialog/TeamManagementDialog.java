package com.tfx.oracle.ui.dialog;

import com.tfx.oracle.people.model.Developer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.util.Optional;

public class TeamManagementDialog {
    
    private final Developer developer;
    private final Stage parentStage;
    private boolean confirmed = false;
    
    // Form controls
    private TextField teamNameField;
    private ComboBox<Developer.DeveloperCategory> categoryCombo;
    
    public TeamManagementDialog(Developer developer, Stage parentStage) {
        this.developer = developer;
        this.parentStage = parentStage;
    }
    
    public Optional<TeamAssignmentResult> showAndWait() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initOwner(parentStage);
        dialog.setTitle("Manage Team Assignment - " + developer.getName());
        dialog.setResizable(false);
        
        VBox root = createDialogContent();
        
        Scene scene = new Scene(root, 450, 400);
        dialog.setScene(scene);
        
        // Initialize form with current values
        initializeForm();
        
        dialog.showAndWait();
        
        if (confirmed) {
            return Optional.of(new TeamAssignmentResult(
                teamNameField.getText().trim(),
                categoryCombo.getValue()
            ));
        }
        
        return Optional.empty();
    }
    
    private VBox createDialogContent() {
        VBox root = new VBox(15);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_CENTER);
        
        // Title
        Label titleLabel = new Label("Team Assignment for " + developer.getName());
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        
        // Developer info
        VBox infoBox = new VBox(5);
        infoBox.setStyle("-fx-background-color: #f5f5f5; -fx-padding: 10; -fx-background-radius: 5;");
        infoBox.getChildren().addAll(
            new Label("Email: " + developer.getEmail()),
            new Label("Current Role: " + developer.getRole()),
            new Label("Current Team: " + developer.getEffectiveTeamName()),
            new Label("Current Category: " + (developer.getCategory() != null ? developer.getCategory().getDisplayName() : "Unassigned"))
        );
        
        // Form
        GridPane form = createForm();
        
        // Buttons
        HBox buttonBox = createButtonBox();
        
        root.getChildren().addAll(titleLabel, infoBox, form, buttonBox);
        
        return root;
    }
    
    private GridPane createForm() {
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(15);
        form.setPadding(new Insets(10));
        
        int row = 0;
        
        // Team Name
        Label teamNameLabel = new Label("Team Name:");
        teamNameField = new TextField();
        teamNameField.setPromptText("Enter team name (e.g., Platform Team, Core Services Team)...");
        teamNameField.setPrefWidth(250);
        
        form.add(teamNameLabel, 0, row);
        form.add(teamNameField, 1, row++);
        
        // Developer Category
        Label categoryLabel = new Label("Category:");
        categoryCombo = new ComboBox<>();
        categoryCombo.getItems().addAll(Developer.DeveloperCategory.values());
        categoryCombo.setConverter(new StringConverter<Developer.DeveloperCategory>() {
            @Override
            public String toString(Developer.DeveloperCategory category) {
                return category == null ? "Unassigned" : category.getDisplayName();
            }
            
            @Override
            public Developer.DeveloperCategory fromString(String string) {
                return "Unassigned".equals(string) ? Developer.DeveloperCategory.UNASSIGNED : 
                       Developer.DeveloperCategory.valueOf(string);
            }
        });
        categoryCombo.setPrefWidth(250);
        
        form.add(categoryLabel, 0, row);
        form.add(categoryCombo, 1, row++);
        
        return form;
    }
    
    
    private HBox createButtonBox() {
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);
        
        Button saveButton = new Button("Save");
        saveButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-padding: 8 16;");
        saveButton.setOnAction(e -> {
            if (validateForm()) {
                confirmed = true;
                ((Stage) saveButton.getScene().getWindow()).close();
            }
        });
        
        Button cancelButton = new Button("Cancel");
        cancelButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-padding: 8 16;");
        cancelButton.setOnAction(e -> {
            confirmed = false;
            ((Stage) cancelButton.getScene().getWindow()).close();
        });
        
        buttonBox.getChildren().addAll(saveButton, cancelButton);
        
        return buttonBox;
    }
    
    private void initializeForm() {
        // Set current values
        if (developer.getTeamName() != null && !developer.getTeamName().trim().isEmpty()) {
            teamNameField.setText(developer.getTeamName());
        }
        
        categoryCombo.setValue(developer.getCategory() != null ? developer.getCategory() : Developer.DeveloperCategory.UNASSIGNED);
    }
    
    private boolean validateForm() {
        String teamName = teamNameField.getText().trim();
        if (teamName.isEmpty()) {
            showAlert("Validation Error", "Team name cannot be empty. Please enter a team name.");
            return false;
        }
        
        if (categoryCombo.getValue() == null) {
            showAlert("Validation Error", "Please select a developer category.");
            return false;
        }
        
        return true;
    }
    
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    public static class TeamAssignmentResult {
        private final String teamName;
        private final Developer.DeveloperCategory category;
        
        public TeamAssignmentResult(String teamName, Developer.DeveloperCategory category) {
            this.teamName = teamName;
            this.category = category;
        }
        
        public String getTeamName() { return teamName; }
        public Developer.DeveloperCategory getCategory() { return category; }
    }
}
