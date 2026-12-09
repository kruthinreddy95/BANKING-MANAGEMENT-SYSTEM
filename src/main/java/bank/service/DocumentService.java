package bank.service;

import bank.util.DatabaseConnection;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.*;
import java.util.*;

public class DocumentService {

    public static class AdminDocumentInfo {
        public int documentId;
        public String userId;
        public String accountNumber;
        public String userName;
        public String fileName;
        public String mimeType;
        public long fileSize;
        public Timestamp uploadedAt;

        public AdminDocumentInfo(int documentId, String userId, String accountNumber, String userName,
                                 String fileName, String mimeType, long fileSize, Timestamp uploadedAt) {
            this.documentId = documentId;
            this.userId = userId;
            this.accountNumber = accountNumber;
            this.userName = userName;
            this.fileName = fileName;
            this.mimeType = mimeType;
            this.fileSize = fileSize;
            this.uploadedAt = uploadedAt;
        }
    }
    
    public static class DocumentInfo {
        public int documentId;
        public String fileName;
        public String mimeType;
        public long fileSize;
        public Timestamp uploadedAt;
        
        public DocumentInfo(int id, String name, String mime, long size, Timestamp ts) {
            this.documentId = id;
            this.fileName = name;
            this.mimeType = mime;
            this.fileSize = size;
            this.uploadedAt = ts;
        }
    }
    
    /**
     * Store document in database
     */
    public static DocumentInfo saveDocument(String userId, String documentType, File file) 
            throws IOException, SQLException {
        if (file == null || !file.exists()) {
            throw new IllegalArgumentException("File does not exist: " + file);
        }
        
        String mimeType = getMimeType(file);
        long fileSize = file.length();
        
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] fileContent = fis.readAllBytes();
            
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO documents (user_id, document_type, file_name, file_content, file_mime_type, file_size) " +
                     "VALUES (?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                
                stmt.setString(1, userId);
                stmt.setString(2, documentType);
                stmt.setString(3, file.getName());
                stmt.setBytes(4, fileContent);
                stmt.setString(5, mimeType);
                stmt.setLong(6, fileSize);
                
                stmt.executeUpdate();
                try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        int documentId = generatedKeys.getInt(1);
                        logAuditAction(documentId, "UPLOAD", "SYSTEM", "Document uploaded: " + file.getName());
                        return new DocumentInfo(documentId, file.getName(), mimeType, fileSize, new Timestamp(System.currentTimeMillis()));
                    }
                }
            }
            throw new SQLException("Failed to insert document, no ID obtained.");
        }
    }

    /**
     * Store document in database from raw byte array
     */
    public static DocumentInfo saveDocumentBytes(String userId, String documentType, String fileName, byte[] content, String mimeType) 
            throws SQLException {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("File content cannot be empty.");
        }
        if (fileName == null || fileName.trim().isEmpty()) {
            fileName = "loan_document.pdf";
        }
        if (mimeType == null || mimeType.trim().isEmpty()) {
            String lower = fileName.toLowerCase();
            if (lower.endsWith(".pdf")) mimeType = "application/pdf";
            else if (lower.endsWith(".png")) mimeType = "image/png";
            else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) mimeType = "image/jpeg";
            else mimeType = "application/octet-stream";
        }
        long fileSize = content.length;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "INSERT INTO documents (user_id, document_type, file_name, file_content, file_mime_type, file_size) " +
                 "VALUES (?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, userId);
            stmt.setString(2, documentType);
            stmt.setString(3, fileName);
            stmt.setBytes(4, content);
            stmt.setString(5, mimeType);
            stmt.setLong(6, fileSize);
            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    int documentId = generatedKeys.getInt(1);
                    logAuditAction(documentId, "UPLOAD", "SYSTEM", "Document uploaded: " + fileName);
                    return new DocumentInfo(documentId, fileName, mimeType, fileSize, new Timestamp(System.currentTimeMillis()));
                }
            }
        }
        throw new SQLException("Failed to insert document bytes, no ID obtained.");
    }
    
    /**
     * Retrieve document from database
     */
    public static byte[] getDocumentContent(int documentId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT file_content FROM documents WHERE document_id = ?")) {
            stmt.setInt(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getBytes("file_content");
                }
            }
        }
        return null;
    }
    
    /**
     * Get document metadata
     */
    public static DocumentInfo getDocumentInfo(int documentId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT document_id, file_name, file_mime_type, file_size, uploaded_at FROM documents WHERE document_id = ?")) {
            stmt.setInt(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new DocumentInfo(
                        rs.getInt("document_id"),
                        rs.getString("file_name"),
                        rs.getString("file_mime_type"),
                        rs.getLong("file_size"),
                        rs.getTimestamp("uploaded_at")
                    );
                }
            }
        }
        return null;
    }
    
    /**
     * Store extracted Aadhaar data
     */
    public static int saveAadhaarData(int documentId, String aadhaarNumber, String name, 
                                      String dob, String gender, String address, String pincode) 
            throws SQLException {
        String sql = "INSERT INTO aadhaar_data (document_id, aadhaar_number, name, dob, gender, address, pincode) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, documentId);
            stmt.setString(2, aadhaarNumber);
            stmt.setString(3, name);
            stmt.setDate(4, java.sql.Date.valueOf(dob));
            stmt.setString(5, gender);
            stmt.setString(6, address);
            stmt.setString(7, pincode);
            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to insert Aadhaar data, no ID obtained.");
    }
    
    /**
     * Store document metadata with extraction status
     */
    public static int saveDocumentMetadata(int documentId, String extractionStatus, String extractedData, String errorMessage) 
            throws SQLException {
        String sql = "INSERT INTO document_metadata (document_id, extraction_status, extracted_data, extraction_error_message) " +
                     "VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, documentId);
            stmt.setString(2, extractionStatus);
            stmt.setString(3, extractedData);
            stmt.setString(4, errorMessage);
            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to insert document metadata, no ID obtained.");
    }
    
    /**
     * Get all documents for user
     */
    public static List<DocumentInfo> getUserDocuments(String userId) throws SQLException {
        List<DocumentInfo> documents = new ArrayList<>();
        String sql = "SELECT document_id, file_name, file_mime_type, file_size, uploaded_at " +
                     "FROM documents WHERE user_id = ? AND is_active = TRUE ORDER BY uploaded_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    documents.add(new DocumentInfo(
                        rs.getInt("document_id"),
                        rs.getString("file_name"),
                        rs.getString("file_mime_type"),
                        rs.getLong("file_size"),
                        rs.getTimestamp("uploaded_at")
                    ));
                }
            }
        }
        return documents;
    }
    
    /**
     * Link document to account
     */
    public static int linkDocumentToAccount(String accountNumber, int documentId) throws SQLException {
        String sql = "INSERT INTO user_documents (account_number, document_id, document_status) VALUES (?, ?, 'ACTIVE')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, accountNumber);
            stmt.setInt(2, documentId);
            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to link document to account, no ID obtained.");
    }

    /**
     * Assign document ownership to the created user and map it to the user's account.
     */
    public static void attachDocumentToUser(int documentId, String userId, String accountNumber) throws SQLException {
        if (documentId <= 0 || userId == null || userId.trim().isEmpty()) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Move document from temporary owner to the real user.
                try (PreparedStatement updateDoc = conn.prepareStatement(
                        "UPDATE documents SET user_id = ? WHERE document_id = ?")) {
                    updateDoc.setString(1, userId);
                    updateDoc.setInt(2, documentId);
                    updateDoc.executeUpdate();
                }

                String fileName = null;
                try (PreparedStatement findDoc = conn.prepareStatement(
                        "SELECT file_name FROM documents WHERE document_id = ?")) {
                    findDoc.setInt(1, documentId);
                    try (ResultSet rs = findDoc.executeQuery()) {
                        if (rs.next()) {
                            fileName = rs.getString("file_name");
                        }
                    }
                }

                // Store a direct document reference on the user row.
                try (PreparedStatement updateUser = conn.prepareStatement(
                        "UPDATE users SET uploaded_document_id = ?, uploaded_document_name = ?, uploaded_document_uploaded_at = CURRENT_TIMESTAMP WHERE user_id = ?")) {
                    updateUser.setInt(1, documentId);
                    updateUser.setString(2, fileName);
                    updateUser.setString(3, userId);
                    updateUser.executeUpdate();
                }

                // Link document to account for history/search. Ignore duplicate mappings.
                if (accountNumber != null && !accountNumber.trim().isEmpty()) {
                    try (PreparedStatement link = conn.prepareStatement(
                            "INSERT INTO user_documents (account_number, document_id, document_status) VALUES (?, ?, 'ACTIVE') ON DUPLICATE KEY UPDATE document_status = 'ACTIVE'")) {
                        link.setString(1, accountNumber);
                        link.setInt(2, documentId);
                        link.executeUpdate();
                    }
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * List all uploaded user documents for admin portal.
     */
    public static List<AdminDocumentInfo> getAllDocumentsForAdmin() throws SQLException {
        List<AdminDocumentInfo> documents = new ArrayList<>();
        String sql = "SELECT d.document_id, d.user_id, ud.account_number, " +
                     "COALESCE(TRIM(CONCAT(COALESCE(u.first_name, ''), ' ', COALESCE(u.last_name, ''))), d.user_id, 'N/A') AS user_name, " +
                     "d.file_name, d.file_mime_type, d.file_size, d.uploaded_at " +
                     "FROM documents d " +
                     "LEFT JOIN users u ON u.user_id = d.user_id " +
                     "LEFT JOIN user_documents ud ON ud.document_id = d.document_id " +
                     "WHERE d.is_active = TRUE " +
                     "ORDER BY d.uploaded_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                documents.add(new AdminDocumentInfo(
                    rs.getInt("document_id"),
                    rs.getString("user_id"),
                    rs.getString("account_number"),
                    rs.getString("user_name"),
                    rs.getString("file_name"),
                    rs.getString("file_mime_type"),
                    rs.getLong("file_size"),
                    rs.getTimestamp("uploaded_at")
                ));
            }
        }
        return documents;
    }
    
    /**
     * Get Aadhaar data for document
     */
    public static Map<String, String> getAadhaarData(int documentId) throws SQLException {
        Map<String, String> data = new HashMap<>();
        String sql = "SELECT aadhaar_number, name, dob, gender, address, pincode FROM aadhaar_data WHERE document_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    data.put("aadhaarNumber", rs.getString("aadhaar_number"));
                    data.put("name", rs.getString("name"));
                    data.put("dob", rs.getString("dob"));
                    data.put("gender", rs.getString("gender"));
                    data.put("address", rs.getString("address"));
                    data.put("pincode", rs.getString("pincode"));
                }
            }
        }
        return data;
    }
    
    /**
     * Log audit action
     */
    public static void logAuditAction(int documentId, String action, String performedBy, String description) 
            throws SQLException {
        String sql = "INSERT INTO document_audit (document_id, action, performed_by, old_value, new_value, description) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, documentId);
            stmt.setString(2, action);
            stmt.setString(3, performedBy);
            stmt.setString(4, null);
            stmt.setString(5, null);
            stmt.setString(6, description);
            stmt.executeUpdate();
        }
    }
    
    /**
     * Get audit trail
     */
    public static List<Map<String, String>> getAuditTrail(int documentId) throws SQLException {
        List<Map<String, String>> auditLog = new ArrayList<>();
        String sql = "SELECT action, performed_by, performed_at, description FROM document_audit " +
                     "WHERE document_id = ? ORDER BY performed_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, String> entry = new HashMap<>();
                    entry.put("action", rs.getString("action"));
                    entry.put("performedBy", rs.getString("performed_by"));
                    entry.put("performedAt", rs.getTimestamp("performed_at").toString());
                    entry.put("description", rs.getString("description"));
                    auditLog.add(entry);
                }
            }
        }
        return auditLog;
    }
    
    /**
     * Determine MIME type from file
     */
    private static String getMimeType(File file) {
        String name = file.getName().toLowerCase();
        if (name.endsWith(".pdf")) return "application/pdf";
        if (name.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (name.endsWith(".doc")) return "application/msword";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".bmp")) return "image/bmp";
        if (name.endsWith(".xml")) return "application/xml";
        return "application/octet-stream";
    }
}
