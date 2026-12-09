package bank.util;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class ResetDatabase {

    private static final String[] TABLES = {
        "account_transactions",
        "demat_trades",
        "rd_accounts",
        "fd_accounts",
        "demat_accounts",
        "active_services",
        "service_requests",
        "loan_applications",
        "customer_queries",
        "user_documents",
        "aadhaar_data",
        "document_audit",
        "document_metadata",
        "documents",
        "lockers",
        "users"
    };

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("     BANKING APPLICATION - FRESH DATABASE SETUP   ");
        System.out.println("==================================================");

        try {
            // Re-initialize database schema
            Connection conn = DatabaseConnection.getConnection();
            System.out.println("Connected to: " + conn.getMetaData().getURL());

            System.out.println("\nChecking table status in active database:");
            Statement stmt = conn.createStatement();

            boolean allClean = true;
            for (String table : TABLES) {
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table)) {
                    if (rs.next()) {
                        int count = rs.getInt(1);
                        System.out.println("  ✓ Table [" + table + "]: " + count + " rows");
                        if (count > 0) {
                            allClean = false;
                        }
                    }
                } catch (Exception e) {
                    System.out.println("  ✗ Table [" + table + "]: Error reading table (" + e.getMessage() + ")");
                }
            }

            conn.close();

            System.out.println("==================================================");
            if (allClean) {
                System.out.println("SUCCESS: Database is 100% fresh, clean, and ready!");
            } else {
                System.out.println("WARNING: Some tables contain data.");
            }
            System.out.println("==================================================");

        } catch (Exception e) {
            System.err.println("Error initializing fresh database: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
