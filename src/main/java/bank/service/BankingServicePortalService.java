package bank.service;

import bank.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class BankingServicePortalService {

    private static final double DEMAT_OPENING_FEE = 500.0;

    public static class ServiceDefinition {
        public String code;
        public String name;
        public String description;

        public ServiceDefinition(String code, String name, String description) {
            this.code = code;
            this.name = name;
            this.description = description;
        }
    }

    public static class ServiceRequest {
        public int requestId;
        public String userId;
        public String accountNumber;
        public String serviceCode;
        public String serviceName;
        public String requestDetails;
        public String status;
        public String adminRemarks;
        public Timestamp requestedAt;
        public Timestamp processedAt;
        public String processedBy;

        public ServiceRequest(int requestId, String userId, String accountNumber, String serviceCode,
                              String serviceName, String requestDetails, String status,
                              String adminRemarks, Timestamp requestedAt, Timestamp processedAt,
                              String processedBy) {
            this.requestId = requestId;
            this.userId = userId;
            this.accountNumber = accountNumber;
            this.serviceCode = serviceCode;
            this.serviceName = serviceName;
            this.requestDetails = requestDetails;
            this.status = status;
            this.adminRemarks = adminRemarks;
            this.requestedAt = requestedAt;
            this.processedAt = processedAt;
            this.processedBy = processedBy;
        }
    }

    public static class ActiveService {
        public int activeServiceId;
        public String userId;
        public String accountNumber;
        public String serviceCode;
        public String serviceName;
        public String metadata;
        public Timestamp activatedAt;
        public String status;

        public ActiveService(int activeServiceId, String userId, String accountNumber, String serviceCode,
                             String serviceName, String metadata, Timestamp activatedAt, String status) {
            this.activeServiceId = activeServiceId;
            this.userId = userId;
            this.accountNumber = accountNumber;
            this.serviceCode = serviceCode;
            this.serviceName = serviceName;
            this.metadata = metadata;
            this.activatedAt = activatedAt;
            this.status = status;
        }
    }

    private static final List<ServiceDefinition> SERVICE_CATALOG = Arrays.asList(
        new ServiceDefinition("RD_ACCOUNT", "Recurring Deposit (RD)", "Monthly savings product with fixed tenure and interest."),
        new ServiceDefinition("FD_ACCOUNT", "Fixed Deposit (FD)", "Lump-sum deposit for a fixed period."),
        new ServiceDefinition("DEMAT_ACCOUNT", "Demat Account", "Hold stocks and securities digitally."),
        new ServiceDefinition("MUTUAL_FUND_SIP", "Mutual Fund SIP", "Systematic investment in selected mutual funds."),
        new ServiceDefinition("IPO_ACCESS", "IPO Access", "Apply for IPO issues using your bank account."),
        new ServiceDefinition("NPS_ACCOUNT", "NPS Account", "National Pension System registration and tracking."),
        new ServiceDefinition("CREDIT_CARD", "Credit Card", "Apply for bank credit card with rewards."),
        new ServiceDefinition("CHEQUE_BOOK", "Cheque Book", "Request a new cheque book."),
        new ServiceDefinition("NET_BANKING", "Net Banking", "Activate internet banking services."),
        new ServiceDefinition("UPI_ACTIVATION", "UPI Activation", "Activate UPI transactions and UPI ID mapping."),
        new ServiceDefinition("LOCKER_FACILITY", "Locker Facility", "Apply for a secure bank locker (SMALL Rs 1500/year, MEDIUM Rs 3000/year, LARGE Rs 5000/year)."),
        new ServiceDefinition("INSURANCE", "Insurance Services", "Life and general insurance assisted onboarding."),
        new ServiceDefinition("FASTAG", "FASTag", "Get FASTag linked with your account.")
    );

    private static final Random RANDOM = new Random();

    public static List<ServiceDefinition> getServiceCatalog() {
        return SERVICE_CATALOG;
    }

    public static double getDematOpeningFee() {
        return DEMAT_OPENING_FEE;
    }

    public static double getLockerAnnualFee(String lockerType) {
        return LockerService.getAnnualFee(lockerType);
    }

    public static boolean isServiceActive(String userId, String serviceCode) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT active_service_id FROM active_services WHERE user_id = ? AND service_code = ? AND status = 'ACTIVE'")) {
            stmt.setString(1, userId);
            stmt.setString(2, serviceCode);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static void submitServiceRequest(String userId, String serviceCode, String requestDetails) throws SQLException {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID is required.");
        }

        ServiceDefinition definition = getServiceByCode(serviceCode);
        if (definition == null) {
            throw new IllegalArgumentException("Invalid service selected.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement existingStmt = conn.prepareStatement(
                    "SELECT active_service_id FROM active_services WHERE user_id = ? AND service_code = ? AND status = 'ACTIVE'")) {
                    existingStmt.setString(1, userId);
                    existingStmt.setString(2, definition.code);
                    try (ResultSet existingRs = existingStmt.executeQuery()) {
                        if (existingRs.next()) {
                            throw new IllegalStateException(definition.name + " is already active for your account.");
                        }
                    }
                }

                String accountNumber = null;
                String userEmail = null;

                try (PreparedStatement accountStmt = conn.prepareStatement("SELECT account_number, email FROM users WHERE user_id = ? FOR UPDATE")) {
                    accountStmt.setString(1, userId);
                    try (ResultSet rs = accountStmt.executeQuery()) {
                        if (rs.next()) {
                            accountNumber = rs.getString("account_number");
                            userEmail = rs.getString("email");
                        }
                    }
                }

                if (accountNumber == null || accountNumber.trim().isEmpty()) {
                    throw new IllegalStateException("User account is not available for service activation.");
                }

                try (PreparedStatement stmt = conn.prepareStatement(
                    "INSERT INTO service_requests (user_id, account_number, service_code, service_name, request_details, status, admin_remarks, processed_at, processed_by) VALUES (?, ?, ?, ?, ?, 'APPROVED', ?, CURRENT_TIMESTAMP, 'SYSTEM')")) {
                    stmt.setString(1, userId);
                    stmt.setString(2, accountNumber);
                    stmt.setString(3, definition.code);
                    stmt.setString(4, definition.name);
                    stmt.setString(5, requestDetails);
                    stmt.setString(6, "Auto-approved by system");
                    stmt.executeUpdate();
                }

                ServiceRequest autoApproved = new ServiceRequest(
                    0,
                    userId,
                    accountNumber,
                    definition.code,
                    definition.name,
                    requestDetails,
                    "APPROVED",
                    "Auto-approved by system",
                    null,
                    null,
                    "SYSTEM"
                );
                activateService(conn, autoApproved);

                conn.commit();

                try {
                    if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                        EmailService.sendServiceApprovalEmailAsync(
                            userEmail,
                            userId,
                            accountNumber,
                            definition.name,
                            requestDetails == null || requestDetails.trim().isEmpty() ? "No details provided" : requestDetails.trim()
                        );
                    }
                } catch (Exception ignored) {
                    // Service activation is already complete; do not fail for email issues.
                }
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public static List<ServiceRequest> getRequestsByUser(String userId) throws SQLException {
        List<ServiceRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT request_id, user_id, account_number, service_code, service_name, request_details, status, admin_remarks, requested_at, processed_at, processed_by " +
                     "FROM service_requests WHERE user_id = ? ORDER BY requested_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRequest(rs));
                }
            }
        }
        return list;
    }

    public static List<ServiceRequest> getAllRequests() throws SQLException {
        List<ServiceRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT request_id, user_id, account_number, service_code, service_name, request_details, status, admin_remarks, requested_at, processed_at, processed_by " +
                     "FROM service_requests ORDER BY requested_at DESC");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRequest(rs));
            }
        }
        return list;
    }

    public static List<ActiveService> getActiveServicesForUser(String userId) throws SQLException {
        List<ActiveService> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT active_service_id, user_id, account_number, service_code, service_name, metadata, activated_at, status " +
                     "FROM active_services WHERE user_id = ? ORDER BY activated_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapActiveService(rs));
                }
            }
        }
        return list;
    }

    public static void approveRequest(int requestId, String adminId, String remarks) throws SQLException {
        processRequest(requestId, adminId, remarks, true);
    }

    public static void rejectRequest(int requestId, String adminId, String remarks) throws SQLException {
        processRequest(requestId, adminId, remarks, false);
    }

    private static void processRequest(int requestId, String adminId, String remarks, boolean approve) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ServiceRequest request = null;
                try (PreparedStatement findStmt = conn.prepareStatement(
                    "SELECT request_id, user_id, account_number, service_code, service_name, request_details, status, admin_remarks, requested_at, processed_at, processed_by " +
                        "FROM service_requests WHERE request_id = ? FOR UPDATE")) {
                    findStmt.setInt(1, requestId);
                    try (ResultSet rs = findStmt.executeQuery()) {
                        if (rs.next()) {
                            request = mapRequest(rs);
                        }
                    }
                }

                if (request == null) {
                    throw new SQLException("Service request not found.");
                }
                if (!"PENDING".equalsIgnoreCase(request.status)) {
                    throw new IllegalStateException("Service request is already processed. Current status: " + request.status);
                }

                String userEmail = null;
                try (PreparedStatement emailStmt = conn.prepareStatement(
                    "SELECT email FROM users WHERE user_id = ?")) {
                    emailStmt.setString(1, request.userId);
                    try (ResultSet rs = emailStmt.executeQuery()) {
                        if (rs.next()) {
                            userEmail = rs.getString("email");
                        }
                    }
                }

                if (approve) {
                    activateService(conn, request);
                }

                String status = approve ? "APPROVED" : "REJECTED";
                try (PreparedStatement updateStmt = conn.prepareStatement(
                    "UPDATE service_requests SET status = ?, admin_remarks = ?, processed_at = CURRENT_TIMESTAMP, processed_by = ? WHERE request_id = ? AND status = 'PENDING'")) {
                    updateStmt.setString(1, status);
                    updateStmt.setString(2, remarks);
                    updateStmt.setString(3, adminId);
                    updateStmt.setInt(4, requestId);
                    int updated = updateStmt.executeUpdate();
                    if (updated == 0) {
                        throw new SQLException("Service request update failed due to concurrent change.");
                    }
                }

                conn.commit();

                try {
                    if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                        if (approve) {
                            EmailService.sendServiceApprovalEmail(
                                userEmail,
                                request.userId,
                                request.accountNumber,
                                request.serviceName,
                                request.requestDetails
                            );
                        } else {
                            EmailService.sendServiceRejectionEmail(
                                userEmail,
                                request.userId,
                                request.accountNumber,
                                request.serviceName,
                                remarks == null || remarks.trim().isEmpty() ? "N/A" : remarks.trim()
                            );
                        }
                    }
                } catch (Exception ignored) {
                    // Do not fail service request processing if email fails.
                }
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private static void activateService(Connection conn, ServiceRequest request) throws SQLException {
        // Generic service activation record used by customer portal and admin tracking.
        try (PreparedStatement mergeStmt = conn.prepareStatement(
            "MERGE INTO active_services (user_id, account_number, service_code, service_name, metadata, activated_at, status) KEY(user_id, service_code) VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, 'ACTIVE')")) {
            mergeStmt.setString(1, request.userId);
            mergeStmt.setString(2, request.accountNumber);
            mergeStmt.setString(3, request.serviceCode);
            mergeStmt.setString(4, request.serviceName);
            mergeStmt.setString(5, request.requestDetails);
            mergeStmt.executeUpdate();
        }

        if ("RD_ACCOUNT".equalsIgnoreCase(request.serviceCode)) {
            activateRdService(conn, request);
        }

        if ("DEMAT_ACCOUNT".equalsIgnoreCase(request.serviceCode)) {
            activateDematService(conn, request);
        }

        if ("FD_ACCOUNT".equalsIgnoreCase(request.serviceCode)) {
            activateFdService(conn, request);
        }

        if ("LOCKER_FACILITY".equalsIgnoreCase(request.serviceCode)) {
            activateLockerService(conn, request);
        }

        if ("MUTUAL_FUND_SIP".equalsIgnoreCase(request.serviceCode)) {
            activateMutualFundSipService(conn, request);
        }
    }

    private static void activateRdService(Connection conn, ServiceRequest request) throws SQLException {
        double monthlyDeposit = readDoubleFromDetails(request.requestDetails, "monthlyDeposit", 1000.0);
        int tenureMonths = (int) readDoubleFromDetails(request.requestDetails, "tenureMonths", 12.0);

        validateInvestmentInputs(monthlyDeposit, tenureMonths, "RD");

        // Deduct first installment upfront to avoid opening unfunded RD accounts.
        debitUserBalance(
            conn,
            request.userId,
            monthlyDeposit,
            "Insufficient balance to open RD account.",
            "RD_OPENING",
            "RD_ACCOUNT",
            "RD opening debit (first installment)"
        );

        double interestRate = 6.5;
        double estimatedMaturity = calculateRdMaturity(monthlyDeposit, tenureMonths, interestRate);

        try (PreparedStatement closeExistingStmt = conn.prepareStatement(
            "UPDATE rd_accounts SET status = 'REPLACED' WHERE user_id = ? AND status = 'ACTIVE'")) {
            closeExistingStmt.setString(1, request.userId);
            closeExistingStmt.executeUpdate();
        }

        try (PreparedStatement rdStmt = conn.prepareStatement(
            "INSERT INTO rd_accounts (user_id, account_number, monthly_deposit, tenure_months, interest_rate, estimated_maturity, status) VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')")) {
            rdStmt.setString(1, request.userId);
            rdStmt.setString(2, request.accountNumber);
            rdStmt.setDouble(3, monthlyDeposit);
            rdStmt.setInt(4, tenureMonths);
            rdStmt.setDouble(5, interestRate);
            rdStmt.setDouble(6, estimatedMaturity);
            rdStmt.executeUpdate();
        }
    }

    private static void activateFdService(Connection conn, ServiceRequest request) throws SQLException {
        double depositAmount = readDoubleFromDetails(request.requestDetails, "lumpsumAmount", 10000.0);
        int tenureMonths = (int) readDoubleFromDetails(request.requestDetails, "tenureMonths", 12.0);

        validateInvestmentInputs(depositAmount, tenureMonths, "FD");

        // FD principal should be funded from customer savings account.
        debitUserBalance(
            conn,
            request.userId,
            depositAmount,
            "Insufficient balance to open FD account.",
            "FD_OPENING",
            "FD_ACCOUNT",
            "FD opening debit"
        );

        double interestRate = 7.1;
        double estimatedMaturity = calculateFdMaturity(depositAmount, tenureMonths, interestRate);

        try (PreparedStatement closeExistingStmt = conn.prepareStatement(
            "UPDATE fd_accounts SET status = 'REPLACED' WHERE user_id = ? AND status = 'ACTIVE'")) {
            closeExistingStmt.setString(1, request.userId);
            closeExistingStmt.executeUpdate();
        }

        try (PreparedStatement fdStmt = conn.prepareStatement(
            "INSERT INTO fd_accounts (user_id, account_number, deposit_amount, tenure_months, interest_rate, estimated_maturity, status) VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')")) {
            fdStmt.setString(1, request.userId);
            fdStmt.setString(2, request.accountNumber);
            fdStmt.setDouble(3, depositAmount);
            fdStmt.setInt(4, tenureMonths);
            fdStmt.setDouble(5, interestRate);
            fdStmt.setDouble(6, estimatedMaturity);
            fdStmt.executeUpdate();
        }
    }

    private static void activateDematService(Connection conn, ServiceRequest request) throws SQLException {
        debitUserBalance(
            conn,
            request.userId,
            DEMAT_OPENING_FEE,
            "Insufficient balance to open Demat account.",
            "DEMAT_OPENING",
            "DEMAT_ACCOUNT",
            "Demat account opening charge"
        );

        String dpId = String.format(Locale.ROOT, "IN%06d", 100000 + RANDOM.nextInt(900000));
        String boId = String.format(Locale.ROOT, "%010d", Math.abs(RANDOM.nextLong()) % 10000000000L);

        try (PreparedStatement dematStmt = conn.prepareStatement(
            "INSERT INTO demat_accounts (user_id, account_number, dp_id, bo_id, broker_name, status) VALUES (?, ?, ?, ?, 'Bank Securities', 'ACTIVE')")) {
            dematStmt.setString(1, request.userId);
            dematStmt.setString(2, request.accountNumber);
            dematStmt.setString(3, dpId);
            dematStmt.setString(4, boId);
            dematStmt.executeUpdate();
        }
    }

    private static void activateLockerService(Connection conn, ServiceRequest request) throws SQLException {
        String lockerType = "SMALL";
        try {
            lockerType = LockerService.normalizeLockerType(readStringFromDetails(request.requestDetails, "lockerType", "SMALL"));
        } catch (IllegalArgumentException ignored) {
            lockerType = "SMALL";
        }

        try (PreparedStatement existingLocker = conn.prepareStatement(
            "SELECT locker_id FROM lockers WHERE user_id = ? LIMIT 1 FOR UPDATE")) {
            existingLocker.setString(1, request.userId);
            try (ResultSet rs = existingLocker.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException("You already have one locker. Upgrade or downgrade from locker management.");
                }
            }
        }

        double annualFee = LockerService.getAnnualFee(lockerType);
        debitUserBalance(
            conn,
            request.userId,
            annualFee,
            "Insufficient balance to allocate locker facility.",
            "LOCKER_OPEN",
            lockerType,
            "Locker allocation annual charge (" + lockerType + ")"
        );

        String lockerNumber = String.format(Locale.ROOT, "LKR%06d", 100000 + RANDOM.nextInt(900000));
        try (PreparedStatement lockerStmt = conn.prepareStatement(
            "INSERT INTO lockers (user_id, locker_number, locker_type, annual_fee, status, created_at, updated_at) VALUES (?, ?, ?, ?, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")) {
            lockerStmt.setString(1, request.userId);
            lockerStmt.setString(2, lockerNumber);
            lockerStmt.setString(3, lockerType);
            lockerStmt.setDouble(4, annualFee);
            lockerStmt.executeUpdate();
        }
    }

    private static void activateMutualFundSipService(Connection conn, ServiceRequest request) throws SQLException {
        double sipAmount = readDoubleFromDetails(request.requestDetails, "sipAmount", 1000.0);
        validateInvestmentInputs(sipAmount, 1, "SIP");

        debitUserBalance(
            conn,
            request.userId,
            sipAmount,
            "Insufficient balance to activate SIP.",
            "SIP_DEBIT",
            "MUTUAL_FUND_SIP",
            "Mutual fund SIP first installment"
        );
    }

    private static void validateInvestmentInputs(double amount, int tenureMonths, String product) {
        if (amount <= 0) {
            throw new IllegalArgumentException(product + " amount must be greater than zero.");
        }
        if (tenureMonths <= 0) {
            throw new IllegalArgumentException(product + " tenure must be greater than zero months.");
        }
    }

    private static void debitUserBalance(Connection conn,
                                         String userId,
                                         double amount,
                                         String insufficientBalanceMessage,
                                         String channel,
                                         String referenceValue,
                                         String remarks) throws SQLException {
        double currentBalance = 0.0;
        String accountNumber = null;
        try (PreparedStatement fetchStmt = conn.prepareStatement(
            "SELECT account_number, balance FROM users WHERE user_id = ? FOR UPDATE")) {
            fetchStmt.setString(1, userId);
            try (ResultSet rs = fetchStmt.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("User account not found for service activation.");
                }
                accountNumber = rs.getString("account_number");
                currentBalance = rs.getDouble("balance");
            }
        }

        if (currentBalance < amount) {
            throw new IllegalStateException(insufficientBalanceMessage);
        }

        try (PreparedStatement debitStmt = conn.prepareStatement(
            "UPDATE users SET balance = balance - ? WHERE user_id = ?")) {
            debitStmt.setDouble(1, amount);
            debitStmt.setString(2, userId);
            int updated = debitStmt.executeUpdate();
            if (updated == 0) {
                throw new SQLException("Unable to debit user balance for service activation.");
            }
        }

        if (accountNumber == null || accountNumber.trim().isEmpty()) {
            throw new SQLException("Account number is missing for service activation.");
        }

        TransactionService.recordSelfAccountTransaction(
            conn,
            userId,
            accountNumber.trim(),
            channel,
            referenceValue,
            amount,
            remarks,
            "SUCCESS"
        );
    }

    private static ServiceDefinition getServiceByCode(String serviceCode) {
        for (ServiceDefinition definition : SERVICE_CATALOG) {
            if (definition.code.equalsIgnoreCase(serviceCode)) {
                return definition;
            }
        }
        return null;
    }

    private static ServiceRequest mapRequest(ResultSet rs) throws SQLException {
        return new ServiceRequest(
            rs.getInt("request_id"),
            rs.getString("user_id"),
            rs.getString("account_number"),
            rs.getString("service_code"),
            rs.getString("service_name"),
            rs.getString("request_details"),
            rs.getString("status"),
            rs.getString("admin_remarks"),
            rs.getTimestamp("requested_at"),
            rs.getTimestamp("processed_at"),
            rs.getString("processed_by")
        );
    }

    private static ActiveService mapActiveService(ResultSet rs) throws SQLException {
        return new ActiveService(
            rs.getInt("active_service_id"),
            rs.getString("user_id"),
            rs.getString("account_number"),
            rs.getString("service_code"),
            rs.getString("service_name"),
            rs.getString("metadata"),
            rs.getTimestamp("activated_at"),
            rs.getString("status")
        );
    }

    private static double readDoubleFromDetails(String details, String key, double defaultValue) {
        if (details == null || details.trim().isEmpty()) {
            return defaultValue;
        }
        String[] tokens = details.split(";");
        for (String token : tokens) {
            String[] kv = token.split("=", 2);
            if (kv.length == 2 && key.equalsIgnoreCase(kv[0].trim())) {
                try {
                    return Double.parseDouble(kv[1].trim());
                } catch (NumberFormatException ignored) {
                    return defaultValue;
                }
            }
        }
        return defaultValue;
    }

    private static String readStringFromDetails(String details, String key, String defaultValue) {
        if (details == null || details.trim().isEmpty()) {
            return defaultValue;
        }
        String[] tokens = details.split(";");
        for (String token : tokens) {
            String[] kv = token.split("=", 2);
            if (kv.length == 2 && key.equalsIgnoreCase(kv[0].trim())) {
                String value = kv[1].trim();
                return value.isEmpty() ? defaultValue : value;
            }
        }
        return defaultValue;
    }

    private static double calculateRdMaturity(double monthlyDeposit, int tenureMonths, double annualRate) {
        double monthlyRate = annualRate / (12.0 * 100.0);
        if (monthlyRate <= 0) {
            return monthlyDeposit * tenureMonths;
        }
        return monthlyDeposit * ((Math.pow(1 + monthlyRate, tenureMonths) - 1) / monthlyRate);
    }

    private static double calculateFdMaturity(double depositAmount, int tenureMonths, double annualRate) {
        if (depositAmount <= 0 || tenureMonths <= 0) {
            return Math.max(0.0, depositAmount);
        }
        double years = tenureMonths / 12.0;
        return depositAmount * Math.pow(1.0 + (annualRate / 100.0), years);
    }
}
