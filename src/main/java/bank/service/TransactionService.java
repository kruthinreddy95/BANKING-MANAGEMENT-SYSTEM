package bank.service;

import bank.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class TransactionService {

    private static final Random RANDOM = new Random();

    public static class TransactionRecord {
        public int transactionId;
        public String transactionNo;
        public String fromUserId;
        public String fromAccountNumber;
        public String toUserId;
        public String toAccountNumber;
        public String channel;
        public String referenceValue;
        public double amount;
        public String remarks;
        public String status;
        public Timestamp createdAt;

        public TransactionRecord(int transactionId, String transactionNo, String fromUserId, String fromAccountNumber,
                                 String toUserId, String toAccountNumber, String channel, String referenceValue,
                                 double amount, String remarks, String status, Timestamp createdAt) {
            this.transactionId = transactionId;
            this.transactionNo = transactionNo;
            this.fromUserId = fromUserId;
            this.fromAccountNumber = fromAccountNumber;
            this.toUserId = toUserId;
            this.toAccountNumber = toAccountNumber;
            this.channel = channel;
            this.referenceValue = referenceValue;
            this.amount = amount;
            this.remarks = remarks;
            this.status = status;
            this.createdAt = createdAt;
        }
    }

    public static String transferBetweenAccounts(String fromUserId, String toAccountNumber, double amount,
                                                 String channel, String referenceValue, String remarks) throws SQLException {
        if (fromUserId == null || fromUserId.trim().isEmpty()) {
            throw new IllegalArgumentException("Sender user is required.");
        }
        if (toAccountNumber == null || toAccountNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Receiver account number is required.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }

        // Fraud Detection Pre-Authorization Screening
        FraudDetectionService.FraudAssessment assessment = FraudDetectionService.evaluateTransaction(
            fromUserId, amount, toAccountNumber, channel
        );
        if (!assessment.allowed) {
            throw new SecurityException("Transaction blocked by Fraud Sentry: " + assessment.riskReason);
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String senderAccount = null;
                double senderBalance = 0;
                String senderEmail = null;

                try (PreparedStatement senderStmt = conn.prepareStatement(
                    "SELECT account_number, balance, email FROM users WHERE user_id = ? FOR UPDATE")) {
                    senderStmt.setString(1, fromUserId);
                    try (ResultSet rs = senderStmt.executeQuery()) {
                        if (rs.next()) {
                            senderAccount = rs.getString("account_number");
                            senderBalance = rs.getDouble("balance");
                            senderEmail = rs.getString("email");
                        }
                    }
                }

                if (senderAccount == null || senderAccount.trim().isEmpty()) {
                    throw new IllegalStateException("Sender account not found.");
                }

                String receiverUserId = null;
                String receiverEmail = null;
                double receiverBalance = 0;
                try (PreparedStatement receiverStmt = conn.prepareStatement(
                    "SELECT user_id, email, balance FROM users WHERE account_number = ? FOR UPDATE")) {
                    receiverStmt.setString(1, toAccountNumber.trim());
                    try (ResultSet rs = receiverStmt.executeQuery()) {
                        if (rs.next()) {
                            receiverUserId = rs.getString("user_id");
                            receiverEmail = rs.getString("email");
                            receiverBalance = rs.getDouble("balance");
                        }
                    }
                }

                if (receiverUserId == null) {
                    throw new IllegalStateException("Receiver account does not exist.");
                }

                if (fromUserId.equals(receiverUserId)) {
                    throw new IllegalStateException("Sender and receiver cannot be the same account.");
                }

                if (senderBalance < amount) {
                    throw new IllegalStateException("Insufficient balance.");
                }

                double senderNewBalance = senderBalance - amount;
                double receiverNewBalance = receiverBalance + amount;

                try (PreparedStatement debitStmt = conn.prepareStatement(
                    "UPDATE users SET balance = balance - ? WHERE user_id = ?")) {
                    debitStmt.setDouble(1, amount);
                    debitStmt.setString(2, fromUserId);
                    debitStmt.executeUpdate();
                }

                try (PreparedStatement creditStmt = conn.prepareStatement(
                    "UPDATE users SET balance = balance + ? WHERE user_id = ?")) {
                    creditStmt.setDouble(1, amount);
                    creditStmt.setString(2, receiverUserId);
                    creditStmt.executeUpdate();
                }

                String transactionNo = generateTransactionNo();
                try (PreparedStatement txnStmt = conn.prepareStatement(
                    "INSERT INTO account_transactions (transaction_no, from_user_id, from_account_number, to_user_id, to_account_number, channel, reference_value, amount, remarks, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'SUCCESS')")) {
                    txnStmt.setString(1, transactionNo);
                    txnStmt.setString(2, fromUserId);
                    txnStmt.setString(3, senderAccount);
                    txnStmt.setString(4, receiverUserId);
                    txnStmt.setString(5, toAccountNumber.trim());
                    txnStmt.setString(6, channel == null ? "TRANSFER" : channel.toUpperCase(Locale.ROOT));
                    txnStmt.setString(7, referenceValue);
                    txnStmt.setDouble(8, amount);
                    txnStmt.setString(9, remarks);
                    txnStmt.executeUpdate();
                }

                conn.commit();

                sendTransferNotificationEmails(
                    senderEmail,
                    receiverEmail,
                    transactionNo,
                    fromUserId,
                    receiverUserId,
                    senderAccount,
                    toAccountNumber.trim(),
                    amount,
                    channel,
                    remarks,
                    senderNewBalance,
                    receiverNewBalance
                );

                return transactionNo;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public static String transferByUpi(String fromUserId, String beneficiaryUpiId, double amount,
                                       String senderUpiId, String remarks) throws SQLException {
        String normalizedBeneficiaryUpi = normalizeUpiId(beneficiaryUpiId, "Beneficiary UPI ID is required.",
            "Enter a valid beneficiary UPI ID or 10-digit mobile number (example: 9876543210@upi).");

        String normalizedSenderUpi = senderUpiId == null || senderUpiId.trim().isEmpty()
            ? resolveOrCreateUserUpiId(fromUserId)
            : normalizeUpiId(senderUpiId, null,
                "Enter a valid sender UPI ID or 10-digit mobile number (example: 9876543210@upi).");

        String beneficiaryAccount = null;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT account_number FROM users WHERE LOWER(upi_id) = ?")) {
            stmt.setString(1, normalizedBeneficiaryUpi);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    beneficiaryAccount = rs.getString("account_number");
                }
            }
        }

        if (beneficiaryAccount == null || beneficiaryAccount.trim().isEmpty()) {
            throw new IllegalStateException("Beneficiary UPI ID does not exist or is not linked to an account.");
        }

        String reference = normalizedSenderUpi == null
            ? normalizedBeneficiaryUpi
            : normalizedSenderUpi + " -> " + normalizedBeneficiaryUpi;

        return transferBetweenAccounts(
            fromUserId,
            beneficiaryAccount.trim(),
            amount,
            "UPI",
            reference,
            remarks
        );
    }

    public static String resolveOrCreateUserUpiId(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement selectStmt = conn.prepareStatement("SELECT upi_id, phone FROM users WHERE user_id = ?")) {
            selectStmt.setString(1, userId);
            try (ResultSet rs = selectStmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                String upiId = normalizeUpiId(rs.getString("upi_id"), null, null);
                if (upiId != null) {
                    return upiId;
                }

                String phone = rs.getString("phone");
                String generatedUpiId = normalizeUpiId(phone, null, null);
                if (generatedUpiId == null) {
                    return null;
                }

                try (PreparedStatement updateStmt = conn.prepareStatement("UPDATE users SET upi_id = ? WHERE user_id = ?")) {
                    updateStmt.setString(1, generatedUpiId);
                    updateStmt.setString(2, userId);
                    updateStmt.executeUpdate();
                }
                return generatedUpiId;
            }
        } catch (SQLException ex) {
            return null;
        }
    }

    public static List<TransactionRecord> getUserTransactions(String userId) throws SQLException {
        List<TransactionRecord> records = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT transaction_id, transaction_no, from_user_id, from_account_number, to_user_id, to_account_number, channel, reference_value, amount, remarks, status, created_at " +
                     "FROM account_transactions WHERE from_user_id = ? OR to_user_id = ? ORDER BY created_at DESC")) {
            stmt.setString(1, userId);
            stmt.setString(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    records.add(mapTransaction(rs));
                }
            }
        }
        return records;
    }

    public static List<TransactionRecord> getAllTransactions() throws SQLException {
        List<TransactionRecord> records = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT transaction_id, transaction_no, from_user_id, from_account_number, to_user_id, to_account_number, channel, reference_value, amount, remarks, status, created_at " +
                     "FROM account_transactions ORDER BY created_at DESC");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                records.add(mapTransaction(rs));
            }
        }
        return records;
    }

    private static TransactionRecord mapTransaction(ResultSet rs) throws SQLException {
        return new TransactionRecord(
            rs.getInt("transaction_id"),
            rs.getString("transaction_no"),
            rs.getString("from_user_id"),
            rs.getString("from_account_number"),
            rs.getString("to_user_id"),
            rs.getString("to_account_number"),
            rs.getString("channel"),
            rs.getString("reference_value"),
            rs.getDouble("amount"),
            rs.getString("remarks"),
            rs.getString("status"),
            rs.getTimestamp("created_at")
        );
    }

    public static String recordAccountTransaction(Connection conn,
                                           String fromUserId,
                                           String fromAccountNumber,
                                           String toUserId,
                                           String toAccountNumber,
                                           String channel,
                                           String referenceValue,
                                           double amount,
                                           String remarks,
                                           String status) throws SQLException {
        String transactionNo = generateTransactionNo();
        try (PreparedStatement txnStmt = conn.prepareStatement(
            "INSERT INTO account_transactions (transaction_no, from_user_id, from_account_number, to_user_id, to_account_number, channel, reference_value, amount, remarks, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            txnStmt.setString(1, transactionNo);
            txnStmt.setString(2, fromUserId);
            txnStmt.setString(3, fromAccountNumber);
            txnStmt.setString(4, toUserId);
            txnStmt.setString(5, toAccountNumber);
            txnStmt.setString(6, channel == null ? "SYSTEM" : channel.toUpperCase(Locale.ROOT));
            txnStmt.setString(7, referenceValue);
            txnStmt.setDouble(8, amount);
            txnStmt.setString(9, remarks);
            txnStmt.setString(10, status == null ? "SUCCESS" : status);
            txnStmt.executeUpdate();
        }
        return transactionNo;
    }

    static String recordSelfAccountTransaction(Connection conn,
                                               String userId,
                                               String accountNumber,
                                               String channel,
                                               String referenceValue,
                                               double amount,
                                               String remarks,
                                               String status) throws SQLException {
        return recordAccountTransaction(
            conn,
            userId,
            accountNumber,
            userId,
            accountNumber,
            channel,
            referenceValue,
            amount,
            remarks,
            status
        );
    }

    private static String generateTransactionNo() {
        long now = System.currentTimeMillis();
        int randomPart = 1000 + RANDOM.nextInt(9000);
        return "TXN" + now + randomPart;
    }

    private static String normalizeUpiId(String value, String emptyMessage, String invalidMessage) {
        if (value == null || value.trim().isEmpty()) {
            if (emptyMessage != null) {
                throw new IllegalArgumentException(emptyMessage);
            }
            return null;
        }

        String cleaned = value.trim().toLowerCase(Locale.ROOT);
        if (cleaned.matches("\\d{10}")) {
            return cleaned + "@upi";
        }

        if (cleaned.matches("^[a-z0-9._-]+@upi$")) {
            return cleaned;
        }

        if (invalidMessage != null) {
            throw new IllegalArgumentException(invalidMessage);
        }
        return null;
    }

    public static void recordSystemTransactionEvent(String userId, String accountNumber, String channel,
                                                    String referenceValue, String remarks, String status) throws SQLException {
        if (userId == null || userId.trim().isEmpty()) {
            return;
        }

        String acct = accountNumber == null || accountNumber.trim().isEmpty() ? "NA" : accountNumber.trim();
        String txnNo = generateTransactionNo();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "INSERT INTO account_transactions (transaction_no, from_user_id, from_account_number, to_user_id, to_account_number, channel, reference_value, amount, remarks, status) " +
                 "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            stmt.setString(1, txnNo);
            stmt.setString(2, userId);
            stmt.setString(3, acct);
            stmt.setString(4, userId);
            stmt.setString(5, acct);
            stmt.setString(6, channel == null ? "SYSTEM" : channel.toUpperCase(Locale.ROOT));
            stmt.setString(7, referenceValue);
            stmt.setDouble(8, 0.0);
            stmt.setString(9, remarks);
            stmt.setString(10, status == null ? "SUCCESS" : status);
            stmt.executeUpdate();
        }
    }

    private static void sendTransferNotificationEmails(String senderEmail, String receiverEmail,
                                                       String transactionNo, String fromUserId, String toUserId,
                                                       String fromAccount, String toAccount,
                                                       double amount, String channel, String remarks,
                                                       double senderNewBalance, double receiverNewBalance) {
        String normalizedChannel = channel == null ? "TRANSFER" : channel.toUpperCase(Locale.ROOT);
        String debitRemarks = "Transfer to Account " + toAccount + (remarks == null || remarks.trim().isEmpty() ? "" : (" (" + remarks.trim() + ")"));
        String creditRemarks = "Transfer from Account " + fromAccount + (remarks == null || remarks.trim().isEmpty() ? "" : (" (" + remarks.trim() + ")"));

        if (senderEmail != null && !senderEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(senderEmail.trim())) {
            EmailService.sendDebitAlertEmailAsync(
                senderEmail.trim(),
                fromUserId,
                fromAccount,
                amount,
                senderNewBalance,
                normalizedChannel,
                debitRemarks
            );
        }

        if (receiverEmail != null && !receiverEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(receiverEmail.trim())) {
            EmailService.sendCreditAlertEmailAsync(
                receiverEmail.trim(),
                toUserId,
                toAccount,
                amount,
                receiverNewBalance,
                normalizedChannel,
                creditRemarks
            );
        }
    }
}
