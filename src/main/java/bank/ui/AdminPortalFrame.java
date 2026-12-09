package bank.ui;

import bank.service.DocumentService;
import bank.service.DocumentService.AdminDocumentInfo;
import bank.service.BankingServicePortalService;
import bank.service.BankingServicePortalService.ServiceRequest;
import bank.service.CustomerQueryService;
import bank.service.CustomerQueryService.CustomerQuery;
import bank.service.EmailService;
import bank.service.LoanService;
import bank.service.LoanService.LoanApplication;
import bank.service.TransactionService;
import bank.service.TransactionService.TransactionRecord;
import bank.service.AiService;
import bank.util.DatabaseConnection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class AdminPortalFrame extends JFrame {
    private static final String ADMIN_USER = "admin";

    private final DefaultTableModel documentsTableModel;
    private final JTable documentsTable;

    private final DefaultTableModel usersTableModel;
    private final JTable usersTable;

    private final DefaultTableModel loansTableModel;
    private final JTable loansTable;

    private final DefaultTableModel serviceRequestsTableModel;
    private final JTable serviceRequestsTable;

    private final DefaultTableModel transactionsTableModel;
    private final JTable transactionsTable;

    private final DefaultTableModel queriesTableModel;
    private final JTable queriesTable;

    private final DefaultTableModel auditLogsTableModel;
    private final JTable auditLogsTable;

    private final DefaultTableModel fraudAlertsTableModel;
    private final JTable fraudAlertsTable;

    private final JButton globalOtpBypassButton;

    private final JTextArea snapshotArea;
    private final JLabel accountsCountValue;
    private final JLabel loansCountValue;
    private final JLabel servicesCountValue;
    private final JLabel transactionsCountValue;

    public AdminPortalFrame() {
        setTitle("SOUND - Admin Control Center");
        setSize(1450, 820);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        accountsCountValue = new JLabel("0");
        loansCountValue = new JLabel("0");
        servicesCountValue = new JLabel("0");
        transactionsCountValue = new JLabel("0");

        globalOtpBypassButton = new JButton("Global OTP Bypass: OFF");
        globalOtpBypassButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        globalOtpBypassButton.addActionListener(e -> toggleGlobalOtpBypass());

        String[] documentColumns = {
            "Document ID", "User ID", "Account No", "User Name",
            "File Name", "MIME Type", "Size (KB)", "Uploaded At"
        };

        documentsTableModel = new DefaultTableModel(documentColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        documentsTable = new JTable(documentsTableModel);
        documentsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        documentsTable.setRowHeight(24);
        configureDocumentColumnWidths();

        String[] userColumns = {
            "User ID", "Account No", "Aadhaar", "First Name", "Last Name",
            "Email", "Phone", "Address", "Pincode", "Balance", "OTP Bypass", "Document ID", "Document Name"
        };
        usersTableModel = new DefaultTableModel(userColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        usersTable = new JTable(usersTableModel);
        usersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        usersTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        usersTable.getColumnModel().getColumn(0).setPreferredWidth(110);
        usersTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        usersTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        usersTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        usersTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        usersTable.getColumnModel().getColumn(5).setPreferredWidth(170);
        usersTable.getColumnModel().getColumn(6).setPreferredWidth(110);
        usersTable.getColumnModel().getColumn(7).setPreferredWidth(200);
        usersTable.getColumnModel().getColumn(8).setPreferredWidth(80);
        usersTable.getColumnModel().getColumn(9).setPreferredWidth(100);
        usersTable.getColumnModel().getColumn(10).setPreferredWidth(100);
        usersTable.getColumnModel().getColumn(11).setPreferredWidth(90);
        usersTable.getColumnModel().getColumn(12).setPreferredWidth(190);

        String[] loanColumns = {
            "Loan ID", "User ID", "Account No", "Type", "Amount", "Tenure",
            "Interest %", "Document", "Purpose", "Status", "Requested At", "Processed At", "Remarks"
        };
        loansTableModel = new DefaultTableModel(loanColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        loansTable = new JTable(loansTableModel);
        loansTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loansTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        loansTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        loansTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        loansTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        loansTable.getColumnModel().getColumn(3).setPreferredWidth(130);
        loansTable.getColumnModel().getColumn(4).setPreferredWidth(100);
        loansTable.getColumnModel().getColumn(5).setPreferredWidth(80);
        loansTable.getColumnModel().getColumn(6).setPreferredWidth(90);
        loansTable.getColumnModel().getColumn(7).setPreferredWidth(180);
        loansTable.getColumnModel().getColumn(8).setPreferredWidth(220);
        loansTable.getColumnModel().getColumn(9).setPreferredWidth(100);
        loansTable.getColumnModel().getColumn(10).setPreferredWidth(170);
        loansTable.getColumnModel().getColumn(11).setPreferredWidth(170);
        loansTable.getColumnModel().getColumn(12).setPreferredWidth(220);

        String[] serviceColumns = {
            "Request ID", "User ID", "Account No", "Service", "Details", "Status",
            "Requested At", "Processed At", "Admin Remarks"
        };
        serviceRequestsTableModel = new DefaultTableModel(serviceColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        serviceRequestsTable = new JTable(serviceRequestsTableModel);
        serviceRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        serviceRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        serviceRequestsTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        serviceRequestsTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        serviceRequestsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        serviceRequestsTable.getColumnModel().getColumn(3).setPreferredWidth(200);
        serviceRequestsTable.getColumnModel().getColumn(4).setPreferredWidth(300);
        serviceRequestsTable.getColumnModel().getColumn(5).setPreferredWidth(100);
        serviceRequestsTable.getColumnModel().getColumn(6).setPreferredWidth(170);
        serviceRequestsTable.getColumnModel().getColumn(7).setPreferredWidth(170);
        serviceRequestsTable.getColumnModel().getColumn(8).setPreferredWidth(220);

        String[] txnColumns = {
            "Txn No", "From User", "From Account", "To User", "To Account", "Channel",
            "Reference", "Amount", "Remarks", "Status", "Created At"
        };
        transactionsTableModel = new DefaultTableModel(txnColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        transactionsTable = new JTable(transactionsTableModel);
        transactionsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        transactionsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        transactionsTable.getColumnModel().getColumn(0).setPreferredWidth(190);
        transactionsTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        transactionsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        transactionsTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        transactionsTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        transactionsTable.getColumnModel().getColumn(5).setPreferredWidth(90);
        transactionsTable.getColumnModel().getColumn(6).setPreferredWidth(180);
        transactionsTable.getColumnModel().getColumn(7).setPreferredWidth(90);
        transactionsTable.getColumnModel().getColumn(8).setPreferredWidth(170);
        transactionsTable.getColumnModel().getColumn(9).setPreferredWidth(90);
        transactionsTable.getColumnModel().getColumn(10).setPreferredWidth(170);

        String[] queryColumns = {
            "Query ID", "User ID", "Account No", "Subject", "Query", "Status", "Resolution", "Requested At", "Resolved At", "Resolved By"
        };
        queriesTableModel = new DefaultTableModel(queryColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        queriesTable = new JTable(queriesTableModel);
        queriesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        queriesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        queriesTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        queriesTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        queriesTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        queriesTable.getColumnModel().getColumn(3).setPreferredWidth(180);
        queriesTable.getColumnModel().getColumn(4).setPreferredWidth(260);
        queriesTable.getColumnModel().getColumn(5).setPreferredWidth(90);
        queriesTable.getColumnModel().getColumn(6).setPreferredWidth(260);
        queriesTable.getColumnModel().getColumn(7).setPreferredWidth(160);
        queriesTable.getColumnModel().getColumn(8).setPreferredWidth(160);
        queriesTable.getColumnModel().getColumn(9).setPreferredWidth(120);

        String[] auditColumns = {
            "Log ID", "Admin ID", "Target User", "Action Type", "Description", "Timestamp"
        };
        auditLogsTableModel = new DefaultTableModel(auditColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        auditLogsTable = new JTable(auditLogsTableModel);
        auditLogsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        auditLogsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        auditLogsTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        auditLogsTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        auditLogsTable.getColumnModel().getColumn(2).setPreferredWidth(110);
        auditLogsTable.getColumnModel().getColumn(3).setPreferredWidth(180);
        auditLogsTable.getColumnModel().getColumn(4).setPreferredWidth(520);
        auditLogsTable.getColumnModel().getColumn(5).setPreferredWidth(170);

        String[] fraudColumns = {
            "Alert ID", "User ID", "Account No", "Type", "Severity", "Description", "Status", "Timestamp"
        };
        fraudAlertsTableModel = new DefaultTableModel(fraudColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        fraudAlertsTable = new JTable(fraudAlertsTableModel);
        fraudAlertsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        fraudAlertsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        fraudAlertsTable.getColumnModel().getColumn(0).setPreferredWidth(100);
        fraudAlertsTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        fraudAlertsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        fraudAlertsTable.getColumnModel().getColumn(3).setPreferredWidth(180);
        fraudAlertsTable.getColumnModel().getColumn(4).setPreferredWidth(90);
        fraudAlertsTable.getColumnModel().getColumn(5).setPreferredWidth(380);
        fraudAlertsTable.getColumnModel().getColumn(6).setPreferredWidth(90);
        fraudAlertsTable.getColumnModel().getColumn(7).setPreferredWidth(160);

        styleTable(documentsTable);
        styleTable(usersTable);
        styleTable(loansTable);
        styleTable(serviceRequestsTable);
        styleTable(transactionsTable);
        styleTable(queriesTable);
        styleTable(auditLogsTable);
        styleTable(fraudAlertsTable);

        snapshotArea = new JTextArea();
        snapshotArea.setEditable(false);
        snapshotArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        snapshotArea.setBackground(Theme.COLOR_SURFACE);
        snapshotArea.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(Theme.FONT_BODY_BOLD);
        tabbedPane.addTab("Accounts", createAccountsTab());
        tabbedPane.addTab("Loans", createLoansTab());
        tabbedPane.addTab("Service Requests", createServiceRequestsTab());
        tabbedPane.addTab("Customer Queries", createQueriesTab());
        tabbedPane.addTab("Transactions", createTransactionsTab());
        tabbedPane.addTab("Fraud Alerts", createFraudAlertsTab());
        tabbedPane.addTab("Documents", createDocumentsTab());
        tabbedPane.addTab("Audit Logs", createAuditLogsTab());
        
        JScrollPane snapScroll = new JScrollPane(snapshotArea);
        snapScroll.getViewport().setBackground(Theme.COLOR_SURFACE);
        snapScroll.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        tabbedPane.addTab("Database Snapshot", snapScroll);

        JButton refreshAllButton = new JButton("Refresh All");
        styleSecondaryButton(refreshAllButton);
        refreshAllButton.addActionListener(e -> refreshAllData());

        JButton createAccountButton = new JButton("Create New Account");
        stylePrimaryButton(createAccountButton);
        createAccountButton.addActionListener(e -> new AdminCreateAccountDialog(this).setVisible(true));

        JButton backButton = new JButton("Back to Login");
        styleSecondaryButton(backButton);
        backButton.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(Theme.COLOR_BG);

        JPanel header = new JPanel(new BorderLayout(16, 16));
        header.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(0, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel heading = new JLabel("SOUND Admin Control Center");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Manage accounts, loans, security bypass settings, queries, and audit logs.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.COLOR_TEXT_SECONDARY);
        titleBlock.add(heading);
        titleBlock.add(subtitle);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionPanel.setOpaque(false);
        actionPanel.add(globalOtpBypassButton);
        actionPanel.add(refreshAllButton);
        actionPanel.add(createAccountButton);
        actionPanel.add(backButton);
        header.add(titleBlock, BorderLayout.WEST);
        header.add(actionPanel, BorderLayout.EAST);

        JPanel summaryPanel = new JPanel(new GridLayout(1, 4, 14, 14));
        summaryPanel.setOpaque(false);
        summaryPanel.add(createSummaryCard("Accounts", accountsCountValue, "Total customer profiles"));
        summaryPanel.add(createSummaryCard("Loans", loansCountValue, "Pending and active loans"));
        summaryPanel.add(createSummaryCard("Services", servicesCountValue, "Active services and requests"));
        summaryPanel.add(createSummaryCard("Transactions", transactionsCountValue, "Payment ledger entries"));

        JPanel contentCard = new JPanel(new BorderLayout());
        Theme.styleCard(contentCard);
        contentCard.add(tabbedPane, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(summaryPanel, BorderLayout.NORTH);
        body.add(contentCard, BorderLayout.CENTER);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        add(root);

        refreshAllData();
    }

    private JPanel createSummaryCard(String title, JLabel valueLabel, String description) {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        Theme.styleCard(card);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_HEADING);
        titleLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        valueLabel.setFont(Theme.FONT_FINANCE);
        valueLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel descLabel = new JLabel("<html><body style='width: 200px; color: #6B6B6B;'>" + description + "</body></html>");
        descLabel.setFont(Theme.FONT_SMALL);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(descLabel, BorderLayout.SOUTH);
        return card;
    }

    private void styleTable(JTable table) {
        Theme.styleTable(table);
    }

    private void stylePrimaryButton(JButton btn) {
        Theme.stylePrimaryButton(btn);
    }

    private void styleSecondaryButton(JButton btn) {
        Theme.styleSecondaryButton(btn);
    }

    private JPanel createAccountsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JScrollPane(usersTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Accounts");
        refreshButton.addActionListener(e -> loadUsers());

        JButton editButton = new JButton("Edit Selected Account");
        editButton.addActionListener(e -> editSelectedUserAccount());

        JButton deleteButton = new JButton("Delete Selected Account");
        deleteButton.addActionListener(e -> deleteSelectedUserAccount());

        JButton viewDocumentButton = new JButton("View Selected User Document");
        viewDocumentButton.addActionListener(e -> viewSelectedUserDocument());

        JButton sendEmailButton = new JButton("Send Email to Selected Customer");
        sendEmailButton.addActionListener(e -> sendEmailToSelectedCustomer());

        JButton cashDepositButton = new JButton("Cash Deposit to User");
        cashDepositButton.addActionListener(e -> showCashDepositDialog());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refreshButton);
        buttons.add(editButton);
        buttons.add(deleteButton);
        buttons.add(viewDocumentButton);
        buttons.add(sendEmailButton);
        buttons.add(cashDepositButton);
        panel.add(buttons, BorderLayout.NORTH);
        return panel;

    }

        private void showCashDepositDialog() {
            AdminCashDepositDialog dialog = new AdminCashDepositDialog(this);
            dialog.setVisible(true);
            if (!dialog.isConfirmed()) return;
            String userId = dialog.getUserId();
            String amountStr = dialog.getAmount();
            if (userId.isEmpty() || amountStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "User ID and amount are required.", "Input Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            double amount;
            try {
                amount = Double.parseDouble(amountStr);
                if (amount <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Enter a valid positive amount.", "Input Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                performAdminCashDeposit(userId, amount);
                JOptionPane.showMessageDialog(this, "Cash deposit successful.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadUsers();
                loadTransactions();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Deposit failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void performAdminCashDeposit(String userId, double amount) throws Exception {
            String accountNumber = null;
            String userEmail = null;
            double currentBalance = 0.0;
            try (Connection conn = bank.util.DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("SELECT account_number, email, balance FROM users WHERE user_id = ?")) {
                stmt.setString(1, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        accountNumber = rs.getString("account_number");
                        userEmail = rs.getString("email");
                        currentBalance = rs.getDouble("balance");
                    }
                }
            }
            if (accountNumber == null || accountNumber.trim().isEmpty()) {
                throw new IllegalStateException("User account not found.");
            }

            double newBalance = currentBalance + amount;
            try (Connection conn = bank.util.DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("UPDATE users SET balance = balance + ? WHERE user_id = ?")) {
                stmt.setDouble(1, amount);
                stmt.setString(2, userId);
                int updated = stmt.executeUpdate();
                if (updated == 0) throw new IllegalStateException("Failed to update balance.");
            }

            String adminUserId = getValidAdminUserId();
            String adminAccountNumber = getAccountNumberForUser(adminUserId);
            try (Connection conn = bank.util.DatabaseConnection.getConnection()) {
                TransactionService.recordAccountTransaction(
                    conn,
                    adminUserId,
                    adminAccountNumber,
                    userId,
                    accountNumber,
                    "CASH",
                    "CASH_DEPOSIT",
                    amount,
                    "Cash deposit by admin",
                    "SUCCESS"
                );
            }

            if (userEmail != null && !userEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(userEmail.trim())) {
                EmailService.sendCreditAlertEmailAsync(
                    userEmail.trim(),
                    userId,
                    accountNumber,
                    amount,
                    newBalance,
                    "CASH_DEPOSIT",
                    "Cash deposit by admin"
                );
            }
        }

    // Helper to get a valid admin user id from users table
    private String getValidAdminUserId() throws SQLException {
        try (Connection conn = bank.util.DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT user_id FROM users WHERE LOWER(email) LIKE '%admin%' OR LOWER(user_id) LIKE '%admin%' LIMIT 1");
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getString("user_id");
            }
        }
        // fallback: just pick the first user
        try (Connection conn = bank.util.DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT user_id FROM users LIMIT 1");
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getString("user_id");
            }
        }
        throw new IllegalStateException("No admin user found in users table.");
    }

    // Helper to get account number for a user
    private String getAccountNumberForUser(String userId) throws SQLException {
        try (Connection conn = bank.util.DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT account_number FROM users WHERE user_id = ?")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("account_number");
                }
            }
        }

        return null;
    }

    private JPanel createLoansTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JScrollPane(loansTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Loans");
        refreshButton.addActionListener(e -> loadLoanApplications());

        JButton approveButton = new JButton("Approve Selected Loan");
        approveButton.addActionListener(e -> processSelectedLoan(true));

        JButton rejectButton = new JButton("Reject Selected Loan");
        rejectButton.addActionListener(e -> processSelectedLoan(false));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refreshButton);
        buttons.add(approveButton);
        buttons.add(rejectButton);
        panel.add(buttons, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createDocumentsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JScrollPane(documentsTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Documents");
        refreshButton.addActionListener(e -> loadDocuments());

        JButton viewButton = new JButton("View Selected Document");
        viewButton.addActionListener(e -> viewSelectedDocument());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refreshButton);
        buttons.add(viewButton);
        panel.add(buttons, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createServiceRequestsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JScrollPane(serviceRequestsTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Requests");
        refreshButton.addActionListener(e -> loadServiceRequests());

        JButton approveButton = new JButton("Approve Service");
        approveButton.addActionListener(e -> processSelectedServiceRequest(true));

        JButton rejectButton = new JButton("Reject Service");
        rejectButton.addActionListener(e -> processSelectedServiceRequest(false));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refreshButton);
        buttons.add(approveButton);
        buttons.add(rejectButton);
        panel.add(buttons, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createTransactionsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JScrollPane(transactionsTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Transactions");
        refreshButton.addActionListener(e -> loadTransactions());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refreshButton);
        panel.add(buttons, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createQueriesTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JScrollPane(queriesTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Queries");
        refreshButton.addActionListener(e -> loadCustomerQueries());

        JButton resolveButton = new JButton("Resolve Selected Query");
        resolveButton.addActionListener(e -> resolveSelectedQuery());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refreshButton);
        buttons.add(resolveButton);
        panel.add(buttons, BorderLayout.NORTH);
        return panel;
    }

    private void configureDocumentColumnWidths() {
        documentsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        documentsTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        documentsTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        documentsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        documentsTable.getColumnModel().getColumn(3).setPreferredWidth(140);
        documentsTable.getColumnModel().getColumn(4).setPreferredWidth(220);
        documentsTable.getColumnModel().getColumn(5).setPreferredWidth(140);
        documentsTable.getColumnModel().getColumn(6).setPreferredWidth(90);
        documentsTable.getColumnModel().getColumn(7).setPreferredWidth(170);
    }

    private void refreshAllData() {
        refreshGlobalOtpBypassButton();
        loadUsers();
        loadLoanApplications();
        loadServiceRequests();
        loadCustomerQueries();
        loadTransactions();
        loadDocuments();
        loadAuditLogs();
        loadFraudAlerts();
        loadDatabaseSnapshot();
        refreshSummaryCounts();
    }

    private void refreshGlobalOtpBypassButton() {
        boolean enabled = false;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT setting_value FROM system_settings WHERE setting_key = 'global_otp_bypass'");
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                enabled = "true".equalsIgnoreCase(rs.getString("setting_value"));
            }
        } catch (SQLException ex) {
            // ignore
        }

        if (enabled) {
            globalOtpBypassButton.setText("Global OTP Bypass: ON");
            globalOtpBypassButton.setBackground(Theme.COLOR_ERROR);
            globalOtpBypassButton.setForeground(Color.WHITE);
        } else {
            globalOtpBypassButton.setText("Global OTP Bypass: OFF");
            globalOtpBypassButton.setBackground(Theme.COLOR_SUCCESS);
            globalOtpBypassButton.setForeground(Color.WHITE);
        }
    }

    private void toggleGlobalOtpBypass() {
        boolean currentlyEnabled = false;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT setting_value FROM system_settings WHERE setting_key = 'global_otp_bypass'");
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                currentlyEnabled = "true".equalsIgnoreCase(rs.getString("setting_value"));
            }
        } catch (SQLException ex) {
            // ignore
        }

        boolean newState = !currentlyEnabled;
        String valStr = newState ? "true" : "false";

        try (Connection conn = DatabaseConnection.getConnection()) {
            int updated = 0;
            try (PreparedStatement stmt = conn.prepareStatement("UPDATE system_settings SET setting_value = ? WHERE setting_key = 'global_otp_bypass'")) {
                stmt.setString(1, valStr);
                updated = stmt.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement stmt = conn.prepareStatement("INSERT INTO system_settings (setting_key, setting_value) VALUES ('global_otp_bypass', ?)")) {
                    stmt.setString(1, valStr);
                    stmt.executeUpdate();
                }
            }

            recordAuditLog("admin", null, "TOGGLE_GLOBAL_OTP_BYPASS",
                "Global OTP Bypass set to " + (newState ? "ENABLED (All users can log in without Email OTP)" : "DISABLED (Normal Email OTP required)"));

            refreshGlobalOtpBypassButton();
            JOptionPane.showMessageDialog(this,
                "Global OTP Bypass is now " + (newState ? "ENABLED.\nAll users can log in without Email OTP." : "DISABLED.\nEmail OTP is required unless bypassed per user."),
                "Global OTP Bypass Updated",
                JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to toggle Global OTP Bypass: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel createAuditLogsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JScrollPane(auditLogsTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Audit Logs");
        refreshButton.addActionListener(e -> loadAuditLogs());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refreshButton);
        panel.add(buttons, BorderLayout.NORTH);
        return panel;
    }

    private void loadAuditLogs() {
        auditLogsTableModel.setRowCount(0);
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT log_id, admin_id, target_user_id, action_type, description, created_at FROM admin_audit_logs ORDER BY log_id DESC");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                auditLogsTableModel.addRow(new Object[] {
                    rs.getInt("log_id"),
                    safe(rs.getString("admin_id")),
                    safe(rs.getString("target_user_id")),
                    safe(rs.getString("action_type")),
                    safe(rs.getString("description")),
                    safe(rs.getString("created_at"))
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load audit logs: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel createFraudAlertsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setOpaque(false);
        JScrollPane scrollPane = new JScrollPane(fraudAlertsTable);
        scrollPane.getViewport().setBackground(Theme.COLOR_SURFACE);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        panel.add(scrollPane, BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Fraud Sentry");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> loadFraudAlerts());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        actions.add(refreshButton);
        panel.add(actions, BorderLayout.NORTH);

        return panel;
    }

    private void loadFraudAlerts() {
        if (fraudAlertsTableModel == null) return;
        fraudAlertsTableModel.setRowCount(0);
        List<bank.service.FraudDetectionService.FraudAlertRecord> alerts =
            bank.service.FraudDetectionService.getSystemFraudAlerts();
        for (bank.service.FraudDetectionService.FraudAlertRecord a : alerts) {
            fraudAlertsTableModel.addRow(new Object[] {
                safe(a.alertId),
                safe(a.userId),
                safe(a.accountNumber),
                safe(a.type),
                safe(a.severity),
                safe(a.description),
                safe(a.status),
                safe(a.timestamp)
            });
        }
    }

    private void recordAuditLog(String adminId, String targetUserId, String actionType, String description) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "INSERT INTO admin_audit_logs (admin_id, target_user_id, action_type, description) VALUES (?, ?, ?, ?)")) {
            stmt.setString(1, adminId);
            stmt.setString(2, targetUserId);
            stmt.setString(3, actionType);
            stmt.setString(4, description);
            stmt.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("Failed to record admin audit log: " + ex.getMessage());
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String targetAcc = targetUserId != null ? getAccountNumberForUser(targetUserId) : "N/A";
            TransactionService.recordAccountTransaction(
                conn,
                adminId,
                "ADMIN_SYSTEM",
                targetUserId != null ? targetUserId : "SYSTEM",
                targetAcc != null ? targetAcc : "N/A",
                "ADMIN_AUDIT",
                actionType,
                0.0,
                description,
                "RECORDED"
            );
        } catch (Exception ex) {
            // ignore fallback recording error
        }
    }

    private void refreshSummaryCounts() {
        accountsCountValue.setText(String.valueOf(fetchCount("SELECT COUNT(*) FROM users")));
        loansCountValue.setText(String.valueOf(fetchCount("SELECT COUNT(*) FROM loan_applications")));
        servicesCountValue.setText(String.valueOf(fetchCount("SELECT COUNT(*) FROM active_services")));
        transactionsCountValue.setText(String.valueOf(fetchCount("SELECT COUNT(*) FROM account_transactions")));
    }

    private int fetchCount(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException ex) {
            return 0;
        }
        return 0;
    }

    private void loadUsers() {
        usersTableModel.setRowCount(0);
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT user_id, account_number, aadhaar_number, first_name, last_name, email, phone, address, pincode, balance, otp_bypass, uploaded_document_id, uploaded_document_name FROM users ORDER BY user_id");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                usersTableModel.addRow(new Object[] {
                    safe(rs.getString("user_id")),
                    safe(rs.getString("account_number")),
                    safe(rs.getString("aadhaar_number")),
                    safe(rs.getString("first_name")),
                    safe(rs.getString("last_name")),
                    safe(rs.getString("email")),
                    safe(rs.getString("phone")),
                    safe(rs.getString("address")),
                    safe(rs.getString("pincode")),
                    String.format("%.2f", rs.getDouble("balance")),
                    rs.getBoolean("otp_bypass") ? "ENABLED" : "DISABLED",
                    safe(rs.getString("uploaded_document_id")),
                    safe(rs.getString("uploaded_document_name"))
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Failed to load accounts: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void viewSelectedUserDocument() {
        int row = usersTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account first.");
            return;
        }

        String docIdValue = String.valueOf(usersTableModel.getValueAt(row, 11));
        if (docIdValue == null || docIdValue.trim().isEmpty() || "N/A".equalsIgnoreCase(docIdValue.trim())) {
            JOptionPane.showMessageDialog(this, "No uploaded document found for selected user.");
            return;
        }

        try {
            int documentId = Integer.parseInt(docIdValue.trim());
            openDocumentById(documentId);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid document ID on selected row.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void editSelectedUserAccount() {
        int row = usersTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account first.");
            return;
        }

        String userId = usersTableModel.getValueAt(row, 0).toString();
        String accountNumber = usersTableModel.getValueAt(row, 1).toString();

        String oldFirstName = safe(usersTableModel.getValueAt(row, 3).toString());
        String oldLastName = safe(usersTableModel.getValueAt(row, 4).toString());
        String oldEmail = safe(usersTableModel.getValueAt(row, 5).toString());
        String oldPhone = safe(usersTableModel.getValueAt(row, 6).toString());
        String oldAddress = safe(usersTableModel.getValueAt(row, 7).toString());
        String oldPincode = safe(usersTableModel.getValueAt(row, 8).toString());
        String oldBalanceStr = usersTableModel.getValueAt(row, 9).toString();
        String oldOtpBypassStr = usersTableModel.getValueAt(row, 10).toString();

        JTextField firstNameField = new JTextField(oldFirstName);
        JTextField lastNameField = new JTextField(oldLastName);
        JTextField emailField = new JTextField(oldEmail);
        JTextField phoneField = new JTextField(oldPhone);
        JTextField addressField = new JTextField(oldAddress);
        JTextField pincodeField = new JTextField(oldPincode);
        JTextField balanceField = new JTextField(oldBalanceStr);
        JPasswordField passwordField = new JPasswordField(20);
        JCheckBox otpBypassCheckBox = new JCheckBox("Allow Login Without Email OTP", "ENABLED".equalsIgnoreCase(oldOtpBypassStr));

        Object[] message = {
            "User ID:", userId,
            "Account Number:", accountNumber,
            "First Name:", firstNameField,
            "Last Name:", lastNameField,
            "Email:", emailField,
            "Phone:", phoneField,
            "Address:", addressField,
            "Pincode:", pincodeField,
            "Balance:", balanceField,
            "New Password (leave blank to keep unchanged):", passwordField,
            "OTP Bypass Setting:", otpBypassCheckBox
        };

        int option = JOptionPane.showConfirmDialog(
            this,
            message,
            "Edit Account - " + userId,
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        double newBalance;
        try {
            newBalance = Double.parseDouble(balanceField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Balance must be numeric.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String newFirstName = nullIfBlank(firstNameField.getText());
        String newLastName = nullIfBlank(lastNameField.getText());
        String newEmail = nullIfBlank(emailField.getText());
        String newPhone = nullIfBlank(phoneField.getText());
        String newAddress = nullIfBlank(addressField.getText());
        String newPincode = nullIfBlank(pincodeField.getText());
        String newPassword = new String(passwordField.getPassword()).trim();
        boolean newOtpBypass = otpBypassCheckBox.isSelected();

        StringBuilder changes = new StringBuilder();
        if (!oldFirstName.equals(safe(newFirstName))) changes.append("First Name: ").append(oldFirstName).append("->").append(safe(newFirstName)).append("; ");
        if (!oldLastName.equals(safe(newLastName))) changes.append("Last Name: ").append(oldLastName).append("->").append(safe(newLastName)).append("; ");
        if (!oldEmail.equals(safe(newEmail))) changes.append("Email: ").append(oldEmail).append("->").append(safe(newEmail)).append("; ");
        if (!oldPhone.equals(safe(newPhone))) changes.append("Phone: ").append(oldPhone).append("->").append(safe(newPhone)).append("; ");
        if (!oldAddress.equals(safe(newAddress))) changes.append("Address: ").append(oldAddress).append("->").append(safe(newAddress)).append("; ");
        if (!oldPincode.equals(safe(newPincode))) changes.append("Pincode: ").append(oldPincode).append("->").append(safe(newPincode)).append("; ");
        try {
            double oldBal = Double.parseDouble(oldBalanceStr);
            if (Math.abs(oldBal - newBalance) > 0.001) {
                changes.append(String.format("Balance: %.2f->%.2f; ", oldBal, newBalance));
            }
        } catch (Exception ex) {
            changes.append("Balance updated; ");
        }
        boolean oldOtpBypassBool = "ENABLED".equalsIgnoreCase(oldOtpBypassStr);
        if (oldOtpBypassBool != newOtpBypass) {
            changes.append("OTP Bypass: ").append(oldOtpBypassBool ? "ENABLED" : "DISABLED").append("->").append(newOtpBypass ? "ENABLED" : "DISABLED").append("; ");
        }
        if (!newPassword.isEmpty()) {
            changes.append("Password reset by admin; ");
        }

        if (changes.length() == 0) {
            JOptionPane.showMessageDialog(this, "No changes detected.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (!newPassword.isEmpty()) {
                try (PreparedStatement stmt = conn.prepareStatement(
                    "UPDATE users SET first_name = ?, last_name = ?, email = ?, phone = ?, address = ?, pincode = ?, balance = ?, otp_bypass = ?, password = ? WHERE user_id = ?")) {
                    stmt.setString(1, newFirstName);
                    stmt.setString(2, newLastName);
                    stmt.setString(3, newEmail);
                    stmt.setString(4, newPhone);
                    stmt.setString(5, newAddress);
                    stmt.setString(6, newPincode);
                    stmt.setDouble(7, newBalance);
                    stmt.setBoolean(8, newOtpBypass);
                    stmt.setString(9, newPassword);
                    stmt.setString(10, userId);
                    stmt.executeUpdate();
                }
            } else {
                try (PreparedStatement stmt = conn.prepareStatement(
                    "UPDATE users SET first_name = ?, last_name = ?, email = ?, phone = ?, address = ?, pincode = ?, balance = ?, otp_bypass = ? WHERE user_id = ?")) {
                    stmt.setString(1, newFirstName);
                    stmt.setString(2, newLastName);
                    stmt.setString(3, newEmail);
                    stmt.setString(4, newPhone);
                    stmt.setString(5, newAddress);
                    stmt.setString(6, newPincode);
                    stmt.setDouble(7, newBalance);
                    stmt.setBoolean(8, newOtpBypass);
                    stmt.setString(9, userId);
                    stmt.executeUpdate();
                }
            }

            recordAuditLog("admin", userId, "UPDATE_USER_ACCOUNT", changes.toString());
            JOptionPane.showMessageDialog(this, "Account updated successfully.");
            refreshAllData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to update account: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedUserAccount() {
        int row = usersTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account first.");
            return;
        }

        String userId = usersTableModel.getValueAt(row, 0).toString();
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Delete account for user " + userId + "?\nThis action cannot be undone.",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            stmt.setString(1, userId);
            int deleted = stmt.executeUpdate();
            if (deleted > 0) {
                recordAuditLog("admin", userId, "DELETE_USER_ACCOUNT", "Deleted account for user " + userId);
                JOptionPane.showMessageDialog(this, "Account deleted successfully.");
                refreshAllData();
            } else {
                JOptionPane.showMessageDialog(this, "User not found.");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to delete account: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sendEmailToSelectedCustomer() {
        int row = usersTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account first.");
            return;
        }

        String userId = String.valueOf(usersTableModel.getValueAt(row, 0));
        String email = String.valueOf(usersTableModel.getValueAt(row, 5));
        String fullName = (String.valueOf(usersTableModel.getValueAt(row, 3)) + " " + String.valueOf(usersTableModel.getValueAt(row, 4))).trim();

        if (email == null || email.trim().isEmpty() || "N/A".equalsIgnoreCase(email.trim())) {
            JOptionPane.showMessageDialog(this, "Selected customer does not have a valid email address.", "Missing Email", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JTextField subjectField = new JTextField("Important Update from Bank");
        JTextArea bodyArea = new JTextArea(10, 40);
        bodyArea.setLineWrap(true);
        bodyArea.setWrapStyleWord(true);
        bodyArea.setText("Dear " + (fullName.isEmpty() ? "Customer" : fullName) + ",\n\n");
        JScrollPane bodyScroll = new JScrollPane(bodyArea);

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel top = new JPanel(new GridLayout(0, 1, 6, 6));
        top.add(new JLabel("To: " + email));
        top.add(new JLabel("User ID: " + userId));
        top.add(new JLabel("Subject:"));
        top.add(subjectField);
        panel.add(top, BorderLayout.NORTH);
        panel.add(bodyScroll, BorderLayout.CENTER);

        int result = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Send Email to Customer",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String subject = subjectField.getText() == null ? "" : subjectField.getText().trim();
        String body = bodyArea.getText() == null ? "" : bodyArea.getText().trim();

        if (subject.isEmpty() || body.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Subject and message body are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            EmailService.sendTransactionEmail(email.trim(), subject, body);
            JOptionPane.showMessageDialog(this, "Email sent successfully to " + email + ".", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to send email: " + ex.getMessage(), "Email Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadLoanApplications() {
        loansTableModel.setRowCount(0);
        try {
            List<LoanApplication> loans = LoanService.getAllLoanApplications();
            for (LoanApplication loan : loans) {
                loansTableModel.addRow(new Object[] {
                    loan.loanId,
                    safe(loan.userId),
                    safe(loan.accountNumber),
                    safe(loan.loanType),
                    String.format("%.2f", loan.loanAmount),
                    loan.tenureMonths,
                    String.format("%.2f", loan.interestRate),
                    safe(loan.loanDocumentName),
                    safe(loan.purpose),
                    safe(loan.status),
                    loan.requestedAt,
                    loan.processedAt,
                    safe(loan.adminRemarks)
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load loans: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void processSelectedLoan(boolean approve) {
        int row = loansTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a loan application first.");
            return;
        }

        int loanId = Integer.parseInt(loansTableModel.getValueAt(row, 0).toString());
        String status = loansTableModel.getValueAt(row, 9).toString();
        if (!"PENDING".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only pending applications can be processed.");
            return;
        }

        String remarks = JOptionPane.showInputDialog(
            this,
            approve ? "Approval remarks (optional):" : "Rejection reason (optional):",
            approve ? "Approve Loan" : "Reject Loan",
            JOptionPane.QUESTION_MESSAGE
        );

        if (remarks == null) {
            return;
        }

        try {
            if (approve) {
                LoanService.approveLoan(loanId, ADMIN_USER, remarks.trim());
                JOptionPane.showMessageDialog(this, "Loan approved. Amount credited to customer account automatically.");
            } else {
                LoanService.rejectLoan(loanId, ADMIN_USER, remarks.trim());
                JOptionPane.showMessageDialog(this, "Loan rejected.");
            }
            refreshAllData();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Loan Already Processed", JOptionPane.WARNING_MESSAGE);
            refreshAllData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to process loan: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadServiceRequests() {
        serviceRequestsTableModel.setRowCount(0);
        try {
            List<ServiceRequest> requests = BankingServicePortalService.getAllRequests();
            for (ServiceRequest request : requests) {
                serviceRequestsTableModel.addRow(new Object[] {
                    request.requestId,
                    safe(request.userId),
                    safe(request.accountNumber),
                    safe(request.serviceName),
                    safe(request.requestDetails),
                    safe(request.status),
                    request.requestedAt,
                    request.processedAt,
                    safe(request.adminRemarks)
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load service requests: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void processSelectedServiceRequest(boolean approve) {
        int row = serviceRequestsTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a service request first.");
            return;
        }

        int requestId = Integer.parseInt(serviceRequestsTableModel.getValueAt(row, 0).toString());
        String status = serviceRequestsTableModel.getValueAt(row, 5).toString();
        if (!"PENDING".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only pending service requests can be processed.");
            return;
        }

        String remarks = JOptionPane.showInputDialog(
            this,
            approve ? "Approval remarks (optional):" : "Rejection reason (optional):",
            approve ? "Approve Service Request" : "Reject Service Request",
            JOptionPane.QUESTION_MESSAGE
        );

        if (remarks == null) {
            return;
        }

        try {
            if (approve) {
                BankingServicePortalService.approveRequest(requestId, ADMIN_USER, remarks.trim());
                JOptionPane.showMessageDialog(this, "Service request approved and activated.");
            } else {
                BankingServicePortalService.rejectRequest(requestId, ADMIN_USER, remarks.trim());
                JOptionPane.showMessageDialog(this, "Service request rejected.");
            }
            refreshAllData();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Already Processed", JOptionPane.WARNING_MESSAGE);
            refreshAllData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to process service request: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDocuments() {
        documentsTableModel.setRowCount(0);
        try {
            List<AdminDocumentInfo> docs = DocumentService.getAllDocumentsForAdmin();
            for (AdminDocumentInfo doc : docs) {
                documentsTableModel.addRow(new Object[] {
                    doc.documentId,
                    safe(doc.userId),
                    safe(doc.accountNumber),
                    safe(doc.userName),
                    safe(doc.fileName),
                    safe(doc.mimeType),
                    String.format("%.2f", doc.fileSize / 1024.0),
                    doc.uploadedAt
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Failed to load uploaded documents: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadTransactions() {
        transactionsTableModel.setRowCount(0);
        try {
            List<TransactionRecord> records = TransactionService.getAllTransactions();
            for (TransactionRecord record : records) {
                transactionsTableModel.addRow(new Object[] {
                    safe(record.transactionNo),
                    safe(record.fromUserId),
                    safe(record.fromAccountNumber),
                    safe(record.toUserId),
                    safe(record.toAccountNumber),
                    safe(record.channel),
                    safe(record.referenceValue),
                    String.format("%.2f", record.amount),
                    safe(record.remarks),
                    safe(record.status),
                    record.createdAt
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load transactions: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadCustomerQueries() {
        queriesTableModel.setRowCount(0);
        try {
            List<CustomerQuery> queries = CustomerQueryService.getAllQueries();
            for (CustomerQuery query : queries) {
                queriesTableModel.addRow(new Object[] {
                    query.queryId,
                    safe(query.userId),
                    safe(query.accountNumber),
                    safe(query.subject),
                    safe(query.queryText),
                    safe(query.status),
                    safe(query.resolutionText),
                    query.requestedAt,
                    query.resolvedAt,
                    safe(query.resolvedBy)
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load customer queries: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resolveSelectedQuery() {
        int row = queriesTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a customer query first.");
            return;
        }

        int queryId = Integer.parseInt(queriesTableModel.getValueAt(row, 0).toString());
        String subject = String.valueOf(queriesTableModel.getValueAt(row, 3));
        String queryText = String.valueOf(queriesTableModel.getValueAt(row, 4));
        String status = String.valueOf(queriesTableModel.getValueAt(row, 5));
        if (!"OPEN".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only OPEN queries can be resolved.");
            return;
        }

        JTextArea resolutionArea = new JTextArea(8, 45);
        resolutionArea.setLineWrap(true);
        resolutionArea.setWrapStyleWord(true);

        JButton aiDraftButton = new JButton("🤖 Auto-Draft AI Response");
        aiDraftButton.addActionListener(e -> {
            aiDraftButton.setEnabled(false);
            aiDraftButton.setText("Drafting AI Response...");
            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() {
                    return new AiService().generateSupportResponse(subject, queryText);
                }

                @Override
                protected void done() {
                    try {
                        resolutionArea.setText(get());
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(AdminPortalFrame.this, "Failed to draft response: " + ex.getMessage());
                    } finally {
                        aiDraftButton.setEnabled(true);
                        aiDraftButton.setText("🤖 Auto-Draft AI Response");
                    }
                }
            }.execute();
        });

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JLabel("Resolution response for Query #" + queryId + ":"), BorderLayout.NORTH);
        panel.add(new JScrollPane(resolutionArea), BorderLayout.CENTER);
        panel.add(aiDraftButton, BorderLayout.SOUTH);

        int option = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Enter Resolution for Query #" + queryId,
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String resolution = resolutionArea.getText() == null ? "" : resolutionArea.getText().trim();
        if (resolution.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Resolution text is required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            CustomerQueryService.resolveQuery(queryId, ADMIN_USER, resolution);
            JOptionPane.showMessageDialog(this, "Query resolved and resolution email sent to customer.");
            loadCustomerQueries();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
            loadCustomerQueries();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to resolve query: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void viewSelectedDocument() {
        int row = documentsTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a document first.");
            return;
        }

        int documentId = Integer.parseInt(documentsTableModel.getValueAt(row, 0).toString());

        openDocumentById(documentId);
    }

    private void openDocumentById(int documentId) {

        try {
            byte[] content = DocumentService.getDocumentContent(documentId);
            DocumentService.DocumentInfo info = DocumentService.getDocumentInfo(documentId);

            if (content == null || info == null) {
                JOptionPane.showMessageDialog(this, "Could not read selected document content.");
                return;
            }

            String extension = inferExtension(info.mimeType, info.fileName);
            Path tempFile = Files.createTempFile("bank-document-" + documentId + "-", extension);
            Files.write(tempFile, content);

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(tempFile.toFile());
            } else {
                JOptionPane.showMessageDialog(this,
                    "Desktop open is not supported on this machine. File saved at:\n" + tempFile,
                    "Document Saved",
                    JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException | IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Failed to open document: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDatabaseSnapshot() {
        StringBuilder snapshot = new StringBuilder();
        snapshot.append("BANK DATABASE SNAPSHOT\n");
        snapshot.append("======================\n\n");
        snapshot.append("Accounts Table (users)\n");
        snapshot.append("----------------------\n");
        appendCount(snapshot, "SELECT COUNT(*) FROM users", "Total Accounts");
        appendCount(snapshot, "SELECT COUNT(*) FROM users WHERE aadhaar_number IS NOT NULL", "Accounts with Aadhaar");
        snapshot.append("\n");
        snapshot.append("Loan Applications Table (loan_applications)\n");
        snapshot.append("------------------------------------------\n");
        appendCount(snapshot, "SELECT COUNT(*) FROM loan_applications", "Total Loan Applications");
        appendCount(snapshot, "SELECT COUNT(*) FROM loan_applications WHERE status = 'PENDING'", "Pending Loans");
        appendCount(snapshot, "SELECT COUNT(*) FROM loan_applications WHERE status = 'APPROVED'", "Approved Loans");
        appendCount(snapshot, "SELECT COUNT(*) FROM loan_applications WHERE status = 'REJECTED'", "Rejected Loans");
        snapshot.append("\n");
        snapshot.append("Service Requests (service_requests)\n");
        snapshot.append("----------------------------------\n");
        appendCount(snapshot, "SELECT COUNT(*) FROM service_requests", "Total Service Requests");
        appendCount(snapshot, "SELECT COUNT(*) FROM service_requests WHERE status = 'PENDING'", "Pending Service Requests");
        appendCount(snapshot, "SELECT COUNT(*) FROM active_services", "Active Services");
        appendCount(snapshot, "SELECT COUNT(*) FROM rd_accounts", "Active RD Accounts");
        appendCount(snapshot, "SELECT COUNT(*) FROM fd_accounts", "Active FD Accounts");
        appendCount(snapshot, "SELECT COUNT(*) FROM demat_accounts", "Active Demat Accounts");
        appendCount(snapshot, "SELECT COUNT(*) FROM customer_queries", "Total Customer Queries");
        appendCount(snapshot, "SELECT COUNT(*) FROM customer_queries WHERE status = 'OPEN'", "Open Customer Queries");
        appendCount(snapshot, "SELECT COUNT(*) FROM customer_queries WHERE status = 'RESOLVED'", "Resolved Customer Queries");
        snapshot.append("\n");
        snapshot.append("Transactions (account_transactions)\n");
        snapshot.append("-----------------------------------\n");
        appendCount(snapshot, "SELECT COUNT(*) FROM account_transactions", "Total Transactions");
        appendCount(snapshot, "SELECT COUNT(*) FROM account_transactions WHERE status = 'SUCCESS'", "Successful Transactions");
        snapshot.append("\n");
        snapshot.append("Documents Table (documents)\n");
        snapshot.append("--------------------------\n");
        appendCount(snapshot, "SELECT COUNT(*) FROM documents", "Total Uploaded Documents");

        snapshotArea.setText(snapshot.toString());
    }

    private void appendCount(StringBuilder target, String sql, String label) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                target.append(String.format("%-30s : %d%n", label, rs.getInt(1)));
            }
        } catch (SQLException ex) {
            target.append(label).append(" : ERROR - ").append(ex.getMessage()).append('\n');
        }
    }

    private String inferExtension(String mimeType, String fileName) {
        if (fileName != null && fileName.contains(".")) {
            return fileName.substring(fileName.lastIndexOf('.'));
        }
        if (mimeType == null) {
            return ".bin";
        }
        if (mimeType.contains("pdf")) return ".pdf";
        if (mimeType.contains("jpeg")) return ".jpg";
        if (mimeType.contains("png")) return ".png";
        if (mimeType.contains("gif")) return ".gif";
        if (mimeType.contains("xml")) return ".xml";
        if (mimeType.contains("msword")) return ".doc";
        if (mimeType.contains("officedocument")) return ".docx";
        return ".bin";
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty() ? "N/A" : value;
    }

    private String nullIfBlank(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim();
        if (cleaned.isEmpty() || "N/A".equalsIgnoreCase(cleaned)) {
            return null;
        }
        return cleaned;
    }
}
