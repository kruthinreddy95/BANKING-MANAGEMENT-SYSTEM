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

public class DematTradingService {

    public static class DematAccountInfo {
        public int dematId;
        public String accountNumber;
        public String dpId;
        public String boId;
        public String brokerName;
        public Timestamp openedAt;
        public String status;

        public DematAccountInfo(int dematId, String accountNumber, String dpId, String boId,
                                String brokerName, Timestamp openedAt, String status) {
            this.dematId = dematId;
            this.accountNumber = accountNumber;
            this.dpId = dpId;
            this.boId = boId;
            this.brokerName = brokerName;
            this.openedAt = openedAt;
            this.status = status;
        }
    }

    public static class DematTrade {
        public int tradeId;
        public String tradeType;
        public String symbol;
        public int quantity;
        public double price;
        public double totalAmount;
        public String status;
        public Timestamp createdAt;

        public DematTrade(int tradeId, String tradeType, String symbol, int quantity,
                          double price, double totalAmount, String status, Timestamp createdAt) {
            this.tradeId = tradeId;
            this.tradeType = tradeType;
            this.symbol = symbol;
            this.quantity = quantity;
            this.price = price;
            this.totalAmount = totalAmount;
            this.status = status;
            this.createdAt = createdAt;
        }
    }

    public static class TradeResult {
        public int tradeId;
        public String transactionNo;
        public double totalAmount;

        public TradeResult(int tradeId, String transactionNo, double totalAmount) {
            this.tradeId = tradeId;
            this.transactionNo = transactionNo;
            this.totalAmount = totalAmount;
        }
    }

    public static DematAccountInfo getActiveDematAccount(String userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT demat_id, account_number, dp_id, bo_id, broker_name, opened_at, status " +
                     "FROM demat_accounts WHERE user_id = ? AND status = 'ACTIVE' ORDER BY opened_at DESC LIMIT 1")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new DematAccountInfo(
                        rs.getInt("demat_id"),
                        rs.getString("account_number"),
                        rs.getString("dp_id"),
                        rs.getString("bo_id"),
                        rs.getString("broker_name"),
                        rs.getTimestamp("opened_at"),
                        rs.getString("status")
                    );
                }
            }
        }
        return null;
    }

    public static List<DematTrade> getTradeHistory(String userId) throws SQLException {
        List<DematTrade> trades = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT trade_id, trade_type, symbol, quantity, price, total_amount, status, created_at " +
                     "FROM demat_trades WHERE user_id = ? ORDER BY created_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    trades.add(new DematTrade(
                        rs.getInt("trade_id"),
                        rs.getString("trade_type"),
                        rs.getString("symbol"),
                        rs.getInt("quantity"),
                        rs.getDouble("price"),
                        rs.getDouble("total_amount"),
                        rs.getString("status"),
                        rs.getTimestamp("created_at")
                    ));
                }
            }
        }
        return trades;
    }

    public static TradeResult placeTrade(String userId, String tradeType, String symbol, int quantity, double price) throws SQLException {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID is required.");
        }
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Stock symbol is required.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if (price <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }

        String normalizedType = tradeType == null ? "" : tradeType.trim().toUpperCase(Locale.ROOT);
        if (!"BUY".equals(normalizedType) && !"SELL".equals(normalizedType)) {
            throw new IllegalArgumentException("Trade type must be BUY or SELL.");
        }

        double totalAmount = quantity * price;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                DematAccountInfo demat = lockActiveDematAccount(conn, userId);
                if (demat == null) {
                    throw new IllegalStateException("No active demat account found. Please activate demat service first.");
                }

                String userEmail = lockAndGetEmail(conn, userId);
                double currentBalance = lockAndGetBalance(conn, userId);
                if ("BUY".equals(normalizedType) && currentBalance < totalAmount) {
                    throw new IllegalStateException("Insufficient balance for BUY trade.");
                }

                double delta = "BUY".equals(normalizedType) ? -totalAmount : totalAmount;
                double newBalance = currentBalance + delta;

                try (PreparedStatement updateBalance = conn.prepareStatement(
                    "UPDATE users SET balance = balance + ? WHERE user_id = ?")) {
                    updateBalance.setDouble(1, delta);
                    updateBalance.setString(2, userId);
                    updateBalance.executeUpdate();
                }

                String txnChannel = "BUY".equals(normalizedType) ? "DEMAT_TRADE_BUY" : "DEMAT_TRADE_SELL";
                String txnRemarks = "BUY".equals(normalizedType)
                    ? "Demat trade buy for " + symbol.toUpperCase(Locale.ROOT)
                    : "Demat trade sell credit for " + symbol.toUpperCase(Locale.ROOT);
                String reference = symbol.toUpperCase(Locale.ROOT) + "|QTY=" + quantity + "|PRICE=" + String.format(Locale.ROOT, "%.2f", price);

                String txnNo = TransactionService.recordSelfAccountTransaction(
                    conn,
                    userId,
                    demat.accountNumber,
                    txnChannel,
                    reference,
                    totalAmount,
                    txnRemarks,
                    "SUCCESS"
                );

                int tradeId;
                try (PreparedStatement tradeStmt = conn.prepareStatement(
                    "INSERT INTO demat_trades (user_id, account_number, demat_id, trade_type, symbol, quantity, price, total_amount, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'SUCCESS')",
                    PreparedStatement.RETURN_GENERATED_KEYS)) {
                    tradeStmt.setString(1, userId);
                    tradeStmt.setString(2, demat.accountNumber);
                    tradeStmt.setInt(3, demat.dematId);
                    tradeStmt.setString(4, normalizedType);
                    tradeStmt.setString(5, symbol.trim().toUpperCase(Locale.ROOT));
                    tradeStmt.setInt(6, quantity);
                    tradeStmt.setDouble(7, price);
                    tradeStmt.setDouble(8, totalAmount);
                    tradeStmt.executeUpdate();

                    try (ResultSet keys = tradeStmt.getGeneratedKeys()) {
                        tradeId = keys.next() ? keys.getInt(1) : 0;
                    }
                }

                conn.commit();

                if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                    EmailService.sendDematTradeEmailAsync(
                        userEmail.trim(),
                        userId,
                        symbol.trim().toUpperCase(Locale.ROOT),
                        normalizedType,
                        quantity,
                        price,
                        totalAmount,
                        newBalance
                    );
                }

                return new TradeResult(tradeId, txnNo, totalAmount);
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private static DematAccountInfo lockActiveDematAccount(Connection conn, String userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
            "SELECT demat_id, account_number, dp_id, bo_id, broker_name, opened_at, status " +
                "FROM demat_accounts WHERE user_id = ? AND status = 'ACTIVE' ORDER BY opened_at DESC LIMIT 1 FOR UPDATE")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new DematAccountInfo(
                        rs.getInt("demat_id"),
                        rs.getString("account_number"),
                        rs.getString("dp_id"),
                        rs.getString("bo_id"),
                        rs.getString("broker_name"),
                        rs.getTimestamp("opened_at"),
                        rs.getString("status")
                    );
                }
            }
        }
        return null;
    }

    private static String lockAndGetEmail(Connection conn, String userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT email FROM users WHERE user_id = ? FOR UPDATE")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("email");
                }
            }
        }
        return null;
    }

    private static double lockAndGetBalance(Connection conn, String userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT balance FROM users WHERE user_id = ? FOR UPDATE")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("User not found for trade request.");
                }
                return rs.getDouble("balance");
            }
        }
    }
}
