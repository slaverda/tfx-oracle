package com.tfx.oracle.ui.report;

/**
 * Status enumeration for report items with color coding.
 */
public enum Status {
    GREEN("Green", "#5aa832"),
    AMBER("Amber", "#f4b400"),
    RED("Red", "#d93025"),
    BLOCKED("Blocked", "#9aa5b1"),
    TBD("TBD", "#9aa5b1");
    
    private final String displayName;
    private final String color;
    
    Status(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getColor() {
        return color;
    }
    
    public String getCssClass() {
        return "status-" + name().toLowerCase();
    }
}
