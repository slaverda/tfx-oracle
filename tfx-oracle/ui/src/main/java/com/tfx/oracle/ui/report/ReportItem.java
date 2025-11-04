package com.tfx.oracle.ui.report;

import java.time.LocalDate;

/**
 * Report item record representing a single task/item in the executive report.
 * Used for display in sectioned tables (WebTrader, TT Mobile, TFBO).
 */
public record ReportItem(
    String platform,      // e.g., "WebTrader", "TT Mobile", "TFBO"
    String title,         // e.g., "v2.4.7 Release"
    JiraRef jira,         // click opens browser
    LocalDate release,    // nullable
    int progress,         // 0..100
    Status status,        // GREEN/AMBER/RED/TBD
    String comment,
    String responsible    // person full name
) {
    
    /**
     * Creates a ReportItem with basic validation.
     */
    public static ReportItem of(String platform, String title, String jiraKey, 
                               LocalDate release, int progress, Status status, 
                               String comment, String responsible) {
        return new ReportItem(
            platform != null ? platform : "",
            title != null ? title : "",
            JiraRef.of(jiraKey),
            release,
            Math.max(0, Math.min(100, progress)), // Clamp progress to 0-100
            status != null ? status : Status.TBD,
            comment != null ? comment : "",
            responsible != null ? responsible : ""
        );
    }
    
    /**
     * Returns the progress as a decimal for JavaFX ProgressBar (0.0 to 1.0).
     */
    public double getProgressDecimal() {
        return progress / 100.0;
    }
    
    /**
     * Returns formatted progress string with percentage.
     */
    public String getProgressText() {
        return progress + "%";
    }
    
    /**
     * Returns formatted release date or "TBD" if null.
     */
    public String getReleaseText() {
        if (release == null) {
            return "TBD";
        }
        return release.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
    }
}
