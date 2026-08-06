package bank.ui;

import bank.util.DatabaseConnection;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class MainMenuFrame extends JFrame {
    private final String userId;
    private JLabel balanceLabel;
    private Timer balanceRefreshTimer;

    public MainMenuFrame(String userId) {
        this.userId = userId;
        setTitle("Banking Dashboard");
        setSize(1120, 720);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(new Color(246, 243, 252));

        root.add(createHeaderPanel(), BorderLayout.NORTH);
        root.add(createMenuPanel(), BorderLayout.CENTER);
        add(root);

        loadUserDetails();
        startAutoBalanceRefresh();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                stopAutoBalanceRefresh();
            }
        });
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(16, 16));
        header.setOpaque(false);

        JPanel copy = new JPanel(new GridLayout(0, 1, 0, 4));
        copy.setOpaque(false);
        JLabel title = new JLabel("Welcome back");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        JLabel subtitle = new JLabel("Move between payments, deposits, investments, and support.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(new Color(95, 95, 115));
        copy.add(title);
        copy.add(subtitle);

        JPanel balanceCard = new JPanel(new BorderLayout(8, 8));
        balanceCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 210, 238), 1, true),
            BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));
        balanceCard.setBackground(Color.WHITE);

        balanceLabel = new JLabel("Balance: Loading...");
        balanceLabel.setFont(new Font("SansSerif", Font.BOLD, 18));

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> logout());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton refreshButton = new JButton("Refresh Balance");
        refreshButton.addActionListener(e -> loadUserDetails());
        actions.add(refreshButton);
        actions.add(logoutButton);

        balanceCard.add(balanceLabel, BorderLayout.NORTH);
        balanceCard.add(actions, BorderLayout.SOUTH);

        header.add(copy, BorderLayout.WEST);
        header.add(balanceCard, BorderLayout.EAST);
        return header;
    }

    private JPanel createMenuPanel() {
        JPanel menuPanel = new JPanel(new GridLayout(0, 3, 14, 14));
        menuPanel.setOpaque(false);

        menuPanel.add(createFeatureCard("Pay", "UPI, transfer, and card payments.", e -> showPayMenu()));
        menuPanel.add(createFeatureCard("Save", "Create FD/RD and manage deposits.", e -> showSaveMenu()));
        menuPanel.add(createFeatureCard("Invest", "Demat and mutual fund services.", e -> showInvestMenu()));
        menuPanel.add(createFeatureCard("Borrow", "Loans and repayment options.", e -> showBorrowMenu()));
        menuPanel.add(createFeatureCard("Profile", "View account and card details.", e -> showProfile()));
        menuPanel.add(createFeatureCard("Support", "Raise customer queries.", e -> showQueryMenu()));
        menuPanel.add(createFeatureCard("Refresh", "Reload the latest balance.", e -> loadUserDetails()));

        return menuPanel;
    }

    private JPanel createFeatureCard(String title, String subtitle, java.awt.event.ActionListener listener) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(222, 214, 236), 1, true),
            BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        card.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        JLabel subtitleLabel = new JLabel("<html><body style='width: 180px;'>" + subtitle + "</body></html>");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitleLabel.setForeground(new Color(92, 92, 110));

        JButton actionButton = new JButton("Open");
        actionButton.addActionListener(listener);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(subtitleLabel, BorderLayout.CENTER);
        card.add(actionButton, BorderLayout.SOUTH);
        return card;
    }

    private void loadUserDetails() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                "SELECT balance FROM users WHERE user_id = ?")) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double balance = rs.getDouble("balance");
                balanceLabel.setText(String.format("Balance: ₹%.2f", balance));
            } else {
                balanceLabel.setText("Balance: N/A");
                JOptionPane.showMessageDialog(this, "User not found. Please login again.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            balanceLabel.setText("Balance: N/A");
            JOptionPane.showMessageDialog(this, "Error loading user details: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void logout() {
        new LoginFrame().setVisible(true);
        this.dispose();
    }

    private void showPayMenu() {
        openChildFrame(new PayMenuFrame(userId, this));
    }

    private void showSaveMenu() {
        openChildFrame(new SaveMenuFrame(userId, this));
    }

    private void showInvestMenu() {
        openChildFrame(new InvestMenuFrame(userId, this));
    }

    private void showBorrowMenu() {
        openChildFrame(new BorrowMenuFrame(userId, this));
    }

    private void showQueryMenu() {
        openChildFrame(new CustomerQueryFrame(userId, this));
    }

    private void showProfile() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                "SELECT first_name, last_name, email, phone, date_of_birth, gender, nationality, address, pincode, district, state, user_id, account_number, balance, debit_card, card_expiry, cvv, upi_id " +
                "FROM users WHERE user_id = ?")) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String firstName = rs.getString("first_name");
                String lastName = rs.getString("last_name");
                String email = rs.getString("email");
                String phone = rs.getString("phone");
                String dateOfBirth = rs.getString("date_of_birth");
                String gender = rs.getString("gender");
                String nationality = rs.getString("nationality");
                String address = rs.getString("address");
                String pincode = rs.getString("pincode");
                String district = rs.getString("district");
                String state = rs.getString("state");
                String profileUserId = rs.getString("user_id");
                String accountNumber = rs.getString("account_number");
                double balance = rs.getDouble("balance");
                String cardNumber = rs.getString("debit_card");
                String cardCVV = rs.getString("cvv");
                String cardExpiry = rs.getString("card_expiry");
                String upiId = rs.getString("upi_id");
                String holdingsSummary = buildHoldingsSummary(conn);

                String cardLast4 = (cardNumber != null && cardNumber.length() >= 4) ? cardNumber.substring(cardNumber.length() - 4) : "N/A";
                String profileInfo = String.format(
                    "First Name: %s\nLast Name: %s\nEmail: %s\nPhone: %s\nDate Of Birth: %s\nGender: %s\nNationality: %s\nAddress: %s\nPincode: %s\nDistrict: %s\nState: %s\nUser Id: %s\nAccount Number: %s\nUPI ID: %s\nBalance: ₹%.2f\nCard Number: **** **** **** %s\nCVV: %s\nExpiry Date: %s\n\nHoldings\n%s",
                    firstName, lastName, email, phone, dateOfBirth, gender, nationality, address, pincode, district, state, profileUserId, accountNumber, upiId, balance, cardLast4, cardCVV, cardExpiry, holdingsSummary
                );
                JOptionPane.showMessageDialog(this, profileInfo, "Profile Information", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "No account information found.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading profile: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String buildHoldingsSummary(Connection conn) throws SQLException {
        int fdCount = fetchCount(conn, "SELECT COUNT(*) FROM fd_accounts WHERE user_id = ? AND status = 'ACTIVE'");
        int rdCount = fetchCount(conn, "SELECT COUNT(*) FROM rd_accounts WHERE user_id = ? AND status = 'ACTIVE'");
        int lockerCount = fetchCount(conn, "SELECT COUNT(*) FROM lockers WHERE user_id = ?");
        int dematCount = fetchCount(conn, "SELECT COUNT(*) FROM demat_accounts WHERE user_id = ? AND status = 'ACTIVE'");
        return String.format("FD: %d | RD: %d | Lockers: %d | Demat: %d", fdCount, rdCount, lockerCount, dematCount);
    }

    private int fetchCount(Connection conn, String sql) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void openChildFrame(JFrame frame) {
        setVisible(false);
        frame.setVisible(true);
    }

    private void startAutoBalanceRefresh() {
        balanceRefreshTimer = new Timer(4000, e -> loadUserDetails());
        balanceRefreshTimer.start();
    }

    private void stopAutoBalanceRefresh() {
        if (balanceRefreshTimer != null) {
            balanceRefreshTimer.stop();
        }
    }
}
