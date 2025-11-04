package com.tfx.oracle.ui.controller;

import com.tfx.oracle.ui.dialog.JiraConfigurationDialog;
import com.tfx.oracle.ui.service.ServiceFactory;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainDashboardController implements Initializable {

    @FXML
    private BorderPane mainContainer;
    
    @FXML
    private VBox navigationPanel;
    
    @FXML
    private Button systemButton;
    
    @FXML
    private Button peopleButton;
    
    @FXML
    private Button reportingButton;
    
    @FXML
    private Button settingsButton;
    
    private ServiceFactory serviceFactory;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Set default view to system dashboard
        loadSystemDashboard();
        
        // Style the active button
        systemButton.getStyleClass().add("nav-button-active");
    }

    @FXML
    private void onSystemButtonClick() {
        loadSystemDashboard();
        updateActiveButton(systemButton);
    }

    @FXML
    private void onPeopleButtonClick() {
        loadPeopleDashboard();
        updateActiveButton(peopleButton);
    }
    
    @FXML
    private void onReportingButtonClick() {
        loadReportingDashboard();
        updateActiveButton(reportingButton);
    }
    
    @FXML
    private void onSettingsButtonClick() {
        JiraConfigurationDialog dialog = new JiraConfigurationDialog();
        dialog.showAndWait();
    }

    private void loadSystemDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/system-dashboard.fxml"));
            // Use controller factory for service injection
            if (serviceFactory != null) {
                loader.setControllerFactory(clazz -> {
                    try {
                        Object controller = clazz.getDeclaredConstructor().newInstance();
                        serviceFactory.injectServices(controller);
                        return controller;
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to create controller: " + clazz.getName(), e);
                    }
                });
            }
            mainContainer.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadPeopleDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/people-dashboard.fxml"));
            // Use controller factory for service injection
            if (serviceFactory != null) {
                loader.setControllerFactory(clazz -> {
                    try {
                        Object controller = clazz.getDeclaredConstructor().newInstance();
                        serviceFactory.injectServices(controller);
                        System.out.println("DEBUG: Created and injected services for: " + clazz.getSimpleName());
                        return controller;
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to create controller: " + clazz.getName(), e);
                    }
                });
            }
            mainContainer.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    private void loadReportingDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/reporting-dashboard.fxml"));
            // Use controller factory for service injection
            if (serviceFactory != null) {
                loader.setControllerFactory(clazz -> {
                    try {
                        Object controller = clazz.getDeclaredConstructor().newInstance();
                        serviceFactory.injectServices(controller);
                        System.out.println("DEBUG: Created and injected services for: " + clazz.getSimpleName());
                        return controller;
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to create controller: " + clazz.getName(), e);
                    }
                });
            }
            mainContainer.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    // Method to set the service factory (will be called by the main application)
    public void setServiceFactory(ServiceFactory serviceFactory) {
        this.serviceFactory = serviceFactory;
        System.out.println("DEBUG: ServiceFactory set in MainDashboardController");
    }

    private void updateActiveButton(Button activeButton) {
        // Remove active class from all buttons
        systemButton.getStyleClass().remove("nav-button-active");
        peopleButton.getStyleClass().remove("nav-button-active");
        reportingButton.getStyleClass().remove("nav-button-active");
        settingsButton.getStyleClass().remove("nav-button-active");
        
        // Add active class to clicked button
        activeButton.getStyleClass().add("nav-button-active");
    }
}
