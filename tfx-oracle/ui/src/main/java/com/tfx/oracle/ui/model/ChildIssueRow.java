package com.tfx.oracle.ui.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Data model for child issue rows in the hierarchical executive report.
 * Represents individual issues under Epic sections, grouped by Done/Remaining status.
 */
public class ChildIssueRow {
    private final StringProperty issueKey;
    private final StringProperty title;
    private final StringProperty statusCategory; // "Done", "In Progress", "To Do"
    private final StringProperty assignee;
    private final StringProperty release;
    private final StringProperty comment;
    private final StringProperty lastUpdated;
    private final StringProperty subsection; // "Done" or "Remaining"
    
    public ChildIssueRow(String issueKey, String title, String statusCategory, String assignee, 
                        String release, String comment, LocalDateTime lastUpdated) {
        this.issueKey = new SimpleStringProperty(issueKey);
        this.title = new SimpleStringProperty(title);
        this.statusCategory = new SimpleStringProperty(statusCategory);
        this.assignee = new SimpleStringProperty(assignee);
        this.release = new SimpleStringProperty(release);
        this.comment = new SimpleStringProperty(comment);
        this.lastUpdated = new SimpleStringProperty(formatLastUpdated(lastUpdated));
        this.subsection = new SimpleStringProperty(determineSubsection(statusCategory));
    }
    
    private String formatLastUpdated(LocalDateTime dateTime) {
        if (dateTime == null) return "";
        return dateTime.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
    }
    
    private String determineSubsection(String statusCategory) {
        if (statusCategory == null) return "Remaining";
        
        switch (statusCategory.toLowerCase()) {
            case "done":
            case "closed":
                return "Done";
            case "in progress":
            case "in development":
            case "to do":
            case "open":
            case "new":
            default:
                return "Remaining";
        }
    }
    
    // Getters
    public String getIssueKey() { return issueKey.get(); }
    public String getTitle() { return title.get(); }
    public String getStatusCategory() { return statusCategory.get(); }
    public String getAssignee() { return assignee.get(); }
    public String getRelease() { return release.get(); }
    public String getComment() { return comment.get(); }
    public String getLastUpdated() { return lastUpdated.get(); }
    public String getSubsection() { return subsection.get(); }
    
    // Property getters for JavaFX binding
    public StringProperty issueKeyProperty() { return issueKey; }
    public StringProperty titleProperty() { return title; }
    public StringProperty statusCategoryProperty() { return statusCategory; }
    public StringProperty assigneeProperty() { return assignee; }
    public StringProperty releaseProperty() { return release; }
    public StringProperty commentProperty() { return comment; }
    public StringProperty lastUpdatedProperty() { return lastUpdated; }
    public StringProperty subsectionProperty() { return subsection; }
    
    // Setters
    public void setIssueKey(String issueKey) { this.issueKey.set(issueKey); }
    public void setTitle(String title) { this.title.set(title); }
    public void setStatusCategory(String statusCategory) { 
        this.statusCategory.set(statusCategory);
        this.subsection.set(determineSubsection(statusCategory));
    }
    public void setAssignee(String assignee) { this.assignee.set(assignee); }
    public void setRelease(String release) { this.release.set(release); }
    public void setComment(String comment) { this.comment.set(comment); }
    public void setLastUpdated(String lastUpdated) { this.lastUpdated.set(lastUpdated); }
    
    /**
     * Returns true if this issue is in the "Done" subsection.
     */
    public boolean isDone() {
        return "Done".equals(getSubsection());
    }
    
    /**
     * Returns true if this issue is in the "Remaining" subsection.
     */
    public boolean isRemaining() {
        return "Remaining".equals(getSubsection());
    }
    
    /**
     * Returns the CSS class for the status badge.
     */
    public String getStatusBadgeClass() {
        if (statusCategory.get() == null) return "badge-todo";
        
        switch (statusCategory.get().toLowerCase()) {
            case "done":
            case "closed":
                return "badge-done";
            case "in progress":
            case "in development":
                return "badge-progress";
            case "to do":
            case "open":
            case "new":
            default:
                return "badge-todo";
        }
    }
}
