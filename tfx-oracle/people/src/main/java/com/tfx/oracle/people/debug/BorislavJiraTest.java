package com.tfx.oracle.people.debug;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Test to show exact Jira API call for Borislav Borislavov
 */
public class BorislavJiraTest {
    
    public static void main(String[] args) {
        System.out.println("=== BORISLAV JIRA API TEST ===");
        System.out.println();
        
        // Exact same parameters as our system
        String email = "bborislavov@thinkmarkets.com";
        LocalDate startDate = LocalDate.of(2025, 9, 10);
        LocalDate endDate = LocalDate.of(2025, 9, 16);
        
        // Build exact JQL query
        String jql = String.format(
            "assignee = \"%s\" AND updated >= \"%s\" AND updated <= \"%s\" AND status NOT IN (\"Aborted\", \"To Do\", \"Won't Fix\") ORDER BY assignee, updated DESC",
            email,
            startDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
            endDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        );
        
        System.out.println("👤 DEVELOPER: Borislav Borislavov");
        System.out.println("📧 EMAIL: " + email);
        System.out.println("📅 DATE RANGE: " + startDate + " to " + endDate);
        System.out.println();
        System.out.println("🔍 EXACT JQL QUERY:");
        System.out.println(jql);
        System.out.println();
        
        // Build exact API URL
        try {
            String encodedJql = URLEncoder.encode(jql, StandardCharsets.UTF_8);
            String apiUrl = String.format(
                "https://thinkmarkets.atlassian.net/rest/api/3/search/jql?jql=%s&fields=*all&maxResults=1000",
                encodedJql
            );
            
            System.out.println("🌐 EXACT API URL:");
            System.out.println(apiUrl);
            System.out.println();
            
            System.out.println("📊 EXPECTED RESULTS:");
            System.out.println("Based on your Jira screenshot, this should return 4 tickets:");
            System.out.println("- TMJV-11: Increase the max. number of demos per demo lea...");
            System.out.println("- TMJV-8: TFBO - Bulk Archive TT Funded Trader Accounts");
            System.out.println("- TMJV-9: Request for getting user status with CFD params");
            System.out.println("- TMJV-16: mPortal does not allow to reject partner invoice");
            System.out.println();
            
            System.out.println("🚨 IF SYSTEM SHOWS 0 TICKETS:");
            System.out.println("1. Check Jira API authentication (API token)");
            System.out.println("2. Check network connectivity to thinkmarkets.atlassian.net");
            System.out.println("3. Check if API response parsing is working");
            System.out.println("4. Check if there are any HTTP errors (401, 403, 400)");
            
        } catch (Exception e) {
            System.err.println("Error building URL: " + e.getMessage());
        }
        
        System.out.println();
        System.out.println("=== END TEST ===");
    }
}
