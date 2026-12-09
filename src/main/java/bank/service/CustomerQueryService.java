package bank.service;

import bank.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class CustomerQueryService {

    private CustomerQueryService() {
    }

    public static class CustomerQuery {
        public int queryId;
        public String userId;
        public String accountNumber;
        public String subject;
        public String queryText;
        public String status;
        public String resolutionText;
        public Timestamp requestedAt;
        public Timestamp resolvedAt;
        public String resolvedBy;

        public CustomerQuery(int queryId, String userId, String accountNumber, String subject,
                             String queryText, String status, String resolutionText,
                             Timestamp requestedAt, Timestamp resolvedAt, String resolvedBy) {
            this.queryId = queryId;
            this.userId = userId;
            this.accountNumber = accountNumber;
            this.subject = subject;
            this.queryText = queryText;
            this.status = status;
            this.resolutionText = resolutionText;
            this.requestedAt = requestedAt;
            this.resolvedAt = resolvedAt;
            this.resolvedBy = resolvedBy;
        }
    }

    public static void submitQuery(String userId, String subject, String queryText) throws SQLException {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID is required.");
        }
        if (subject == null || subject.trim().isEmpty()) {
            throw new IllegalArgumentException("Query subject is required.");
        }
        if (queryText == null || queryText.trim().isEmpty()) {
            throw new IllegalArgumentException("Query details are required.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String accountNumber = null;
            String userEmail = null;
            try (PreparedStatement userStmt = conn.prepareStatement("SELECT account_number, email FROM users WHERE user_id = ?")) {
                userStmt.setString(1, userId);
                try (ResultSet rs = userStmt.executeQuery()) {
                    if (rs.next()) {
                        accountNumber = rs.getString("account_number");
                        userEmail = rs.getString("email");
                    }
                }
            }

            if (accountNumber == null || accountNumber.trim().isEmpty()) {
                throw new IllegalStateException("Account number not found for the logged in user.");
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(
                "INSERT INTO customer_queries (user_id, account_number, subject, query_text, status) VALUES (?, ?, ?, ?, 'OPEN')")) {
                insertStmt.setString(1, userId);
                insertStmt.setString(2, accountNumber);
                insertStmt.setString(3, subject.trim());
                insertStmt.setString(4, queryText.trim());
                insertStmt.executeUpdate();
            }

            if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                String body = "Dear Customer,\n\n"
                    + "Your customer support query has been submitted successfully.\n\n"
                    + "User ID: " + userId + "\n"
                    + "Account Number: " + accountNumber + "\n"
                    + "Subject: " + subject.trim() + "\n"
                    + "Query Details: " + queryText.trim() + "\n"
                    + "Status: OPEN\n\n"
                    + "Our support team will review your query and respond shortly.\n\n"
                    + "Regards,\n"
                    + "Bank Support";
                EmailService.sendTransactionEmailAsync(userEmail.trim(), "Support Query Received - " + subject.trim(), body);
            }
        }
    }

    public static List<CustomerQuery> getQueriesByUser(String userId) throws SQLException {
        List<CustomerQuery> queries = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT query_id, user_id, account_number, subject, query_text, status, resolution_text, requested_at, resolved_at, resolved_by " +
                     "FROM customer_queries WHERE user_id = ? ORDER BY requested_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    queries.add(mapQuery(rs));
                }
            }
        }
        return queries;
    }

    public static List<CustomerQuery> getAllQueries() throws SQLException {
        List<CustomerQuery> queries = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT query_id, user_id, account_number, subject, query_text, status, resolution_text, requested_at, resolved_at, resolved_by " +
                     "FROM customer_queries ORDER BY requested_at DESC");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                queries.add(mapQuery(rs));
            }
        }
        return queries;
    }

    public static void resolveQuery(int queryId, String adminId, String resolutionText) throws SQLException {
        if (resolutionText == null || resolutionText.trim().isEmpty()) {
            throw new IllegalArgumentException("Resolution details are required.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String userId = null;
                String accountNumber = null;
                String subject = null;
                String email = null;
                String status = null;

                try (PreparedStatement lockStmt = conn.prepareStatement(
                    "SELECT q.user_id, q.account_number, q.subject, q.status, u.email " +
                        "FROM customer_queries q LEFT JOIN users u ON q.user_id = u.user_id WHERE q.query_id = ? FOR UPDATE")) {
                    lockStmt.setInt(1, queryId);
                    try (ResultSet rs = lockStmt.executeQuery()) {
                        if (rs.next()) {
                            userId = rs.getString("user_id");
                            accountNumber = rs.getString("account_number");
                            subject = rs.getString("subject");
                            status = rs.getString("status");
                            email = rs.getString("email");
                        }
                    }
                }

                if (userId == null) {
                    throw new SQLException("Customer query not found.");
                }
                if (!"OPEN".equalsIgnoreCase(status)) {
                    throw new IllegalStateException("Only OPEN queries can be resolved. Current status: " + status);
                }

                try (PreparedStatement updateStmt = conn.prepareStatement(
                    "UPDATE customer_queries SET status = 'RESOLVED', resolution_text = ?, resolved_at = CURRENT_TIMESTAMP, resolved_by = ? WHERE query_id = ? AND status = 'OPEN'")) {
                    updateStmt.setString(1, resolutionText.trim());
                    updateStmt.setString(2, adminId == null || adminId.trim().isEmpty() ? "admin" : adminId.trim());
                    updateStmt.setInt(3, queryId);
                    int updated = updateStmt.executeUpdate();
                    if (updated == 0) {
                        throw new SQLException("Unable to resolve query. It may already be updated by another admin.");
                    }
                }

                conn.commit();

                try {
                    if (email != null && !email.trim().isEmpty() && !"N/A".equalsIgnoreCase(email.trim())) {
                        String body = "Dear Customer,\n\n"
                            + "Your support query has been resolved by our admin team.\n\n"
                            + "Query ID: " + queryId + "\n"
                            + "User ID: " + userId + "\n"
                            + "Account Number: " + (accountNumber == null ? "N/A" : accountNumber) + "\n"
                            + "Subject: " + (subject == null ? "N/A" : subject) + "\n\n"
                            + "Resolution:\n" + resolutionText.trim() + "\n\n"
                            + "Regards,\nBank Support";
                        EmailService.sendTransactionEmailAsync(
                            email.trim(),
                            "Query Resolved - " + (subject == null ? ("Query #" + queryId) : subject),
                            body
                        );
                    }
                } catch (Exception ignored) {
                    // Resolution must not fail when email sending fails.
                }
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private static CustomerQuery mapQuery(ResultSet rs) throws SQLException {
        return new CustomerQuery(
            rs.getInt("query_id"),
            rs.getString("user_id"),
            rs.getString("account_number"),
            rs.getString("subject"),
            rs.getString("query_text"),
            rs.getString("status"),
            rs.getString("resolution_text"),
            rs.getTimestamp("requested_at"),
            rs.getTimestamp("resolved_at"),
            rs.getString("resolved_by")
        );
    }
}
