package com.tfx.oracle.ui.controller;

import com.tfx.oracle.system.model.ServerInfo;
import com.tfx.oracle.system.model.ServiceInfo;
import com.tfx.oracle.system.service.SystemHealthService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class SystemDashboardController implements Initializable {

    @FXML
    private TableView<ServerInfo> serversTable;
    
    @FXML
    private TableColumn<ServerInfo, String> nameColumn;
    
    @FXML
    private TableColumn<ServerInfo, String> hostnameColumn;
    
    @FXML
    private TableColumn<ServerInfo, String> statusColumn;
    
    @FXML
    private TableColumn<ServerInfo, Double> cpuColumn;
    
    @FXML
    private TableColumn<ServerInfo, Double> memoryColumn;
    
    @FXML
    private TableColumn<ServerInfo, Double> diskColumn;
    
    @FXML
    private TableColumn<ServerInfo, LocalDateTime> lastCheckColumn;
    
    @FXML
    private TableColumn<ServerInfo, Void> actionsColumn;
    
    @FXML
    private TableView<ServiceInfo> servicesTable;
    
    @FXML
    private TableColumn<ServiceInfo, String> serviceNameColumn;
    
    @FXML
    private TableColumn<ServiceInfo, String> serviceStatusColumn;
    
    @FXML
    private TableColumn<ServiceInfo, String> serviceLastCheckColumn;
    
    @FXML
    private TableColumn<ServiceInfo, Void> serviceActionsColumn;
    
    @FXML
    private TextArea logsTextArea;
    
    @FXML
    private Button refreshButton;
    
    @FXML
    private Label selectedServerLabel;

    private SystemHealthService systemHealthService;

    private ObservableList<ServerInfo> serversList = FXCollections.observableArrayList();
    private ObservableList<ServiceInfo> servicesList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupServersTable();
        setupServicesTable();
        loadServersData();
        
        // Set up server selection listener
        serversTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                selectedServerLabel.setText("Services for: " + newSelection.getName());
                loadServicesForServer(newSelection.getId());
            }
        });
    }

    private void setupServersTable() {
        // Set responsive column resize policy
        serversTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        hostnameColumn.setCellValueFactory(new PropertyValueFactory<>("hostname"));
        
        // Custom cell factory for status with colored indicators
        statusColumn.setCellFactory(column -> new TableCell<ServerInfo, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    ServerInfo server = getTableView().getItems().get(getIndex());
                    HBox statusBox = new HBox(5);
                    Circle indicator = new Circle(6);
                    
                    switch (server.getStatus()) {
                        case ONLINE -> indicator.setFill(Color.GREEN);
                        case WARNING -> indicator.setFill(Color.ORANGE);
                        case OFFLINE -> indicator.setFill(Color.RED);
                        default -> indicator.setFill(Color.GRAY);
                    }
                    
                    Label statusLabel = new Label(server.getStatus().toString());
                    statusBox.getChildren().addAll(indicator, statusLabel);
                    setGraphic(statusBox);
                    setText(null);
                }
            }
        });
        
        cpuColumn.setCellValueFactory(new PropertyValueFactory<>("cpuUsage"));
        cpuColumn.setCellFactory(column -> new TableCell<ServerInfo, Double>() {
            @Override
            protected void updateItem(Double cpu, boolean empty) {
                super.updateItem(cpu, empty);
                if (empty || cpu == null) {
                    setText(null);
                } else {
                    setText(String.format("%.1f%%", cpu));
                    if (cpu > 80) {
                        setTextFill(Color.RED);
                    } else if (cpu > 60) {
                        setTextFill(Color.ORANGE);
                    } else {
                        setTextFill(Color.BLACK);
                    }
                }
            }
        });
        
        memoryColumn.setCellValueFactory(new PropertyValueFactory<>("memoryUsage"));
        memoryColumn.setCellFactory(column -> new TableCell<ServerInfo, Double>() {
            @Override
            protected void updateItem(Double memory, boolean empty) {
                super.updateItem(memory, empty);
                if (empty || memory == null) {
                    setText(null);
                } else {
                    setText(String.format("%.1f%%", memory));
                    if (memory > 85) {
                        setTextFill(Color.RED);
                    } else if (memory > 70) {
                        setTextFill(Color.ORANGE);
                    } else {
                        setTextFill(Color.BLACK);
                    }
                }
            }
        });
        
        diskColumn.setCellValueFactory(new PropertyValueFactory<>("diskUsage"));
        diskColumn.setCellFactory(column -> new TableCell<ServerInfo, Double>() {
            @Override
            protected void updateItem(Double disk, boolean empty) {
                super.updateItem(disk, empty);
                if (empty || disk == null) {
                    setText(null);
                } else {
                    setText(String.format("%.1f%%", disk));
                    if (disk > 90) {
                        setTextFill(Color.RED);
                    } else if (disk > 75) {
                        setTextFill(Color.ORANGE);
                    } else {
                        setTextFill(Color.BLACK);
                    }
                }
            }
        });
        
        lastCheckColumn.setCellValueFactory(new PropertyValueFactory<>("lastCheck"));
        lastCheckColumn.setCellFactory(column -> new TableCell<ServerInfo, LocalDateTime>() {
            @Override
            protected void updateItem(LocalDateTime lastCheck, boolean empty) {
                super.updateItem(lastCheck, empty);
                if (empty || lastCheck == null) {
                    setText(null);
                } else {
                    setText(lastCheck.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                }
            }
        });
        
        // Actions column with buttons
        actionsColumn.setCellFactory(column -> new TableCell<ServerInfo, Void>() {
            private final Button refreshBtn = new Button("Refresh");
            private final Button logsBtn = new Button("Logs");
            
            {
                refreshBtn.getStyleClass().add("action-button");
                logsBtn.getStyleClass().add("action-button");
                
                refreshBtn.setOnAction(event -> {
                    ServerInfo server = getTableView().getItems().get(getIndex());
                    refreshServerHealth(server);
                });
                
                logsBtn.setOnAction(event -> {
                    ServerInfo server = getTableView().getItems().get(getIndex());
                    showServerLogs(server);
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    HBox buttons = new HBox(5);
                    buttons.getChildren().addAll(refreshBtn, logsBtn);
                    setGraphic(buttons);
                }
            }
        });
        
        serversTable.setItems(serversList);
    }

    private void setupServicesTable() {
        // Set responsive column resize policy
        servicesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        serviceNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        
        serviceStatusColumn.setCellFactory(column -> new TableCell<ServiceInfo, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    ServiceInfo service = getTableView().getItems().get(getIndex());
                    HBox statusBox = new HBox(5);
                    Circle indicator = new Circle(6);
                    
                    switch (service.getStatus()) {
                        case ACTIVE -> indicator.setFill(Color.GREEN);
                        case INACTIVE -> indicator.setFill(Color.ORANGE);
                        case FAILED -> indicator.setFill(Color.RED);
                        default -> indicator.setFill(Color.GRAY);
                    }
                    
                    Label statusLabel = new Label(service.getStatus().toString());
                    statusBox.getChildren().addAll(indicator, statusLabel);
                    setGraphic(statusBox);
                    setText(null);
                }
            }
        });
        
        serviceLastCheckColumn.setCellValueFactory(new PropertyValueFactory<>("lastCheck"));
        serviceLastCheckColumn.setCellFactory(column -> new TableCell<ServiceInfo, String>() {
            @Override
            protected void updateItem(String lastCheck, boolean empty) {
                super.updateItem(lastCheck, empty);
                if (empty) {
                    setText(null);
                } else {
                    ServiceInfo service = getTableView().getItems().get(getIndex());
                    if (service.getLastCheck() != null) {
                        setText(service.getLastCheck().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                    } else {
                        setText("Never");
                    }
                }
            }
        });
        
        // Service actions column
        serviceActionsColumn.setCellFactory(column -> new TableCell<ServiceInfo, Void>() {
            private final Button restartBtn = new Button("Restart");
            private final Button stopBtn = new Button("Stop");
            private final Button logsBtn = new Button("Logs");
            
            {
                restartBtn.getStyleClass().addAll("action-button", "success-button");
                stopBtn.getStyleClass().addAll("action-button", "danger-button");
                logsBtn.getStyleClass().add("action-button");
                
                restartBtn.setOnAction(event -> {
                    ServiceInfo service = getTableView().getItems().get(getIndex());
                    restartService(service);
                });
                
                stopBtn.setOnAction(event -> {
                    ServiceInfo service = getTableView().getItems().get(getIndex());
                    stopService(service);
                });
                
                logsBtn.setOnAction(event -> {
                    ServiceInfo service = getTableView().getItems().get(getIndex());
                    showServiceLogs(service);
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    HBox buttons = new HBox(5);
                    buttons.getChildren().addAll(restartBtn, stopBtn, logsBtn);
                    setGraphic(buttons);
                }
            }
        });
        
        servicesTable.setItems(servicesList);
    }

    @FXML
    private void onRefreshClick() {
        loadServersData();
    }

    private void loadServersData() {
        Task<List<ServerInfo>> task = new Task<List<ServerInfo>>() {
            @Override
            protected List<ServerInfo> call() {
                return systemHealthService.getAllServers();
            }
        };
        
        task.setOnSucceeded(e -> {
            serversList.clear();
            serversList.addAll(task.getValue());
        });
        
        new Thread(task).start();
    }

    private void loadServicesForServer(Long serverId) {
        Task<List<ServiceInfo>> task = new Task<List<ServiceInfo>>() {
            @Override
            protected List<ServiceInfo> call() {
                return systemHealthService.getServerServices(serverId);
            }
        };
        
        task.setOnSucceeded(e -> {
            servicesList.clear();
            servicesList.addAll(task.getValue());
        });
        
        new Thread(task).start();
    }

    private void refreshServerHealth(ServerInfo server) {
        Task<ServerInfo> task = new Task<ServerInfo>() {
            @Override
            protected ServerInfo call() {
                return systemHealthService.updateServerHealth(server.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            ServerInfo updatedServer = task.getValue();
            int index = serversList.indexOf(server);
            if (index >= 0) {
                serversList.set(index, updatedServer);
            }
        });
        
        new Thread(task).start();
    }

    private void showServerLogs(ServerInfo server) {
        logsTextArea.setText("Loading logs for " + server.getName() + "...");
        
        Task<String> task = new Task<String>() {
            @Override
            protected String call() {
                return systemHealthService.getServiceLogs(server.getId(), "system");
            }
        };
        
        task.setOnSucceeded(e -> logsTextArea.setText(task.getValue()));
        
        new Thread(task).start();
    }

    private void restartService(ServiceInfo service) {
        systemHealthService.restartService(service.getServer().getId(), service.getServiceName());
        showAlert("Service Restart", "Restart command sent for " + service.getName());
    }

    private void stopService(ServiceInfo service) {
        systemHealthService.stopService(service.getServer().getId(), service.getServiceName());
        showAlert("Service Stop", "Stop command sent for " + service.getName());
    }

    private void showServiceLogs(ServiceInfo service) {
        logsTextArea.setText("Loading logs for " + service.getName() + "...");
        
        Task<String> task = new Task<String>() {
            @Override
            protected String call() {
                return systemHealthService.getServiceLogs(service.getServer().getId(), service.getServiceName());
            }
        };
        
        task.setOnSucceeded(e -> logsTextArea.setText(task.getValue()));
        
        new Thread(task).start();
    }

    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}
