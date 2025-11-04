package com.tfx.oracle.ui.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.IntegerProperty;

/**
 * Data model for Epic header rows in the hierarchical executive report.
 * Represents Epic-level information with Done/Remaining counts and overall status.
 */
public class EpicRow {
    private final StringProperty epicName;
    private final StringProperty epicKey;
    private final StringProperty owner;
    private final StringProperty release;
    private final IntegerProperty doneCount;
    private final IntegerProperty remainingCount;
    private final StringProperty overallStatus;
    private final StringProperty comment;
    
    public EpicRow(String epicName, String epicKey, String owner, String release, 
                   int doneCount, int remainingCount, String overallStatus, String comment) {
        this.epicName = new SimpleStringProperty(epicName);
        this.epicKey = new SimpleStringProperty(epicKey);
        this.owner = new SimpleStringProperty(owner);
        this.release = new SimpleStringProperty(release);
        this.doneCount = new SimpleIntegerProperty(doneCount);
        this.remainingCount = new SimpleIntegerProperty(remainingCount);
        this.overallStatus = new SimpleStringProperty(overallStatus);
        this.comment = new SimpleStringProperty(comment);
    }
    
    // Getters
    public String getEpicName() { return epicName.get(); }
    public String getEpicKey() { return epicKey.get(); }
    public String getOwner() { return owner.get(); }
    public String getRelease() { return release.get(); }
    public int getDoneCount() { return doneCount.get(); }
    public int getRemainingCount() { return remainingCount.get(); }
    public String getOverallStatus() { return overallStatus.get(); }
    public String getComment() { return comment.get(); }
    
    // Property getters for JavaFX binding
    public StringProperty epicNameProperty() { return epicName; }
    public StringProperty epicKeyProperty() { return epicKey; }
    public StringProperty ownerProperty() { return owner; }
    public StringProperty releaseProperty() { return release; }
    public IntegerProperty doneCountProperty() { return doneCount; }
    public IntegerProperty remainingCountProperty() { return remainingCount; }
    public StringProperty overallStatusProperty() { return overallStatus; }
    public StringProperty commentProperty() { return comment; }
    
    // Setters
    public void setEpicName(String epicName) { this.epicName.set(epicName); }
    public void setEpicKey(String epicKey) { this.epicKey.set(epicKey); }
    public void setOwner(String owner) { this.owner.set(owner); }
    public void setRelease(String release) { this.release.set(release); }
    public void setDoneCount(int doneCount) { this.doneCount.set(doneCount); }
    public void setRemainingCount(int remainingCount) { this.remainingCount.set(remainingCount); }
    public void setOverallStatus(String overallStatus) { this.overallStatus.set(overallStatus); }
    public void setComment(String comment) { this.comment.set(comment); }
    
    /**
     * Returns the total count of issues (done + remaining).
     */
    public int getTotalCount() {
        return getDoneCount() + getRemainingCount();
    }
    
    /**
     * Returns formatted counts string for display.
     */
    public String getCountsDisplay() {
        return String.format("Done: %d — Remaining: %d", getDoneCount(), getRemainingCount());
    }
}
