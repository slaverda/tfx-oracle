package com.tfx.oracle.ui.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Unified data model for hierarchical display in the executive report.
 * Can represent Epic headers, subsection headers, or child issues.
 */
public class HierarchicalRow {
    public enum RowType {
        EPIC_HEADER,      // Bold green header for Epics
        SUBSECTION_HEADER, // "Done" or "Remaining" sections
        CHILD_ISSUE       // Individual issues under subsections
    }
    
    public enum StatusCategory {
        DONE("Done", "status-done"),
        IN_PROGRESS("In Progress", "status-in-progress"),
        TO_DO("To Do", "status-todo"),
        UNKNOWN("Unknown", "status-unknown");
        
        private final String displayName;
        private final String styleClass;
        
        StatusCategory(String displayName, String styleClass) {
            this.displayName = displayName;
            this.styleClass = styleClass;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public String getStyleClass() {
            return styleClass;
        }
        
        public static StatusCategory fromString(String status) {
            if (status == null) return UNKNOWN;
            switch (status.toLowerCase()) {
                case "done": return DONE;
                case "in progress": 
                case "in_progress": 
                    return IN_PROGRESS;
                case "to do":
                case "todo":
                    return TO_DO;
                default: return UNKNOWN;
            }
        }
    }
    
    private final RowType rowType;
    private final StringProperty column1; // Epic Name / Issue Key (with link)
    private final StringProperty column2; // Epic Key / Title
    private final StringProperty column3; // Owner / Status Badge
    private final StringProperty column4; // Release / Assignee
    private final StringProperty column5; // Done Count / Release
    private final StringProperty column6; // Remaining Count / Comment
    private final StringProperty column7; // Overall Status / Last Updated
    private final StringProperty column8; // Comment / (empty)
    private final int indentLevel;        // 0=Epic, 1=Subsection, 2=Child
    private final StatusCategory statusCategory; // Status for styling
    private final String epicKey;         // For grouping and filtering
    
    // Constructor for Epic header
    public static HierarchicalRow createEpicHeader(String epicName, String epicKey, String owner, 
                                                  String release, int doneCount, int remainingCount, 
                                                  String overallStatus, String comment) {
        return new HierarchicalRow(RowType.EPIC_HEADER, 0, 
            epicName, 
            epicKey, 
            owner, 
            release, 
            String.valueOf(doneCount), 
            String.valueOf(remainingCount), 
            overallStatus, 
            comment,
            StatusCategory.fromString(overallStatus),
            epicKey);
    }
    
    // Constructor for subsection header (Done/Remaining)
    public static HierarchicalRow createSubsectionHeader(String subsectionName, String epicKey) {
        return new HierarchicalRow(
            RowType.SUBSECTION_HEADER, 
            1,
            subsectionName, "", "", "", "", "", "", "", 
            StatusCategory.UNKNOWN,
            epicKey);
    }
    
    // Constructor for child issue
    public static HierarchicalRow createChildIssue(String issueKey, String title, String status,
                                                  String assignee, String release, String comment, 
                                                  String lastUpdated, String epicKey) {
        StatusCategory category = StatusCategory.fromString(status);
        return new HierarchicalRow(
            RowType.CHILD_ISSUE, 
            2,
            issueKey, 
            title, 
            status, 
            assignee, 
            release, 
            comment, 
            lastUpdated, 
            "", // column8 - empty for child issues
            category,
            epicKey);
    }
    
    // Private constructor used by factory methods
    private HierarchicalRow(RowType rowType, int indentLevel, 
                          String col1, String col2, String col3, String col4, 
                          String col5, String col6, String col7, String col8,
                          StatusCategory statusCategory, String epicKey) {
        this.rowType = rowType;
        this.indentLevel = indentLevel;
        this.statusCategory = statusCategory;
        this.epicKey = epicKey;
        
        // Initialize properties with plain text values (NO HTML)
        this.column1 = new SimpleStringProperty(col1);
        this.column2 = new SimpleStringProperty(col2);
        this.column3 = new SimpleStringProperty(col3);
        this.column4 = new SimpleStringProperty(col4);
        this.column5 = new SimpleStringProperty(col5);
        this.column6 = new SimpleStringProperty(col6);
        this.column7 = new SimpleStringProperty(col7);
        this.column8 = new SimpleStringProperty(col8);
    }
    
    // Getters for properties
    public RowType getRowType() { return rowType; }
    public int getIndentLevel() { return indentLevel; }
    public StatusCategory getStatusCategory() { return statusCategory; }
    public String getEpicKey() { return epicKey; }
    
    // Property getters for table binding
    public StringProperty column1Property() { return column1; }
    public StringProperty column2Property() { return column2; }
    public StringProperty column3Property() { return column3; }
    public StringProperty column4Property() { return column4; }
    public StringProperty column5Property() { return column5; }
    public StringProperty column6Property() { return column6; }
    public StringProperty column7Property() { return column7; }
    public StringProperty column8Property() { return column8; }
    
    // Simple getters for table cell value factories
    public String getColumn1() { return column1.get(); }
    public String getColumn2() { return column2.get(); }
    public String getColumn3() { return column3.get(); }
    public String getColumn4() { return column4.get(); }
    public String getColumn5() { return column5.get(); }
    public String getColumn6() { return column6.get(); }
    public String getColumn7() { return column7.get(); }
    public String getColumn8() { return column8.get(); }
    
    // Helper method to get CSS style class for this row
    public String getRowStyleClass() {
        switch (rowType) {
            case EPIC_HEADER: return "epic-header";
            case SUBSECTION_HEADER: return "subsection-header";
            case CHILD_ISSUE: return "child-issue";
            default: return "";
        }
    }
    
    // Helper method to get CSS style for indentation
    public String getIndentStyle() {
        int paddingLeft = indentLevel * 20; // 20px per indent level
        return String.format("-fx-padding: 0 0 0 %dpx;", paddingLeft);
    }
    
    // Setters
    public void setColumn1(String value) { this.column1.set(value); }
    public void setColumn2(String value) { this.column2.set(value); }
    public void setColumn3(String value) { this.column3.set(value); }
    public void setColumn4(String value) { this.column4.set(value); }
    public void setColumn5(String value) { this.column5.set(value); }
    public void setColumn6(String value) { this.column6.set(value); }
    public void setColumn7(String value) { this.column7.set(value); }
    public void setColumn8(String value) { this.column8.set(value); }
    
    /**
     * Returns true if this is an Epic header row.
     */
    public boolean isEpicHeader() {
        return rowType == RowType.EPIC_HEADER;
    }
    
    /**
     * Returns true if this is a subsection header row.
     */
    public boolean isSubsectionHeader() {
        return rowType == RowType.SUBSECTION_HEADER;
    }
    
    /**
     * Returns true if this is a child issue row.
     */
    public boolean isChildIssue() {
        return rowType == RowType.CHILD_ISSUE;
    }
    
    /**
     * Get the status category text for display in badges
     */
    public String getStatusCategoryText() {
        return statusCategory != null ? statusCategory.getDisplayName() : "";
    }
}
