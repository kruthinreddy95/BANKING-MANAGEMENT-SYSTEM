package bank.service;

import bank.util.DatabaseConnection;

import java.io.File;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class LoanService {

    public static class LoanApplication {
        public int loanId;
        public String userId;
        public String accountNumber;
        public String loanType;
        public double loanAmount;
        public int tenureMonths;
        public String purpose;
        public double interestRate;
        public Integer loanDocumentId;
        public String loanDocumentName;
        public String status;
        public String adminRemarks;
        public Timestamp requestedAt;
        public Timestamp processedAt;
        public String processedBy;
        public Timestamp creditedAt;

        public LoanApplication(int loanId, String userId, String accountNumber, String loanType,
                               double loanAmount, int tenureMonths, String purpose, double interestRate,
                               Integer loanDocumentId, String loanDocumentName, String status,
                               String adminRemarks, Timestamp requestedAt, Timestamp processedAt,
                               String processedBy, Timestamp creditedAt) {
            this.loanId = loanId;
            this.userId = userId;
            this.accountNumber = accountNumber;
            this.loanType = loanType;
            this.loanAmount = loanAmount;
            this.tenureMonths = tenureMonths;
            this.purpose = purpose;
            this.interestRate = interestRate;
            this.loanDocumentId = loanDocumentId;
            this.loanDocumentName = loanDocumentName;
            this.status = status;
            this.adminRemarks = adminRemarks;
            this.requestedAt = requestedAt;
            this.processedAt = processedAt;
            this.processedBy = processedBy;
            this.creditedAt = creditedAt;
        }
    }

    public static double getInterestRateForAmount(double loanAmount) {
        if (loanAmount <= 200000) {
            return 9.50;
        }
        if (loanAmount <= 1000000) {
            return 11.25;
        }
        return 12.75;
    }

    public static void submitLoanApplication(String userId, String loanType, double loanAmount,
                                             int tenureMonths, String purpose, File requiredDocument) throws Exception {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID is required.");
        }
        if (loanType == null || loanType.trim().isEmpty()) {
            throw new IllegalArgumentException("Loan type is required.");
        }
        if (loanAmount <= 0) {
            throw new IllegalArgumentException("Loan amount must be greater than zero.");
        }
        if (tenureMonths <= 0) {
            throw new IllegalArgumentException("Loan tenure must be greater than zero.");
        }
        if (requiredDocument == null || !requiredDocument.exists()) {
            throw new IllegalArgumentException("Required loan document must be uploaded.");
        }

        String accountNumber = null;
        String userEmail = null;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement accountStmt = conn.prepareStatement(
                 "SELECT account_number, email FROM users WHERE user_id = ?")) {
            accountStmt.setString(1, userId);
            try (ResultSet rs = accountStmt.executeQuery()) {
                if (rs.next()) {
                    accountNumber = rs.getString("account_number");
                    userEmail = rs.getString("email");
                }
            }
        }

        DocumentService.DocumentInfo loanDoc = DocumentService.saveDocument(userId, "LOAN", requiredDocument);
        double interestRate = getInterestRateForAmount(loanAmount);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "INSERT INTO loan_applications (user_id, account_number, loan_type, loan_amount, tenure_months, purpose, interest_rate, loan_document_id, loan_document_name, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')")) {
            stmt.setString(1, userId);
            stmt.setString(2, accountNumber);
            stmt.setString(3, loanType);
            stmt.setDouble(4, loanAmount);
            stmt.setInt(5, tenureMonths);
            stmt.setString(6, purpose);
            stmt.setDouble(7, interestRate);
            stmt.setInt(8, loanDoc.documentId);
            stmt.setString(9, loanDoc.fileName);
            stmt.executeUpdate();
        }

        TransactionService.recordSystemTransactionEvent(
            userId,
            accountNumber,
            "LOAN_APPLICATION",
            loanType,
            String.format("Loan application submitted. Amount: %.2f, Tenure: %d months, Interest: %.2f%%", loanAmount, tenureMonths, interestRate),
            "SUCCESS"
        );

        try {
            if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                EmailService.sendTransactionEmailAsync(
                    userEmail.trim(),
                    "Loan Application Submitted",
                    "Dear Customer,\n\nYour loan application has been submitted successfully.\n"
                        + "Loan Type: " + loanType + "\n"
                        + "Amount: " + String.format("%.2f", loanAmount) + "\n"
                        + "Tenure: " + tenureMonths + " months\n"
                        + "Interest Rate: " + String.format("%.2f", interestRate) + "%\n"
                        + "Status: PENDING\n\n"
                        + "Bank will review your application and update the status.\n\nRegards,\nBank"
                );
            }
        } catch (Exception ignored) {
            // Do not fail submission if email notification fails.
        }
    }

    public static void submitLoanApplicationWithDoc(String userId, String loanType, double loanAmount,
                                                    int tenureMonths, String purpose, String fileName, byte[] docBytes) throws Exception {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID is required.");
        }
        if (loanType == null || loanType.trim().isEmpty()) {
            throw new IllegalArgumentException("Loan type is required.");
        }
        if (loanAmount <= 0) {
            throw new IllegalArgumentException("Loan amount must be greater than zero.");
        }
        if (tenureMonths <= 0) {
            throw new IllegalArgumentException("Loan tenure must be greater than zero.");
        }
        if (docBytes == null || docBytes.length == 0) {
            throw new IllegalArgumentException("Required loan document must be uploaded.");
        }

        String accountNumber = null;
        String userEmail = null;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement accountStmt = conn.prepareStatement(
                 "SELECT account_number, email FROM users WHERE user_id = ?")) {
            accountStmt.setString(1, userId);
            try (ResultSet rs = accountStmt.executeQuery()) {
                if (rs.next()) {
                    accountNumber = rs.getString("account_number");
                    userEmail = rs.getString("email");
                }
            }
        }

        DocumentService.DocumentInfo loanDoc = DocumentService.saveDocumentBytes(userId, "LOAN", fileName, docBytes, null);
        double interestRate = getInterestRateForAmount(loanAmount);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "INSERT INTO loan_applications (user_id, account_number, loan_type, loan_amount, tenure_months, purpose, interest_rate, loan_document_id, loan_document_name, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')")) {
            stmt.setString(1, userId);
            stmt.setString(2, accountNumber);
            stmt.setString(3, loanType);
            stmt.setDouble(4, loanAmount);
            stmt.setInt(5, tenureMonths);
            stmt.setString(6, purpose);
            stmt.setDouble(7, interestRate);
            stmt.setInt(8, loanDoc.documentId);
            stmt.setString(9, loanDoc.fileName);
            stmt.executeUpdate();
        }

        TransactionService.recordSystemTransactionEvent(
            userId,
            accountNumber,
            "LOAN_APPLICATION",
            loanType,
            String.format("Loan application submitted with doc '%s'. Amount: %.2f, Tenure: %d months, Interest: %.2f%%", loanDoc.fileName, loanAmount, tenureMonths, interestRate),
            "SUCCESS"
        );

        try {
            if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                EmailService.sendTransactionEmailAsync(
                    userEmail.trim(),
                    "Loan Application Submitted",
                    "Dear Customer,\n\nYour loan application has been submitted successfully.\n"
                        + "Loan Type: " + loanType + "\n"
                        + "Amount: ₹" + String.format("%.2f", loanAmount) + "\n"
                        + "Tenure: " + tenureMonths + " months\n"
                        + "Interest Rate: " + String.format("%.2f", interestRate) + "%\n"
                        + "Document Attached: " + loanDoc.fileName + "\n"
                        + "Status: PENDING\n\n"
                        + "SOUND Bank will review your application and update the status.\n\nRegards,\nSOUND Banking"
                );
            }
        } catch (Exception ignored) {
            // Do not fail submission if email notification fails.
        }
    }

    public static List<LoanApplication> getLoanHistoryForUser(String userId) throws SQLException {
        List<LoanApplication> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT loan_id, user_id, account_number, loan_type, loan_amount, tenure_months, purpose, interest_rate, loan_document_id, loan_document_name, status, admin_remarks, " +
                     "requested_at, processed_at, processed_by, credited_at " +
                     "FROM loan_applications WHERE user_id = ? ORDER BY requested_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLoan(rs));
                }
            }
        }
        return list;
    }

    public static List<LoanApplication> getAllLoanApplications() throws SQLException {
        List<LoanApplication> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT loan_id, user_id, account_number, loan_type, loan_amount, tenure_months, purpose, interest_rate, loan_document_id, loan_document_name, status, admin_remarks, " +
                     "requested_at, processed_at, processed_by, credited_at " +
                     "FROM loan_applications ORDER BY requested_at DESC");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapLoan(rs));
            }
        }
        return list;
    }

    public static void approveLoan(int loanId, String adminId, String remarks) throws SQLException {
        processLoan(loanId, adminId, remarks, true);
    }

    public static void rejectLoan(int loanId, String adminId, String remarks) throws SQLException {
        processLoan(loanId, adminId, remarks, false);
    }

    public static void requestMoreDocumentsForLoan(int loanId, String adminId, String remarks) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(
                "UPDATE loan_applications SET status = 'MORE_INFO_REQUIRED', admin_remarks = ?, processed_at = CURRENT_TIMESTAMP, processed_by = ? WHERE loan_id = ? AND status IN ('PENDING', 'MORE_INFO_REQUIRED')")) {
                stmt.setString(1, remarks == null || remarks.trim().isEmpty() ? "Additional supporting documents requested by the lending team." : remarks.trim());
                stmt.setString(2, adminId);
                stmt.setInt(3, loanId);
                int updated = stmt.executeUpdate();
                if (updated == 0) {
                    throw new SQLException("Loan application could not be moved to more-info state.");
                }
            }
        }
    }

    private static void processLoan(int loanId, String adminId, String remarks, boolean approve) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String userId;
                String accountNumber;
                String userEmail = null;
                double loanAmount;
                String status;
                String loanType;
                int tenureMonths;
                double interestRate;

                try (PreparedStatement findStmt = conn.prepareStatement(
                    "SELECT user_id, account_number, loan_type, loan_amount, tenure_months, interest_rate, status FROM loan_applications WHERE loan_id = ? FOR UPDATE")) {
                    findStmt.setInt(1, loanId);
                    try (ResultSet rs = findStmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Loan application not found.");
                        }
                        userId = rs.getString("user_id");
                        accountNumber = rs.getString("account_number");
                        loanType = rs.getString("loan_type");
                        loanAmount = rs.getDouble("loan_amount");
                        tenureMonths = rs.getInt("tenure_months");
                        interestRate = rs.getDouble("interest_rate");
                        status = rs.getString("status");
                    }
                }

                double currentBalance = 0;
                try (PreparedStatement userStmt = conn.prepareStatement(
                    "SELECT email, balance FROM users WHERE user_id = ?")) {
                    userStmt.setString(1, userId);
                    try (ResultSet rs = userStmt.executeQuery()) {
                        if (rs.next()) {
                            userEmail = rs.getString("email");
                            currentBalance = rs.getDouble("balance");
                        }
                    }
                }

                if (!"PENDING".equalsIgnoreCase(status) && !"MORE_INFO_REQUIRED".equalsIgnoreCase(status)) {
                    throw new IllegalStateException("Loan is already processed. Current status: " + status);
                }

                double updatedBalance = currentBalance;
                if (approve) {
                    updatedBalance = currentBalance + loanAmount;
                    try (PreparedStatement creditStmt = conn.prepareStatement(
                        "UPDATE users SET balance = balance + ? WHERE user_id = ?")) {
                        creditStmt.setDouble(1, loanAmount);
                        creditStmt.setString(2, userId);
                        int updated = creditStmt.executeUpdate();
                        if (updated == 0) {
                            throw new SQLException("Unable to credit amount. User account not found.");
                        }
                    }
                }

                String statusToSet = approve ? "APPROVED" : "REJECTED";
                String updateSql = approve
                    ? "UPDATE loan_applications SET status = ?, admin_remarks = ?, processed_at = CURRENT_TIMESTAMP, processed_by = ?, credited_at = CURRENT_TIMESTAMP WHERE loan_id = ? AND status = 'PENDING'"
                    : "UPDATE loan_applications SET status = ?, admin_remarks = ?, processed_at = CURRENT_TIMESTAMP, processed_by = ?, credited_at = NULL WHERE loan_id = ? AND status = 'PENDING'";

                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setString(1, statusToSet);
                    updateStmt.setString(2, remarks);
                    updateStmt.setString(3, adminId);
                    updateStmt.setInt(4, loanId);
                    int updated = updateStmt.executeUpdate();
                    if (updated == 0) {
                        throw new SQLException("Loan status update failed. The application may have been processed by another admin.");
                    }
                }

                TransactionService.recordSystemTransactionEvent(
                    userId,
                    accountNumber,
                    "LOAN_" + statusToSet,
                    loanType,
                    String.format("Loan %s. Amount: %.2f, Tenure: %d months, Interest: %.2f%%, Remarks: %s",
                        statusToSet,
                        loanAmount,
                        tenureMonths,
                        interestRate,
                        remarks == null || remarks.trim().isEmpty() ? "N/A" : remarks.trim()),
                    "SUCCESS"
                );

                conn.commit();

                try {
                    if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                        if (approve) {
                            EmailService.sendLoanApprovalEmailAsync(
                                userEmail.trim(),
                                userId,
                                accountNumber,
                                loanType,
                                loanAmount,
                                tenureMonths,
                                interestRate,
                                updatedBalance
                            );
                        } else {
                            EmailService.sendLoanRejectionEmailAsync(
                                userEmail.trim(),
                                userId,
                                accountNumber,
                                loanType,
                                loanAmount,
                                remarks == null || remarks.trim().isEmpty() ? "N/A" : remarks.trim()
                            );
                        }
                    }
                } catch (Exception ignored) {
                    // Do not rollback decision when email fails.
                }
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private static LoanApplication mapLoan(ResultSet rs) throws SQLException {
        return new LoanApplication(
            rs.getInt("loan_id"),
            rs.getString("user_id"),
            rs.getString("account_number"),
            rs.getString("loan_type"),
            rs.getDouble("loan_amount"),
            rs.getInt("tenure_months"),
            rs.getString("purpose"),
            rs.getDouble("interest_rate"),
            (Integer) rs.getObject("loan_document_id"),
            rs.getString("loan_document_name"),
            rs.getString("status"),
            rs.getString("admin_remarks"),
            rs.getTimestamp("requested_at"),
            rs.getTimestamp("processed_at"),
            rs.getString("processed_by"),
            rs.getTimestamp("credited_at")
        );
    }
}
