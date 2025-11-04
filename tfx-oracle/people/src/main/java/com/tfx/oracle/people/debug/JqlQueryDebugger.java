package com.tfx.oracle.people.debug;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Simple debug utility to show exact JQL queries for TFBO team members
 */
public class JqlQueryDebugger {
    
    public static void main(String[] args) {
        System.out.println("=== EXACT JQL QUERIES FOR TFBO TEAM ===");
        System.out.println();
        
        // TFBO team members from memory (based on previous logs)
        String[] tfboEmails = {
            "bborislavov@thinkmarkets.com",  // Borislav Borislavov
            "sivanov@thinkmarkets.com",      // Svetoslav Ivanov  
            "nnaydenov@thinkmarkets.com",    // Nikola Naydenov
            "rnikolov@thinkmarkets.com"      // Roman Nikolov
        };
        
        String[] tfboNames = {
            "Borislav Borislavov",
            "Svetoslav Ivanov", 
            "Nikola Naydenov",
            "Roman Nikolov"
        };
        
        // Define date range (Last Week example - 7 days)
        LocalDate endDate = LocalDate.now().minusDays(1); // Yesterday
        LocalDate startDate = endDate.minusDays(6); // 7 days ago
        
        System.out.println("📅 DATE RANGE: " + startDate + " to " + endDate);
        System.out.println();
        
        // Show exact JQL query for each TFBO developer
        for (int i = 0; i < tfboEmails.length; i++) {
            System.out.println("👤 DEVELOPER " + (i + 1) + ": " + tfboNames[i]);
            System.out.println("   Email: " + tfboEmails[i]);
            
            // Generate the exact JQL query that would be executed
            String jql = buildJQLQuery(tfboEmails[i], startDate, endDate);
            System.out.println("   🔍 EXACT JQL QUERY:");
            System.out.println("   " + jql);
            System.out.println();
        }
        
        System.out.println("=== COMPARISON WITH MANUAL QUERY ===");
        System.out.println("Your manual query searches these 3 users:");
        System.out.println("- smihaylov@thinkmarkets.com");
        System.out.println("- bborislavov@thinkmarkets.com");  
        System.out.println("- rnikolov@thinkmarkets.com");
        System.out.println();
        System.out.println("Your system searches these 4 TFBO users:");
        for (int i = 0; i < tfboEmails.length; i++) {
            System.out.println("- " + tfboEmails[i]);
        }
        System.out.println();
        System.out.println("KEY DIFFERENCE: sivanov@thinkmarkets.com vs smihaylov@thinkmarkets.com");
        System.out.println("=== END DEBUG OUTPUT ===");
    }
    
    /**
     * Copy of the exact buildJQLQuery method from JiraIntegrationService
     */
    private static String buildJQLQuery(String employeeEmail, LocalDate startDate, LocalDate endDate) {
        String jql = String.format(
            "assignee = \"%s\" AND updated >= \"%s\" AND updated <= \"%s\" AND status NOT IN (\"Aborted\", \"To Do\", \"Won't Fix\") ORDER BY assignee, updated DESC",
            employeeEmail,
            startDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
            endDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        );
        return jql;
    }
}
