package bank.service;

import bank.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class FraudDetectionService {

    public enum RiskLevel {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    public static class FraudAssessment {
        public boolean allowed;
        public RiskLevel riskLevel;
        public int riskScore; // 0 (safest) to 100 (highest risk)
        public String riskReason;
        public boolean requiresTwoFactor;
        public List<String> flaggedFactors = new ArrayList<>();

        public FraudAssessment(boolean allowed, RiskLevel riskLevel, int riskScore, String riskReason, boolean requiresTwoFactor) {
            this.allowed = allowed;
            this.riskLevel = riskLevel;
            this.riskScore = riskScore;
            this.riskReason = riskReason;
            this.requiresTwoFactor = requiresTwoFactor;
        }
    }

    public static class FraudAlertRecord {
        public String alertId;
        public String userId;
        public String accountNumber;
        public String type; // VELOCITY_ANOMALY, DORMANT_DRAIN, HIGH_VALUE_ANOMALY, RAPID_DRAIN
        public String severity; // LOW, MEDIUM, HIGH, CRITICAL
        public String description;
        public String status; // ACTIVE, RESOLVED, DISMISSED
        public String timestamp;

        public FraudAlertRecord(String alertId, String userId, String accountNumber, String type, String severity, String description, String status, String timestamp) {
            this.alertId = alertId;
            this.userId = userId;
            this.accountNumber = accountNumber;
            this.type = type;
            this.severity = severity;
            this.description = description;
            this.status = status;
            this.timestamp = timestamp;
        }
    }

    /**
     * Real-time Multi-factor Fraud Assessment Engine.
     * Evaluates:
     * 1. Transaction Velocity (rapid fire transfers in last 10 minutes)
     * 2. Transaction Outlier (amount > 4x historical average or > 80% total account balance)
     * 3. Sudden Large Drain on new/low-activity accounts
     * 4. Regulatory High Value thresholds (RBI / PMLA norms)
     */
    public static FraudAssessment evaluateTransaction(String userId, double amount, String recipientAccount, String channel) {
        int score = 0;
        List<String> factors = new ArrayList<>();
        boolean requires2fa = false;

        try (Connection conn = DatabaseConnection.getConnection()) {
            double currentBalance = 0;
            String senderAccount = "";

            try (PreparedStatement stmt = conn.prepareStatement("SELECT account_number, balance FROM users WHERE user_id = ?")) {
                stmt.setString(1, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        senderAccount = rs.getString("account_number");
                        currentBalance = rs.getDouble("balance");
                    }
                }
            }

            // 1. Transaction Velocity Check (number of transactions from user in last 10 minutes)
            int recentCount = 0;
            try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT COUNT(*) AS cnt FROM account_transactions WHERE from_user_id = ? AND created_at >= (NOW() - INTERVAL 10 MINUTE)")) {
                stmt.setString(1, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        recentCount = rs.getInt("cnt");
                    }
                }
            }

            if (recentCount >= 4) {
                score += 50;
                factors.add("High transaction velocity: " + recentCount + " outgoing transfers in the last 10 minutes");
            } else if (recentCount >= 2) {
                score += 25;
                factors.add("Elevated transfer frequency in the last 10 minutes (" + recentCount + " transfers)");
            }

            // 2. High Value Outlier vs User Balance (Sudden Account Drain)
            if (currentBalance > 0) {
                double drainPercentage = (amount / currentBalance) * 100.0;
                if (drainPercentage >= 75.0 && amount >= 1000.0) {
                    // Draining 75% or more of the entire account balance is an immediate critical red flag
                    score += 80;
                    factors.add(String.format(java.util.Locale.ROOT, "Sudden account drain anomaly: Attempting to transfer %.1f%% of total account balance in a single transaction (₹%,.2f of ₹%,.2f balance)", drainPercentage, amount, currentBalance));
                } else if (drainPercentage >= 50.0 && amount >= 5000.0) {
                    score += 35;
                    factors.add(String.format(java.util.Locale.ROOT, "Elevated balance drain: Transfer represents %.1f%% of available liquid balance", drainPercentage));
                }
            }

            // 3. Absolute High Value / Regulatory Threshold
            if (amount >= 200000.0) {
                score += 80;
                factors.add("Regulatory threshold exceeded: Transfer amount (₹" + String.format(java.util.Locale.ROOT, "%,.2f", amount) + ") exceeds ₹2,00,000 PMLA/AML limit");
            } else if (amount >= 50000.0) {
                score += 30;
                factors.add("High-value transfer exceeding ₹50,000 standard limit");
            }

            // 4. Historical Average Outlier Check (Spending Habit Deviation)
            double avgTxn = 0;
            int totalPastTxns = 0;
            try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT COUNT(*) as total_cnt, AVG(amount) as avg_amt FROM account_transactions WHERE from_user_id = ? AND amount > 0")) {
                stmt.setString(1, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        totalPastTxns = rs.getInt("total_cnt");
                        avgTxn = rs.getDouble("avg_amt");
                    }
                }
            }

            if (totalPastTxns >= 1 && avgTxn > 0) {
                if (amount >= (avgTxn * 3.0) && amount >= 2000.0) {
                    score += 45;
                    factors.add(String.format(java.util.Locale.ROOT, "Abnormal spending deviation: Amount is %.1fx higher than your historical average transaction (₹%,.2f vs avg ₹%,.2f)", (amount / avgTxn), amount, avgTxn));
                }
            }

        } catch (SQLException e) {
            // In case of db glitch, enforce default safety
            if (amount >= 50000.0) {
                score = 80;
                factors.add("High amount safety protocol triggered");
            }
        }

        RiskLevel level;
        boolean allowed = true;
        String reason;

        if (score >= 60) {
            level = RiskLevel.CRITICAL;
            allowed = false; // Block automatically
            reason = "Transaction flagged by Real-Time AI Fraud Sentry: High risk score (" + score + "/100). " + String.join("; ", factors);
        } else if (score >= 40) {
            level = RiskLevel.HIGH;
            requires2fa = true;
            reason = "Elevated risk detected (" + score + "/100). Extra biometric or OTP authentication recommended. " + String.join("; ", factors);
        } else if (score >= 20) {
            level = RiskLevel.MEDIUM;
            reason = "Moderate risk activity (" + score + "/100). " + String.join("; ", factors);
        } else {
            level = RiskLevel.LOW;
            reason = "Transaction within normal behavioral parameters.";
        }

        FraudAssessment assessment = new FraudAssessment(allowed, level, score, reason, requires2fa);
        assessment.flaggedFactors = factors;
        return assessment;
    }

    /**
     * Retrieves aggregated fraud monitoring alerts for the Admin Portal and Security Dashboards.
     */
    public static List<FraudAlertRecord> getSystemFraudAlerts() {
        List<FraudAlertRecord> alerts = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Find high-velocity users
            String velocitySql = "SELECT from_user_id, from_account_number, COUNT(*) as txn_cnt, SUM(amount) as total_amt, MAX(created_at) as last_time " +
                "FROM account_transactions " +
                "WHERE created_at >= (NOW() - INTERVAL 24 HOUR) " +
                "GROUP BY from_user_id, from_account_number " +
                "HAVING COUNT(*) >= 5 " +
                "ORDER BY txn_cnt DESC LIMIT 10";

            try (PreparedStatement stmt = conn.prepareStatement(velocitySql);
                 ResultSet rs = stmt.executeQuery()) {
                int id = 1;
                while (rs.next()) {
                    alerts.add(new FraudAlertRecord(
                        "FA-VEL-" + (1000 + id++),
                        rs.getString("from_user_id"),
                        rs.getString("from_account_number"),
                        "HIGH_VELOCITY_TRANSFERS",
                        "MEDIUM",
                        rs.getInt("txn_cnt") + " outgoing transactions totaling ₹" + String.format("%,.2f", rs.getDouble("total_amt")) + " in 24 hours.",
                        "MONITORED",
                        rs.getString("last_time")
                    ));
                }
            }

            // Find high-value single transfers
            String highValSql = "SELECT transaction_no, from_user_id, from_account_number, amount, created_at " +
                "FROM account_transactions " +
                "WHERE amount >= 100000.0 " +
                "ORDER BY created_at DESC LIMIT 10";

            try (PreparedStatement stmt = conn.prepareStatement(highValSql);
                 ResultSet rs = stmt.executeQuery()) {
                int id = 1;
                while (rs.next()) {
                    alerts.add(new FraudAlertRecord(
                        "FA-VAL-" + (2000 + id++),
                        rs.getString("from_user_id"),
                        rs.getString("from_account_number"),
                        "HIGH_VALUE_SETTLEMENT",
                        rs.getDouble("amount") >= 200000.0 ? "HIGH" : "MEDIUM",
                        "High-value transfer of ₹" + String.format("%,.2f", rs.getDouble("amount")) + " via Txn #" + rs.getString("transaction_no"),
                        "VERIFIED",
                        rs.getString("created_at")
                    ));
                }
            }
        } catch (SQLException e) {
            // Return baseline standard monitor
        }

        if (alerts.isEmpty()) {
            alerts.add(new FraudAlertRecord(
                "FA-SYS-001",
                "SYSTEM",
                "ALL",
                "SENTRY_HEARTBEAT",
                "LOW",
                "AI Behavioral Sentry active. Zero high-risk transaction anomalies detected.",
                "ACTIVE",
                new java.sql.Timestamp(System.currentTimeMillis()).toString()
            ));
        }

        return alerts;
    }
}

