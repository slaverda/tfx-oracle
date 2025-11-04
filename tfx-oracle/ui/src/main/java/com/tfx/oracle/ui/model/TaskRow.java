package com.tfx.oracle.ui.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Data model for task rows in the executive report UI tables.
 * Represents individual tasks with TaskName, Jira, Release, Progress, Status, Responsible, and Comment columns.
 */
public class TaskRow {
    private final StringProperty taskName;
    private final StringProperty jira;
    private final StringProperty release;
    private final StringProperty progress;
    private final StringProperty status;
    private final StringProperty responsible;
    private final StringProperty comment;
    
    public TaskRow(String taskName, String jira, String release, String progress, String status, String responsible, String comment) {
        this.taskName = new SimpleStringProperty(taskName);
        this.jira = new SimpleStringProperty(jira);
        this.release = new SimpleStringProperty(release);
        this.progress = new SimpleStringProperty(progress);
        this.status = new SimpleStringProperty(status);
        this.responsible = new SimpleStringProperty(responsible);
        this.comment = new SimpleStringProperty(comment);
    }
    
    // Getters
    public String getTaskName() { return taskName.get(); }
    public String getJira() { return jira.get(); }
    public String getRelease() { return release.get(); }
    public String getProgress() { return progress.get(); }
    public String getStatus() { return status.get(); }
    public String getResponsible() { return responsible.get(); }
    public String getComment() { return comment.get(); }
    
    // Property getters for JavaFX binding
    public StringProperty taskNameProperty() { return taskName; }
    public StringProperty jiraProperty() { return jira; }
    public StringProperty releaseProperty() { return release; }
    public StringProperty progressProperty() { return progress; }
    public StringProperty statusProperty() { return status; }
    public StringProperty responsibleProperty() { return responsible; }
    public StringProperty commentProperty() { return comment; }
    
    // Setters
    public void setTaskName(String taskName) { this.taskName.set(taskName); }
    public void setJira(String jira) { this.jira.set(jira); }
    public void setRelease(String release) { this.release.set(release); }
    public void setProgress(String progress) { this.progress.set(progress); }
    public void setStatus(String status) { this.status.set(status); }
    public void setResponsible(String responsible) { this.responsible.set(responsible); }
    public void setComment(String comment) { this.comment.set(comment); }
}
