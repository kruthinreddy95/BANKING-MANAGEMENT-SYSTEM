package bank.ui;

import bank.service.BankingServicePortalService;
import bank.service.LockerService;
import bank.service.LockerService.LockerInfo;
import bank.util.DatabaseConnection;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SaveMenuFrame extends JFrame {
    private final String userId;
    private final JFrame previousFrame;

    public SaveMenuFrame(String userId) {
        this(userId, null);
    }

    public SaveMenuFrame(String userId, JFrame previousFrame) {
        this.userId = userId;
        this.previousFrame = previousFrame;
        setTitle("Deposits & Services");
        setSize(1120, 680);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        if (this.previousFrame != null) {
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    SaveMenuFrame.this.previousFrame.setVisible(true);
                }
            });
        }

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(new Color(247, 245, 252));

        JPanel header = new JPanel(new BorderLayout(10, 10));
        header.setOpaque(false);
        JLabel heading = new JLabel("Deposits and Banking Services");
        heading.setFont(new Font("SansSerif", Font.BOLD, 24));
        JLabel subtitle = new JLabel("Create FD/RD, view account details, or open the full services catalog.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(new Color(95, 95, 115));
        JPanel titleBlock = new JPanel(new GridLayout(0, 1, 0, 4));
        titleBlock.setOpaque(false);
        titleBlock.add(heading);
        titleBlock.add(subtitle);
        header.add(titleBlock, BorderLayout.WEST);

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> {
            if (SaveMenuFrame.this.previousFrame != null) {
                SaveMenuFrame.this.previousFrame.setVisible(true);
            }
            dispose();
        });
        JPanel backPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        backPanel.setOpaque(false);
        backPanel.add(backButton);
        header.add(backPanel, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(0, 3, 14, 14));
        cards.setOpaque(false);
        cards.add(createActionCard("Fixed Deposit", "Open a lump-sum deposit with tenure-based maturity.", "Open FD", e -> openFixedDeposit()));
        cards.add(createActionCard("Recurring Deposit", "Save every month and lock in a planned maturity value.", "Open RD", e -> openRecurringDeposit()));
        cards.add(createActionCard("Digital Services", "Browse FD, UPI activation, demat, insurance, and more.", "Open Services", e -> openDigitalServices()));
        cards.add(createActionCard("Account Details", "View account number, balance, and card information.", "View Details", e -> showAccountDetails()));
        cards.add(createActionCard("Open Locker", "Pick SMALL/MEDIUM/LARGE locker plan with displayed annual charges.", "Open Locker", e -> openLockerDialog()));
        cards.add(createActionCard("Manage Locker", "Upgrade or downgrade locker plan. Only one locker per account.", "Manage Locker", e -> manageLockerDialog()));
        cards.add(createActionCard("My Holdings", "View active FD/RD, lockers, and demat account in one place.", "View Holdings", e -> showHoldingsSummary()));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT));
        footer.setOpaque(false);
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> JOptionPane.showMessageDialog(this, "The deposit and service cards are ready.", "Status", JOptionPane.INFORMATION_MESSAGE));
        footer.add(refreshButton);

        root.add(header, BorderLayout.NORTH);
        root.add(cards, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        add(root);
    }

    private JPanel createActionCard(String title, String subtitle, String actionText, java.awt.event.ActionListener listener) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(222, 214, 236), 1, true),
            BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        card.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        JLabel subtitleLabel = new JLabel("<html><body style='width: 220px;'>" + subtitle + "</body></html>");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitleLabel.setForeground(new Color(92, 92, 110));

        JButton actionButton = new JButton(actionText);
        actionButton.addActionListener(listener);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(subtitleLabel, BorderLayout.CENTER);
        card.add(actionButton, BorderLayout.SOUTH);
        return card;
    }

    private void openFixedDeposit() {
        JTextField amountField = new JTextField();
        JTextField tenureField = new JTextField();
        Object[] message = {
            "Deposit Amount:", amountField,
            "Tenure (months):", tenureField
        };

        int confirm = JOptionPane.showConfirmDialog(this, message, "Open FD Request", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (confirm != JOptionPane.OK_OPTION) {
            return;
        }

        String details = "lumpsumAmount=" + amountField.getText().trim() + ";tenureMonths=" + tenureField.getText().trim() + ";source=SaveMenu";
        submitServiceRequest("FD_ACCOUNT", details, "FD service activated successfully. Email notification sent.");
    }

    private void openRecurringDeposit() {
        JTextField monthlyAmountField = new JTextField();
        JTextField tenureField = new JTextField();
        Object[] message = {
            "Monthly Amount:", monthlyAmountField,
            "Tenure (months):", tenureField
        };

        int confirm = JOptionPane.showConfirmDialog(this, message, "Open RD Request", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (confirm != JOptionPane.OK_OPTION) {
            return;
        }

        String details = "monthlyDeposit=" + monthlyAmountField.getText().trim() + ";tenureMonths=" + tenureField.getText().trim() + ";source=SaveMenu";
        submitServiceRequest("RD_ACCOUNT", details, "RD service activated successfully. Email notification sent.");
    }

    private void openDigitalServices() {
        openChildFrame(new BankingServicesFrame(userId, this));
    }

    private void openChildFrame(JFrame frame) {
        setVisible(false);
        frame.setVisible(true);
    }

    private void submitServiceRequest(String serviceCode, String details, String successMessage) {
        try {
            BankingServicePortalService.submitServiceRequest(userId, serviceCode, details);
            JOptionPane.showMessageDialog(this, successMessage, "Submitted", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not submit request: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showAccountDetails() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT account_number, balance, debit_card, cvv, card_expiry, upi_id FROM users WHERE user_id = ?")) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String accountNumber = rs.getString("account_number");
                double balance = rs.getDouble("balance");
                String cardNumber = rs.getString("debit_card");
                String cardCVV = rs.getString("cvv");
                String cardExpiry = rs.getString("card_expiry");
                String upiId = rs.getString("upi_id");

                String details = String.format(
                    "Account Number: %s\nBalance: ₹%.2f\nUPI ID: %s\nCard Number: %s\nCVV: %s\nCard Expiry: %s",
                    accountNumber,
                    balance,
                    upiId,
                    cardNumber,
                    cardCVV,
                    cardExpiry
                );
                JOptionPane.showMessageDialog(this, details, "Account Details", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "No account details found.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error fetching account details: " + ex.getMessage());
        }
    }

    private void openLockerDialog() {
        JComboBox<String> lockerTypeBox = new JComboBox<>(new String[] {"SMALL", "MEDIUM", "LARGE"});
        JLabel chargeLabel = new JLabel();

        lockerTypeBox.addActionListener(e -> updateLockerChargeLabel(chargeLabel, String.valueOf(lockerTypeBox.getSelectedItem())));
        updateLockerChargeLabel(chargeLabel, "SMALL");

        Object[] message = {
            "Select Locker Type:", lockerTypeBox,
            chargeLabel,
            "Note: Each customer can have only one locker."
        };

        int option = JOptionPane.showConfirmDialog(this, message, "Open Locker", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String lockerType = String.valueOf(lockerTypeBox.getSelectedItem());
        String details = "lockerType=" + lockerType + ";source=SaveMenu";
        try {
            BankingServicePortalService.submitServiceRequest(userId, "LOCKER_FACILITY", details);
            JOptionPane.showMessageDialog(this,
                "Locker opened successfully.\nType: " + lockerType + "\nStatus: ACTIVE",
                "Locker Activated",
                JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Locker", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not open locker: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void manageLockerDialog() {
        try {
            LockerInfo locker = LockerService.getLocker(userId);
            if (locker == null) {
                JOptionPane.showMessageDialog(this,
                    "No locker found. Please open a locker first.",
                    "Locker Management",
                    JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            JComboBox<String> lockerTypeBox = new JComboBox<>(new String[] {"SMALL", "MEDIUM", "LARGE"});
            lockerTypeBox.setSelectedItem(locker.lockerType);

            JLabel currentLabel = new JLabel(String.format("Current: %s (Rs %.2f/year)", locker.lockerType, locker.annualFee));
            JLabel newChargeLabel = new JLabel();
            JLabel diffLabel = new JLabel();

            lockerTypeBox.addActionListener(e -> updateLockerManagementLabels(newChargeLabel, diffLabel, locker.annualFee, String.valueOf(lockerTypeBox.getSelectedItem())));
            updateLockerManagementLabels(newChargeLabel, diffLabel, locker.annualFee, String.valueOf(lockerTypeBox.getSelectedItem()));

            Object[] message = {
                "Locker Number: " + locker.lockerNumber,
                currentLabel,
                "Select New Type:", lockerTypeBox,
                newChargeLabel,
                diffLabel
            };

            int option = JOptionPane.showConfirmDialog(this, message, "Manage Locker Plan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (option != JOptionPane.OK_OPTION) {
                return;
            }

            LockerInfo updated = LockerService.changeLockerType(userId, String.valueOf(lockerTypeBox.getSelectedItem()));
            JOptionPane.showMessageDialog(this,
                String.format("Locker plan updated successfully.\nNew Type: %s\nAnnual Charge: Rs %.2f", updated.lockerType, updated.annualFee),
                "Locker Updated",
                JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Locker Management", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not update locker: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateLockerChargeLabel(JLabel chargeLabel, String lockerType) {
        double charge = BankingServicePortalService.getLockerAnnualFee(lockerType);
        chargeLabel.setText(String.format("Annual charge: Rs %.2f", charge));
    }

    private void updateLockerManagementLabels(JLabel newChargeLabel, JLabel diffLabel, double currentCharge, String lockerType) {
        double newCharge = BankingServicePortalService.getLockerAnnualFee(lockerType);
        double difference = newCharge - currentCharge;
        newChargeLabel.setText(String.format("New annual charge: Rs %.2f", newCharge));
        if (difference > 0) {
            diffLabel.setText(String.format("Additional debit now: Rs %.2f", difference));
        } else if (difference < 0) {
            diffLabel.setText(String.format("Credit back now: Rs %.2f", Math.abs(difference)));
        } else {
            diffLabel.setText("No charge difference.");
        }
    }

    private void showHoldingsSummary() {
        StringBuilder summary = new StringBuilder();

        try (Connection conn = DatabaseConnection.getConnection()) {
            appendFdSummary(conn, summary);
            appendRdSummary(conn, summary);
            appendLockerSummary(conn, summary);
            appendDematSummary(conn, summary);

            if (summary.length() == 0) {
                summary.append("No holdings found yet.");
            }

            JTextArea area = new JTextArea(summary.toString());
            area.setEditable(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setCaretPosition(0);
            area.setFont(new Font("SansSerif", Font.PLAIN, 13));
            JScrollPane scrollPane = new JScrollPane(area);
            scrollPane.setPreferredSize(new Dimension(640, 420));

            JOptionPane.showMessageDialog(this, scrollPane, "My Holdings", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error fetching holdings: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void appendFdSummary(Connection conn, StringBuilder summary) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
            "SELECT deposit_amount, tenure_months, interest_rate, estimated_maturity, opened_at FROM fd_accounts WHERE user_id = ? AND status = 'ACTIVE' ORDER BY opened_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    summary.append("FD Accounts\n");
                    do {
                        summary.append(String.format(
                            "- Amount: Rs %.2f | Tenure: %d months | Rate: %.2f%% | Estimated Maturity: Rs %.2f | Opened: %s%n",
                            rs.getDouble("deposit_amount"),
                            rs.getInt("tenure_months"),
                            rs.getDouble("interest_rate"),
                            rs.getDouble("estimated_maturity"),
                            rs.getTimestamp("opened_at")
                        ));
                    } while (rs.next());
                    summary.append("\n");
                }
            }
        }
    }

    private void appendRdSummary(Connection conn, StringBuilder summary) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
            "SELECT monthly_deposit, tenure_months, interest_rate, estimated_maturity, opened_at FROM rd_accounts WHERE user_id = ? AND status = 'ACTIVE' ORDER BY opened_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    summary.append("RD Accounts\n");
                    do {
                        summary.append(String.format(
                            "- Monthly: Rs %.2f | Tenure: %d months | Rate: %.2f%% | Estimated Maturity: Rs %.2f | Opened: %s%n",
                            rs.getDouble("monthly_deposit"),
                            rs.getInt("tenure_months"),
                            rs.getDouble("interest_rate"),
                            rs.getDouble("estimated_maturity"),
                            rs.getTimestamp("opened_at")
                        ));
                    } while (rs.next());
                    summary.append("\n");
                }
            }
        }
    }

    private void appendLockerSummary(Connection conn, StringBuilder summary) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
            "SELECT locker_number, locker_type, annual_fee, status, created_at FROM lockers WHERE user_id = ? ORDER BY created_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    summary.append("Lockers\n");
                    do {
                        summary.append("- Locker No: ").append(rs.getString("locker_number"))
                            .append(" | Type: ").append(rs.getString("locker_type"))
                            .append(" | Annual Fee: Rs ").append(String.format("%.2f", rs.getDouble("annual_fee")))
                            .append(" | Status: ").append(rs.getString("status"))
                            .append(" | Allocated: ").append(rs.getTimestamp("created_at")).append("\n");
                    } while (rs.next());
                    summary.append("\n");
                }
            }
        }
    }

    private void appendDematSummary(Connection conn, StringBuilder summary) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
            "SELECT dp_id, bo_id, broker_name, opened_at FROM demat_accounts WHERE user_id = ? AND status = 'ACTIVE' ORDER BY opened_at DESC")) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    summary.append("Demat Accounts\n");
                    do {
                        summary.append("- DP ID: ").append(rs.getString("dp_id"))
                            .append(" | BO ID: ").append(rs.getString("bo_id"))
                            .append(" | Broker: ").append(rs.getString("broker_name"))
                            .append(" | Opened: ").append(rs.getTimestamp("opened_at")).append("\n");
                    } while (rs.next());
                    summary.append("\n");
                }
            }
        }
    }
}
