package bank.util;

import java.sql.*;

public class DatabaseConnection {
    // Using H2 embedded database for testing - no MySQL required
    private static final String URL = "jdbc:h2:~/bank_management;MODE=MySQL";
    private static final String USERNAME = "sa";
    private static final String PASSWORD = "";
    private static volatile boolean schemaInitialized = false;
    
    static {
        try {
            Class.forName("org.h2.Driver");
            initializeSchema();
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        } catch (SQLException e) {
            throw new ExceptionInInitializerError("Failed to initialize database schema: " + e.getMessage());
        }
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
                "uploaded_document_uploaded_at TIMESTAMP" +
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
                "file_content BLOB NOT NULL," +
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
                "extracted_data CLOB," +
                "extraction_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "extraction_error_message CLOB," +
                "FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS document_audit (" +
                "audit_id INT AUTO_INCREMENT PRIMARY KEY," +
                "document_id INT," +
                "action VARCHAR(100) NOT NULL," +
                "performed_by VARCHAR(100)," +
                "performed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "old_value CLOB," +
                "new_value CLOB," +
                "description CLOB," +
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
                "address CLOB," +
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
                "credited_at TIMESTAMP," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS service_requests (" +
                "request_id INT AUTO_INCREMENT PRIMARY KEY," +
                "user_id VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(30)," +
                "service_code VARCHAR(60) NOT NULL," +
                "service_name VARCHAR(120) NOT NULL," +
                "request_details CLOB," +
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
                "metadata CLOB," +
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
                "query_text CLOB NOT NULL," +
                "status VARCHAR(20) DEFAULT 'OPEN'," +
                "resolution_text CLOB," +
                "requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "resolved_at TIMESTAMP," +
                "resolved_by VARCHAR(50)," +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ")");

            // Backward-compatible migration for already existing local databases.
            stmt.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS uploaded_document_id INT");
            stmt.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS uploaded_document_name VARCHAR(255)");
            stmt.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS uploaded_document_uploaded_at TIMESTAMP");
            stmt.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS aadhaar_number VARCHAR(20)");
            stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_users_aadhaar_number ON users(aadhaar_number)");
            stmt.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS upi_id VARCHAR(50) UNIQUE");

            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS account_number VARCHAR(30)");
            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS admin_remarks VARCHAR(500)");
            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS processed_at TIMESTAMP");
            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS processed_by VARCHAR(50)");
            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS credited_at TIMESTAMP");
            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS interest_rate DECIMAL(5,2)");
            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS loan_document_id INT");
            stmt.execute("ALTER TABLE loan_applications ADD COLUMN IF NOT EXISTS loan_document_name VARCHAR(255)");

            stmt.execute("ALTER TABLE service_requests ADD COLUMN IF NOT EXISTS account_number VARCHAR(30)");
            stmt.execute("ALTER TABLE service_requests ADD COLUMN IF NOT EXISTS request_details CLOB");
            stmt.execute("ALTER TABLE service_requests ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'PENDING'");
            stmt.execute("ALTER TABLE service_requests ADD COLUMN IF NOT EXISTS admin_remarks VARCHAR(500)");
            stmt.execute("ALTER TABLE service_requests ADD COLUMN IF NOT EXISTS processed_at TIMESTAMP");
            stmt.execute("ALTER TABLE service_requests ADD COLUMN IF NOT EXISTS processed_by VARCHAR(50)");

            stmt.execute("ALTER TABLE active_services ADD COLUMN IF NOT EXISTS account_number VARCHAR(30)");
            stmt.execute("ALTER TABLE active_services ADD COLUMN IF NOT EXISTS metadata CLOB");
            stmt.execute("ALTER TABLE active_services ADD COLUMN IF NOT EXISTS activated_at TIMESTAMP");
            stmt.execute("ALTER TABLE active_services ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'ACTIVE'");

            stmt.execute("ALTER TABLE rd_accounts ADD COLUMN IF NOT EXISTS estimated_maturity DECIMAL(18,2)");
            stmt.execute("ALTER TABLE rd_accounts ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'ACTIVE'");

            stmt.execute("ALTER TABLE fd_accounts ADD COLUMN IF NOT EXISTS estimated_maturity DECIMAL(18,2)");
            stmt.execute("ALTER TABLE fd_accounts ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'ACTIVE'");

            stmt.execute("ALTER TABLE demat_accounts ADD COLUMN IF NOT EXISTS broker_name VARCHAR(120) DEFAULT 'Bank Securities'");
            stmt.execute("ALTER TABLE demat_accounts ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'ACTIVE'");

            stmt.execute("ALTER TABLE demat_trades ADD COLUMN IF NOT EXISTS account_number VARCHAR(30)");
            stmt.execute("ALTER TABLE demat_trades ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'SUCCESS'");
            stmt.execute("ALTER TABLE demat_trades ADD COLUMN IF NOT EXISTS created_at TIMESTAMP");

            stmt.execute("ALTER TABLE lockers ADD COLUMN IF NOT EXISTS locker_type VARCHAR(20) DEFAULT 'SMALL'");
            stmt.execute("ALTER TABLE lockers ADD COLUMN IF NOT EXISTS annual_fee DECIMAL(18,2) DEFAULT 1500.00");
            stmt.execute("ALTER TABLE lockers ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'ACTIVE'");
            stmt.execute("ALTER TABLE lockers ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP");
            stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_lockers_user_id_unique ON lockers(user_id)");

            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS transaction_no VARCHAR(40)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS from_user_id VARCHAR(50)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS from_account_number VARCHAR(30)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS to_user_id VARCHAR(50)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS to_account_number VARCHAR(30)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS channel VARCHAR(30)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS reference_value VARCHAR(100)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS amount DECIMAL(18,2)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS remarks VARCHAR(500)");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'SUCCESS'");
            stmt.execute("ALTER TABLE account_transactions ADD COLUMN IF NOT EXISTS created_at TIMESTAMP");
            stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_account_transactions_no ON account_transactions(transaction_no)");

            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS account_number VARCHAR(30)");
            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS subject VARCHAR(200)");
            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS query_text CLOB");
            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'OPEN'");
            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS resolution_text CLOB");
            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS requested_at TIMESTAMP");
            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMP");
            stmt.execute("ALTER TABLE customer_queries ADD COLUMN IF NOT EXISTS resolved_by VARCHAR(50)");

            // Aadhaar Master Database (simulated government database for academic project)
            stmt.execute("CREATE TABLE IF NOT EXISTS aadhaar_master (" +
                "aadhaar_number VARCHAR(12) PRIMARY KEY," +
                "full_name VARCHAR(255) NOT NULL," +
                "dob VARCHAR(20) NOT NULL," +
                "gender VARCHAR(10) NOT NULL," +
                "address VARCHAR(500) NOT NULL," +
                "pincode VARCHAR(10)," +
                "mobile VARCHAR(15)," +
                "email VARCHAR(150)," +
                "photo BLOB," +
                "face_embedding CLOB," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")");

            stmt.execute("ALTER TABLE aadhaar_master ADD COLUMN IF NOT EXISTS pincode VARCHAR(10)");

            // Always seed/sync the aadhaar_master table with sample records
            seedAadhaarMaster(conn);
            seedDefaultUsers(conn);
        }

        schemaInitialized = true;
    }

    /**
     * Seeds default test customer user (User ID: 1, Password: 1).
     */
    private static void seedDefaultUsers(Connection conn) throws SQLException {
        String mergeSql = "MERGE INTO users (user_id, password, first_name, last_name, aadhaar_number, email, phone, date_of_birth, gender, address, pincode, account_number, balance, upi_id) " +
            "KEY (user_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(mergeSql)) {
            ps.setString(1, "1");
            ps.setString(2, "1");
            ps.setString(3, "Sanjay");
            ps.setString(4, "B A");
            ps.setString(5, "228837233949");
            ps.setString(6, "sanjay.ba@gmail.com");
            ps.setString(7, "9900413856");
            ps.setString(8, "01/05/2008");
            ps.setString(9, "Male");
            ps.setString(10, "S/O Akkalappa, Budibetta Post, Tumkur, Karnataka");
            ps.setString(11, "572141");
            ps.setString(12, "ACC10001");
            ps.setBigDecimal(13, new java.math.BigDecimal("25000.00"));
            ps.setString(14, "1@bank");
            ps.executeUpdate();
        }
    }

    /**
     * Seeds the aadhaar_master table with sample records for testing.
     * Uses MERGE to avoid duplicate inserts on application restart.
     */
    private static void seedAadhaarMaster(Connection conn) throws SQLException {
        String mergeSql = "MERGE INTO aadhaar_master (aadhaar_number, full_name, dob, gender, address, pincode, mobile, email) " +
            "KEY (aadhaar_number) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(mergeSql)) {
            // Record 1
            ps.setString(1, "234567890123");
            ps.setString(2, "Rahul Kumar Sharma");
            ps.setString(3, "15/06/1995");
            ps.setString(4, "Male");
            ps.setString(5, "42 MG Road, Koramangala, Bangalore, Karnataka");
            ps.setString(6, "560034");
            ps.setString(7, "9876543210");
            ps.setString(8, "rahul.sharma@email.com");
            ps.addBatch();

            // Record 2
            ps.setString(1, "345678901234");
            ps.setString(2, "Priya Anand Reddy");
            ps.setString(3, "22/03/1998");
            ps.setString(4, "Female");
            ps.setString(5, "15 Jubilee Hills, Road No 10, Hyderabad, Telangana");
            ps.setString(6, "500033");
            ps.setString(7, "9123456789");
            ps.setString(8, "priya.reddy@email.com");
            ps.addBatch();

            // Record 3
            ps.setString(1, "456789012345");
            ps.setString(2, "Arun Venkatesh Iyer");
            ps.setString(3, "08/11/1992");
            ps.setString(4, "Male");
            ps.setString(5, "28 Anna Nagar, 3rd Street, Chennai, Tamil Nadu");
            ps.setString(6, "600040");
            ps.setString(7, "9988776655");
            ps.setString(8, "arun.iyer@email.com");
            ps.addBatch();

            // Record 4
            ps.setString(1, "567890123456");
            ps.setString(2, "Sneha Mohan Pillai");
            ps.setString(3, "30/01/2000");
            ps.setString(4, "Female");
            ps.setString(5, "7 Marine Drive, Ernakulam, Kochi, Kerala");
            ps.setString(6, "682011");
            ps.setString(7, "9001122334");
            ps.setString(8, "sneha.pillai@email.com");
            ps.addBatch();

            // Record 5
            ps.setString(1, "678901234567");
            ps.setString(2, "Vikram Singh Rathore");
            ps.setString(3, "14/09/1990");
            ps.setString(4, "Male");
            ps.setString(5, "53 Civil Lines, Sector 15, Jaipur, Rajasthan");
            ps.setString(6, "302001");
            ps.setString(7, "9556677889");
            ps.setString(8, "vikram.rathore@email.com");
            ps.addBatch();

            // Record 6 (Sanjay B A - User's test document)
            ps.setString(1, "228837233949");
            ps.setString(2, "Sanjay B A");
            ps.setString(3, "01/05/2008");
            ps.setString(4, "Male");
            ps.setString(5, "S/O Akkalappa, Budibetta Post,Pavagada Talluku, budibetta, DIST: Tumkur, Karnataka - 572141");
            ps.setString(6, "572141");
            ps.setString(7, "9900413856");
            ps.setString(8, "sanjay.ba@gmail.com");
            ps.addBatch();

            ps.executeBatch();
        }
    }
}
