package bank.service;

import bank.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Locale;
import java.util.Random;

public class LockerService {

    public static class LockerInfo {
        public int lockerId;
        public String lockerNumber;
        public String lockerType;
        public double annualFee;
        public String status;
        public Timestamp createdAt;
        public Timestamp updatedAt;

        public LockerInfo(int lockerId, String lockerNumber, String lockerType, double annualFee,
                          String status, Timestamp createdAt, Timestamp updatedAt) {
            this.lockerId = lockerId;
            this.lockerNumber = lockerNumber;
            this.lockerType = lockerType;
            this.annualFee = annualFee;
            this.status = status;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }
    }

    private static final Random RANDOM = new Random();

    public static LockerInfo getLocker(String userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT locker_id, locker_number, locker_type, annual_fee, status, created_at, updated_at " +
                     "FROM lockers WHERE user_id = ? LIMIT 1")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapLocker(rs);
                }
            }
        }
        return null;
    }

    public static LockerInfo openLocker(String userId, String lockerType) throws SQLException {
        String normalizedType = normalizeLockerType(lockerType);
        double annualFee = getAnnualFee(normalizedType);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String accountNumber = lockAndGetAccountNumber(conn, userId);
                LockerInfo existing = lockExistingLocker(conn, userId);
                if (existing != null) {
                    throw new IllegalStateException("You already have one locker. Upgrade or downgrade your existing locker instead.");
                }

                debitBalance(conn, userId, annualFee, "Insufficient balance to open locker.");

                String lockerNumber = String.format(Locale.ROOT, "LKR%06d", 100000 + RANDOM.nextInt(900000));
                try (PreparedStatement insert = conn.prepareStatement(
                    "INSERT INTO lockers (user_id, locker_number, locker_type, annual_fee, status, created_at, updated_at) " +
                        "VALUES (?, ?, ?, ?, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")) {
                    insert.setString(1, userId);
                    insert.setString(2, lockerNumber);
                    insert.setString(3, normalizedType);
                    insert.setDouble(4, annualFee);
                    insert.executeUpdate();
                }

                TransactionService.recordSelfAccountTransaction(
                    conn,
                    userId,
                    accountNumber,
                    "LOCKER_OPEN",
                    normalizedType,
                    annualFee,
                    "Locker opened with " + normalizedType + " plan",
                    "SUCCESS"
                );

                conn.commit();
                return getLocker(userId);
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public static LockerInfo changeLockerType(String userId, String newLockerType) throws SQLException {
        String normalizedType = normalizeLockerType(newLockerType);
        double newFee = getAnnualFee(normalizedType);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String accountNumber = lockAndGetAccountNumber(conn, userId);
                LockerInfo existing = lockExistingLocker(conn, userId);
                if (existing == null) {
                    throw new IllegalStateException("No locker found. Please open a locker first.");
                }
                if (existing.lockerType.equalsIgnoreCase(normalizedType)) {
                    throw new IllegalStateException("Your locker is already in " + normalizedType + " plan.");
                }

                double difference = newFee - existing.annualFee;
                if (difference > 0) {
                    debitBalance(conn, userId, difference, "Insufficient balance to upgrade locker.");
                } else if (difference < 0) {
                    try (PreparedStatement creditStmt = conn.prepareStatement(
                        "UPDATE users SET balance = balance + ? WHERE user_id = ?")) {
                        creditStmt.setDouble(1, Math.abs(difference));
                        creditStmt.setString(2, userId);
                        creditStmt.executeUpdate();
                    }
                }

                try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE lockers SET locker_type = ?, annual_fee = ?, updated_at = CURRENT_TIMESTAMP WHERE locker_id = ?")) {
                    update.setString(1, normalizedType);
                    update.setDouble(2, newFee);
                    update.setInt(3, existing.lockerId);
                    update.executeUpdate();
                }

                String channel = difference >= 0 ? "LOCKER_UPGRADE" : "LOCKER_DOWNGRADE";
                String remarks = (difference >= 0 ? "Locker upgrade to " : "Locker downgrade to ") + normalizedType;
                TransactionService.recordSelfAccountTransaction(
                    conn,
                    userId,
                    accountNumber,
                    channel,
                    existing.lockerType + "->" + normalizedType,
                    Math.abs(difference),
                    remarks,
                    "SUCCESS"
                );

                conn.commit();
                return getLocker(userId);
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public static double getAnnualFee(String lockerType) {
        String normalized = normalizeLockerType(lockerType);
        if ("SMALL".equals(normalized)) {
            return 1500.0;
        }
        if ("MEDIUM".equals(normalized)) {
            return 3000.0;
        }
        return 5000.0;
    }

    public static String normalizeLockerType(String lockerType) {
        String value = lockerType == null ? "" : lockerType.trim().toUpperCase(Locale.ROOT);
        if (!"SMALL".equals(value) && !"MEDIUM".equals(value) && !"LARGE".equals(value)) {
            throw new IllegalArgumentException("Locker type must be SMALL, MEDIUM, or LARGE.");
        }
        return value;
    }

    private static LockerInfo lockExistingLocker(Connection conn, String userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
            "SELECT locker_id, locker_number, locker_type, annual_fee, status, created_at, updated_at FROM lockers WHERE user_id = ? LIMIT 1 FOR UPDATE")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapLocker(rs);
                }
            }
        }
        return null;
    }

    private static LockerInfo mapLocker(ResultSet rs) throws SQLException {
        return new LockerInfo(
            rs.getInt("locker_id"),
            rs.getString("locker_number"),
            rs.getString("locker_type"),
            rs.getDouble("annual_fee"),
            rs.getString("status"),
            rs.getTimestamp("created_at"),
            rs.getTimestamp("updated_at")
        );
    }

    private static String lockAndGetAccountNumber(Connection conn, String userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT account_number FROM users WHERE user_id = ? FOR UPDATE")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("User account not found.");
                }
                String accountNumber = rs.getString("account_number");
                if (accountNumber == null || accountNumber.trim().isEmpty()) {
                    throw new SQLException("Account number missing for locker operation.");
                }
                return accountNumber.trim();
            }
        }
    }

    private static void debitBalance(Connection conn, String userId, double amount, String errorMessage) throws SQLException {
        double currentBalance;
        try (PreparedStatement stmt = conn.prepareStatement("SELECT balance FROM users WHERE user_id = ? FOR UPDATE")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("User account not found.");
                }
                currentBalance = rs.getDouble("balance");
            }
        }

        if (currentBalance < amount) {
            throw new IllegalStateException(errorMessage);
        }

        try (PreparedStatement debitStmt = conn.prepareStatement("UPDATE users SET balance = balance - ? WHERE user_id = ?")) {
            debitStmt.setDouble(1, amount);
            debitStmt.setString(2, userId);
            debitStmt.executeUpdate();
        }
    }
}
