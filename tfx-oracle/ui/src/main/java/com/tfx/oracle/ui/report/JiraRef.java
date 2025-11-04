package com.tfx.oracle.ui.report;

/**
 * Jira reference record containing key and URL for hyperlink functionality.
 */
public record JiraRef(String key, String url) {
    
    /**
     * Creates a JiraRef with a generated URL based on the key.
     * Assumes standard Jira URL pattern.
     */
    public static JiraRef of(String key) {
        if (key == null || key.trim().isEmpty()) {
            return new JiraRef("", "");
        }
        // Generate URL - this can be configured based on your Jira instance
        String url = "https://jira.company.com/browse/" + key;
        return new JiraRef(key, url);
    }
    
    /**
     * Returns true if this JiraRef has valid data.
     */
    public boolean isValid() {
        return key != null && !key.trim().isEmpty() && url != null && !url.trim().isEmpty();
    }
}
