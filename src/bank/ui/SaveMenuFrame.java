// SaveMenuFrame.java
package bank.ui;

import javax.swing.*;

import bank.util.DatabaseConnection;

import java.awt.*;
import java.sql.*;

public class SaveMenuFrame extends JFrame {
    private String userId; // Store userId for use in this frame
    private JLabel accountDetailsLabel;

    public SaveMenuFrame(String userId) {
        this.userId = userId; // Initialize userId
        setTitle("Save Menu");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // Create main panel
        JPanel mainPanel = new JPanel(new GridLayout(4, 1, 10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Add buttons for Account Details, Deposit, and Lockers
        JButton accountButton = new JButton("View Account Details");
        accountButton.addActionListener(e -> showAccountDetails());
        mainPanel.add(accountButton);

        JButton depositButton = new JButton("Deposit");
        depositButton.addActionListener(e -> showDepositOptions());
        mainPanel.add(depositButton);

        JButton lockersButton = new JButton("Check Lockers");
        lockersButton.addActionListener(e -> showLockersInfo());
        mainPanel.add(lockersButton);

        add(mainPanel);
    }

    private void showAccountDetails() {
        // Fetch and display account details from the database
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT account_number, balance, debit_card, cvv, card_expiry FROM users WHERE user_id = ?")) {
                 
            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String accountNumber = rs.getString("account_number");
                double balance = rs.getDouble("balance");
                String cardNumber = rs.getString("debit_card");
                String cardCVV = rs.getString("cvv");
                String cardExpiry = rs.getString("card_expiry");
                
                // Display account details
                String details = String.format("Account Number: %s\nBalance: ₹%.2f\nCard Number: %s\nCVV: %s\nCard Expiry: %s", 
                                                accountNumber, balance, cardNumber, cardCVV, cardExpiry);
                JOptionPane.showMessageDialog(this, details, "Account Details", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "No account details found.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error fetching account details: " + ex.getMessage());
        }
    }


    private void showDepositOptions() {
        // Show deposit options
        String[] options = {"Open Fixed Deposit", "Open Tax Saver Deposit"};
        int choice = JOptionPane.showOptionDialog(this, "Choose deposit type:", "Deposit Options", 
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);
        
        if (choice == 0) {
            // Logic for opening a fixed deposit
            JOptionPane.showMessageDialog(this, "Open Fixed Deposit selected.");
            // Implement logic for fixed deposit here
        } else if (choice == 1) {
            // Logic for opening a tax saver deposit
            JOptionPane.showMessageDialog(this, "Open Tax Saver Deposit selected.");
            // Implement logic for tax saver deposit here
        }
    }

    private void showLockersInfo() {
        // Check if lockers are available
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM lockers WHERE user_id = ?")) {
             
            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (!rs.next()) {
                // No lockers found for this user
                JOptionPane.showMessageDialog(this, "No lockers are opened currently.", "Lockers Info", JOptionPane.INFORMATION_MESSAGE);
            } else {
                // Display lockers information
                StringBuilder lockersInfo = new StringBuilder("Your Lockers:\n");
                do {
                    // Assuming locker information has columns like locker_number, type, etc.
                    lockersInfo.append("Locker Number: ").append(rs.getString("locker_number")).append("\n");
                } while (rs.next());
                
                JOptionPane.showMessageDialog(this, lockersInfo.toString(), "Lockers Info", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error fetching locker details: " + ex.getMessage());
        }
    }
}
