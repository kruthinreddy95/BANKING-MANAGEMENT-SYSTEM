package bank.util;

import java.sql.*;

public class DatabaseConnection {
    private static String URL;
    private static String USERNAME;
    private static String PASSWORD;
    private static volatile boolean schemaInitialized = false;

    static {
        detectAndConfigureDatabase();
        try {
            initializeSchema();
        } catch (SQLException e) {
            System.err.println("Warning: Failed to initialize database schema: " + e.getMessage());
        }
    }

    private static synchronized void detectAndConfigureDatabase() {
        if (URL != null) {
            return;
        }

        // 1. Check System Properties or Environment Variables
        String envUrl = System.getProperty("db.url", System.getenv("DB_URL"));
        String envUser = System.getProperty("db.user", System.getenv("DB_USER"));
        String envPass = System.getProperty("db.password", System.getenv("DB_PASSWORD"));

        if (envUrl != null && !envUrl.trim().isEmpty()) {
            URL = envUrl;
            USERNAME = envUser != null ? envUser : "";
            PASSWORD = envPass != null ? envPass : "";
            System.out.println("DEBUG: Using database from environment/system properties: " + URL);
            return;
        }

        // 2. Try MySQL on local port 3306
        String[] mysqlPasswords = {"12345678", "root", "11111111", "", "password", "123456"};
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            for (String pass : mysqlPasswords) {
                String testUrl = "jdbc:mysql://127.0.0.1:3306/bank_management?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
                try (Connection conn = DriverManager.getConnection(testUrl, "root", pass)) {
                    URL = testUrl;
                    USERNAME = "root";
                    PASSWORD = pass;
                    System.out.println("DEBUG: Connected to local MySQL server at " + URL + " (user=root)");
                    return;
                } catch (Exception ignored) {
                }
            }
        } catch (ClassNotFoundException ignored) {
        }

        // 3. Fallback to H2 Embedded Database
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
        URL = "jdbc:h2:~/bank_management;MODE=MySQL";
        USERNAME = "sa";
        PASSWORD = "";
        System.out.println("DEBUG: Falling back to H2 embedded database: " + URL);
    }

    public static Connection getConnection() throws SQLException {
        if (!schemaInitialized) {
            initializeSchema();
        }
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }

    private static synchronized void initializeSchema() throws SQLException {
        if (schemaInitialized) {
            return;
        }

        detectAndConfigureDatabase();

        try (Connection conn = DriverManager.getConnection(URL, USERNAME, PASSWORD);
             Statement stmt = conn.createStatement()) {

            // Core app tables referenced by Swing UI.
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                "user_id VARCHAR(50) PRIMARY KEY," +
                "password VARCHAR(255) NOT NULL," +
                "first_name VARCHAR(100)," +
                "last_name VARCHAR(100)," +
                "aadhaar_number VARCHAR(20)," +
                "email VARCHAR(150)," +
                "phone VARCHAR(20)," +
                "date_of_birth VARCHAR(20)," +
                "gender VARCHAR(20)," +
                "nationality VARCHAR(50)," +
                "address VARCHAR(500)," +
                "pincode VARCHAR(10)," +
                "district VARCHAR(100)," +
                "state VARCHAR(100)," +
                "account_number VARCHAR(30)," +
                "balance DECIMAL(18,2) DEFAULT 0.00," +
                "debit_card VARCHAR(30)," +
                "card_expiry VARCHAR(10)," +
                "cvv VARCHAR(5)," +
                "uploaded_document_id INT," +
                "uploaded_document_name VARCHAR(255)," +
                "uploaded_document_uploaded_at TIMESTAMP," +
                "upi_id VARCHAR(50)," +
                "otp_bypass BOOLEAN DEFAULT FALSE," +
                "otp_login_disabled BOOLEAN DEFAULT FALSE," +
                "locker_access_disabled BOOLEAN DEFAULT FALSE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS lockers (" +
                "locker_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "locker_number VARCHAR(30) NOT NULL," +
                "locker_type VARCHAR(20) DEFAULT 'SMALL'," +
                "annual_fee DECIMAL(18,2) DEFAULT 1500.00," +
                "status VARCHAR(20) DEFAULT 'ACTIVE'," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                "UNIQUE(user_id)" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS documents (" +
                "document_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50)," +
                "document_type VARCHAR(50) NOT NULL," +
                "file_name VARCHAR(255) NOT NULL," +
                "file_content LONGBLOB NOT NULL," +
                "file_mime_type VARCHAR(100)," +
                "file_size BIGINT," +
                "uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "is_active BOOLEAN DEFAULT TRUE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS document_metadata (" +
                "metadata_id INT AUTO_INCREMENT PRIMARY KEY," +
                "document_id INT NOT NULL," +
                "extraction_status VARCHAR(50)," +
                "extracted_data LONGTEXT," +
                "extraction_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "extraction_error_message LONGTEXT," +
                "FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS document_audit (" +
                "audit_id INT AUTO_INCREMENT PRIMARY KEY," +
                "document_id INT," +
                "action VARCHAR(100) NOT NULL," +
                "performed_by VARCHAR(100)," +
                "performed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "old_value LONGTEXT," +
                "new_value LONGTEXT," +
                "description LONGTEXT," +
                "FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE SET NULL" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS user_documents (" +
                "user_doc_id INT AUTO_INCREMENT PRIMARY KEY," +
                "account_number VARCHAR(20)," +
                "document_id INT NOT NULL," +
                "document_status VARCHAR(50) DEFAULT 'ACTIVE'," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE CASCADE," +
                "UNIQUE(account_number, document_id)" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS aadhaar_data (" +
                "aadhaar_id INT AUTO_INCREMENT PRIMARY KEY," +
                "document_id INT NOT NULL," +
                "aadhaar_number VARCHAR(20)," +
                "name VARCHAR(255)," +
                "dob DATE," +
                "gender VARCHAR(10)," +
                "address LONGTEXT," +
                "pincode VARCHAR(6)," +
                "extraction_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE CASCADE," +
                "UNIQUE(document_id)" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS loan_applications (" +
                "loan_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "loan_type VARCHAR(50) NOT NULL," +
                "loan_amount DECIMAL(18,2) NOT NULL," +
                "tenure_months INT NOT NULL," +
                "purpose VARCHAR(500)," +
                "interest_rate DECIMAL(5,2)," +
                "loan_document_id INT," +
                "loan_document_name VARCHAR(255)," +
                "status VARCHAR(20) DEFAULT 'PENDING'," +
                "admin_remarks VARCHAR(500)," +
                "requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "processed_at TIMESTAMP," +
                "processed_by VARCHAR(50)," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS service_requests (" +
                "request_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "service_code VARCHAR(60) NOT NULL," +
                "service_name VARCHAR(120) NOT NULL," +
                "request_details LONGTEXT," +
                "status VARCHAR(20) DEFAULT 'PENDING'," +
                "admin_remarks VARCHAR(500)," +
                "requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "processed_at TIMESTAMP," +
                "processed_by VARCHAR(50)," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS active_services (" +
                "active_service_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "service_code VARCHAR(60) NOT NULL," +
                "service_name VARCHAR(120) NOT NULL," +
                "metadata LONGTEXT," +
                "activated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "status VARCHAR(20) DEFAULT 'ACTIVE'," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                "UNIQUE(user_id, service_code)" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS rd_accounts (" +
                "rd_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "monthly_deposit DECIMAL(18,2) NOT NULL," +
                "tenure_months INT NOT NULL," +
                "interest_rate DECIMAL(5,2) NOT NULL," +
                "estimated_maturity DECIMAL(18,2)," +
                "opened_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "status VARCHAR(20) DEFAULT 'ACTIVE'," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS fd_accounts (" +
                "fd_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "deposit_amount DECIMAL(18,2) NOT NULL," +
                "tenure_months INT NOT NULL," +
                "interest_rate DECIMAL(5,2) NOT NULL," +
                "estimated_maturity DECIMAL(18,2)," +
                "opened_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "status VARCHAR(20) DEFAULT 'ACTIVE'," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS demat_accounts (" +
                "demat_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "dp_id VARCHAR(20) NOT NULL," +
                "bo_id VARCHAR(20) NOT NULL," +
                "broker_name VARCHAR(120) DEFAULT 'Bank Securities'," +
                "opened_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "status VARCHAR(20) DEFAULT 'ACTIVE'," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                "UNIQUE(dp_id, bo_id)" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS demat_trades (" +
                "trade_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "demat_id INT NOT NULL," +
                "trade_type VARCHAR(10) NOT NULL," +
                "symbol VARCHAR(30) NOT NULL," +
                "quantity INT NOT NULL," +
                "price DECIMAL(18,2) NOT NULL," +
                "total_amount DECIMAL(18,2) NOT NULL," +
                "status VARCHAR(20) DEFAULT 'SUCCESS'," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                "FOREIGN KEY (demat_id) REFERENCES demat_accounts(demat_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS account_transactions (" +
                "transaction_id INT AUTO_INCREMENT PRIMARY KEY," +
                "transaction_no VARCHAR(40) NOT NULL," +
                "from_user_id VARCHAR(50) NOT NULL," +
                "from_account_number VARCHAR(30) NOT NULL," +
                "to_user_id VARCHAR(50) NOT NULL," +
                "to_account_number VARCHAR(30) NOT NULL," +
                "channel VARCHAR(30) NOT NULL," +
                "reference_value VARCHAR(100)," +
                "amount DECIMAL(18,2) NOT NULL," +
                "remarks VARCHAR(500)," +
                "status VARCHAR(20) DEFAULT 'SUCCESS'," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (from_user_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                "FOREIGN KEY (to_user_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                "UNIQUE(transaction_no)" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS customer_queries (" +
                "query_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "subject VARCHAR(200) NOT NULL," +
                "query_text LONGTEXT NOT NULL," +
                "status VARCHAR(20) DEFAULT 'OPEN'," +
                "resolution_text LONGTEXT," +
                "requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "resolved_at TIMESTAMP," +
                "resolved_by VARCHAR(50)," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ")");

            // Backward-compatible migration for existing tables.
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN uploaded_document_id INT");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN uploaded_document_name VARCHAR(255)");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN uploaded_document_uploaded_at TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN aadhaar_number VARCHAR(20)");
            executeSafe(stmt, "CREATE UNIQUE INDEX idx_users_aadhaar_number ON users(aadhaar_number)");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN upi_id VARCHAR(50)");
            executeSafe(stmt, "CREATE UNIQUE INDEX idx_users_upi_id ON users(upi_id)");

            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN account_number VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN admin_remarks VARCHAR(500)");
            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN processed_at TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN processed_by VARCHAR(50)");
            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN credited_at TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN interest_rate DECIMAL(5,2)");
            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN loan_document_id INT");
            executeSafe(stmt, "ALTER TABLE loan_applications ADD COLUMN loan_document_name VARCHAR(255)");

            executeSafe(stmt, "ALTER TABLE service_requests ADD COLUMN account_number VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE service_requests ADD COLUMN request_details LONGTEXT");
            executeSafe(stmt, "ALTER TABLE service_requests ADD COLUMN status VARCHAR(20) DEFAULT 'PENDING'");
            executeSafe(stmt, "ALTER TABLE service_requests ADD COLUMN admin_remarks VARCHAR(500)");
            executeSafe(stmt, "ALTER TABLE service_requests ADD COLUMN processed_at TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE service_requests ADD COLUMN processed_by VARCHAR(50)");

            executeSafe(stmt, "ALTER TABLE active_services ADD COLUMN account_number VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE active_services ADD COLUMN metadata LONGTEXT");
            executeSafe(stmt, "ALTER TABLE active_services ADD COLUMN activated_at TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE active_services ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE'");

            executeSafe(stmt, "ALTER TABLE rd_accounts ADD COLUMN estimated_maturity DECIMAL(18,2)");
            executeSafe(stmt, "ALTER TABLE rd_accounts ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE'");

            executeSafe(stmt, "ALTER TABLE fd_accounts ADD COLUMN estimated_maturity DECIMAL(18,2)");
            executeSafe(stmt, "ALTER TABLE fd_accounts ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE'");

            executeSafe(stmt, "ALTER TABLE demat_accounts ADD COLUMN broker_name VARCHAR(120) DEFAULT 'Bank Securities'");
            executeSafe(stmt, "ALTER TABLE demat_accounts ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE'");

            executeSafe(stmt, "ALTER TABLE demat_trades ADD COLUMN account_number VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE demat_trades ADD COLUMN status VARCHAR(20) DEFAULT 'SUCCESS'");
            executeSafe(stmt, "ALTER TABLE demat_trades ADD COLUMN created_at TIMESTAMP");

            executeSafe(stmt, "ALTER TABLE lockers ADD COLUMN locker_type VARCHAR(20) DEFAULT 'SMALL'");
            executeSafe(stmt, "ALTER TABLE lockers ADD COLUMN annual_fee DECIMAL(18,2) DEFAULT 1500.00");
            executeSafe(stmt, "ALTER TABLE lockers ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE'");
            executeSafe(stmt, "ALTER TABLE lockers ADD COLUMN updated_at TIMESTAMP");
            executeSafe(stmt, "CREATE UNIQUE INDEX idx_lockers_user_id_unique ON lockers(user_id)");

            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN transaction_no VARCHAR(40)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN from_user_id VARCHAR(50)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN from_account_number VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN to_user_id VARCHAR(50)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN to_account_number VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN channel VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN reference_value VARCHAR(100)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN amount DECIMAL(18,2)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN remarks VARCHAR(500)");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN status VARCHAR(20) DEFAULT 'SUCCESS'");
            executeSafe(stmt, "ALTER TABLE account_transactions ADD COLUMN created_at TIMESTAMP");
            executeSafe(stmt, "CREATE UNIQUE INDEX idx_account_transactions_no ON account_transactions(transaction_no)");

            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN account_number VARCHAR(30)");
            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN subject VARCHAR(200)");
            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN query_text LONGTEXT");
            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN status VARCHAR(20) DEFAULT 'OPEN'");
            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN resolution_text LONGTEXT");
            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN requested_at TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN resolved_at TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE customer_queries ADD COLUMN resolved_by VARCHAR(50)");

            executeSafe(stmt, "ALTER TABLE users ADD COLUMN otp_bypass BOOLEAN DEFAULT FALSE");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN otp_login_disabled BOOLEAN DEFAULT FALSE");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN locker_access_disabled BOOLEAN DEFAULT FALSE");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN is_online BOOLEAN DEFAULT FALSE");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN is_restricted BOOLEAN DEFAULT FALSE");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN account_status VARCHAR(20) DEFAULT 'ACTIVE'");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN last_login_time TIMESTAMP");
            executeSafe(stmt, "ALTER TABLE users ADD COLUMN last_logout_time TIMESTAMP");
            executeSafe(stmt, "CREATE TABLE IF NOT EXISTS customer_login_logs (" +
                "log_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "user_name VARCHAR(150)," +
                "action VARCHAR(20) NOT NULL," +
                "ip_address VARCHAR(50) DEFAULT '127.0.0.1'," +
                "status VARCHAR(20) DEFAULT 'SUCCESS'," +
                "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")");
            executeSafe(stmt, "CREATE TABLE IF NOT EXISTS system_settings (setting_key VARCHAR(100) PRIMARY KEY, setting_value VARCHAR(255) NOT NULL, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_by VARCHAR(50))");
            executeSafe(stmt, "INSERT INTO system_settings (setting_key, setting_value, updated_by) VALUES ('global_otp_bypass', 'false', 'SYSTEM') ON DUPLICATE KEY UPDATE setting_key = setting_key");
            executeSafe(stmt, "CREATE TABLE IF NOT EXISTS admin_audit_logs (log_id INT AUTO_INCREMENT PRIMARY KEY, admin_id VARCHAR(50) NOT NULL, target_user_id VARCHAR(50), action_type VARCHAR(50) NOT NULL, description LONGTEXT NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Clean fresh initialization: No dummy sample users seeded automatically
        }

        schemaInitialized = true;
    }

    private static void executeSafe(Statement stmt, String sql) {
        try {
            stmt.execute(sql);
        } catch (SQLException e) {
            // Ignore column/index existence warnings during schema initialization
        }
    }

    public static void main(String[] args) {
        try (Connection conn = getConnection()) {
            System.out.println("Database connection test SUCCESS!");
            System.out.println("Connected URL: " + URL);
            System.out.println("Connected User: " + USERNAME);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}