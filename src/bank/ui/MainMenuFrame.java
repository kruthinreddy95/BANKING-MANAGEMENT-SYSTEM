// MainMenuFrame.java
package bank.ui;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import bank.util.DatabaseConnection;

public class MainMenuFrame extends JFrame {
    private String userId;
    private JLabel balanceLabel;
    
    public MainMenuFrame(String userId) {
        this.userId = userId;
        setTitle("Bank Management System - Main Menu");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        // Create main panel with BorderLayout
        JPanel mainPanel = new JPanel(new BorderLayout());
        
        // Add header panel for user information and logout button
        JPanel headerPanel = createHeaderPanel();
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        
        // Add menu panel with options for various banking actions
        JPanel menuPanel = createMenuPanel();
        mainPanel.add(menuPanel, BorderLayout.CENTER);
        
        add(mainPanel);
        
        // Load and display user details (e.g., balance)
        loadUserDetails();
    }
    
    private JPanel createHeaderPanel() {
        // Header panel to display balance and logout button
        JPanel headerPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Balance label placeholder
        balanceLabel = new JLabel("Balance: Loading...");
        headerPanel.add(balanceLabel);
        
        // Logout button
        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> logout());
        headerPanel.add(logoutButton);
        
        return headerPanel;
    }
    
    private JPanel createMenuPanel() {
        // Menu panel with banking options
        JPanel menuPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Create and add menu buttons
        addMenuButton(menuPanel, "Pay", e -> showPayMenu());
        addMenuButton(menuPanel, "Save", e -> showSaveMenu());
        addMenuButton(menuPanel, "Invest", e -> showInvestMenu());
        addMenuButton(menuPanel, "Borrow", e -> showBorrowMenu());
        addMenuButton(menuPanel, "Your Profile", e -> showProfile());
        addMenuButton(menuPanel, "Home", e -> refreshHome());
        
        return menuPanel;
    }
    
    private void addMenuButton(JPanel panel, String text, java.awt.event.ActionListener listener) {
        // Helper function to create and add buttons to the panel
        JButton button = new JButton(text);
        button.addActionListener(listener);
        button.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(button);
    }
    
    private void loadUserDetails() {
        // Load user details from the database
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                "SELECT balance FROM users WHERE user_id = ?")) {
            
            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                double balance = rs.getDouble("balance");
                balanceLabel.setText(String.format("Balance: ₹%.2f", balance));
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading user details: " + ex.getMessage());
        }
    }
    
    private void logout() {
        // Logout action - returns to the login frame
        new LoginFrame().setVisible(true);
        this.dispose();
    }
    
    private void showPayMenu() {
        // Placeholder for Pay menu functionality
    	new PayMenuFrame(userId).setVisible(true);
    }
    
    private void showSaveMenu() {
        new SaveMenuFrame(userId).setVisible(true);
    }

    private void showInvestMenu() {
        new InvestMenuFrame(userId).setVisible(true);
    }

    private void showBorrowMenu() {
        new BorrowMenuFrame(userId).setVisible(true);
    }
    
    private void showProfile() {
        // Logic to display user profile information
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                "SELECT first_name, last_name, email, phone, date_of_birth,gender, nationality, address, pincode, district, state, user_id, password,account_number, balance, debit_card, card_expiry, cvv " +
                "FROM users WHERE user_id = ?")) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
            	String firstName = rs.getString("first_name");
            	String lastName = rs.getString("last_name");
            	String email = rs.getString("email");
            	String phone = rs.getString("phone");
            	String date_of_birth = rs.getString("date_of_birth");
            	String gender = rs.getString("gender");
            	String nationality = rs.getString("nationality");
            	String address = rs.getString("address");
            	String pincode = rs.getString("pincode");
            	String district = rs.getString("district");
            	String state = rs.getString("state");
            	String userId = rs.getString("user_id");
                String accountNumber = rs.getString("account_number");
                double balance = rs.getDouble("balance");
                String cardNumber = rs.getString("debit_card");
                String cardCVV = rs.getString("cvv");
                String cardExpiry = rs.getString("card_expiry");

                String profileInfo = String.format("First Name: %s\nLast Name: %s\nEmail: %s\nPhone: %s\nDate Of Birth: %s\nGender: %s\nNationality: %s\nAddress: %s\nPincode: %s\nDistrict: %s\nState: %s\nUser Id: %s\nAccount Number: %s\nBalance: ₹%.2f\nCard Number: **** **** **** %s\nCVV: %s\nExpiry Date: %s",
                		firstName,lastName,email,phone,date_of_birth,gender,nationality,address,pincode,district,state,userId,accountNumber, balance, cardNumber.substring(cardNumber.length() - 4), cardCVV, cardExpiry);

                JOptionPane.showMessageDialog(this, profileInfo, "Profile Information", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "No account information found.", "Error", JOptionPane.ERROR_MESSAGE);
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading profile: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void refreshHome() {
        // Placeholder for Home button functionality
        loadUserDetails(); // Refresh user details like balance
        JOptionPane.showMessageDialog(this, "Home refreshed.");
    }
}
