package bank.ui;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import bank.service.EmailService;
import bank.util.DatabaseConnection;

public class LoginFrame extends JFrame {
    private static final String DEFAULT_ADMIN_ID = "admin";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123";

    private JTextField userIdField;
    private JPasswordField passwordField;
    
    public LoginFrame() {
        setTitle("Bank Management System - Login");
        setSize(520, 360);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(new Color(246, 243, 252));

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(222, 214, 236), 1, true),
            BorderFactory.createEmptyBorder(18, 22, 18, 22)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JLabel heading = new JLabel("Login");
        heading.setFont(new Font("SansSerif", Font.BOLD, 24));
        mainPanel.add(heading, gbc);

        gbc.gridy = 1;
        JLabel subtitle = new JLabel("Access your banking dashboard securely.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(new Color(95, 95, 115));
        mainPanel.add(subtitle, gbc);
        
        // Add components
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 2;
        mainPanel.add(new JLabel("User ID:"), gbc);
        
        gbc.gridx = 1;
        userIdField = new JTextField(20);
        mainPanel.add(userIdField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 3;
        mainPanel.add(new JLabel("Password:"), gbc);
        
        gbc.gridx = 1;
        passwordField = new JPasswordField(20);
        mainPanel.add(passwordField, gbc);
        
        // Login button
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JButton loginButton = new JButton("Login");
        loginButton.addActionListener(e -> handleLogin());
        mainPanel.add(loginButton, gbc);
        
        // Create Account button
        gbc.gridy = 5;
        JButton createAccountButton = new JButton("Create New Account");
        createAccountButton.addActionListener(e -> openCreateAccount());
        mainPanel.add(createAccountButton, gbc);
        
        root.add(mainPanel);
        add(root);
    }
    
    private void handleLogin() {
        String userId = userIdField.getText() == null ? "" : userIdField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (userId.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both User ID and Password.");
            return;
        }

        JDialog progressDialog = createProgressDialog("Verifying credentials and preparing OTP...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<LoginOutcome, Void> worker = new SwingWorker<>() {
            @Override
            protected LoginOutcome doInBackground() {
                if (isAdminAuthenticated(userId, password)) {
                    return LoginOutcome.adminSuccess();
                }

                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement(
                         "SELECT email FROM users WHERE user_id = ? AND password = ?")) {

                    stmt.setString(1, userId);
                    stmt.setString(2, password);

                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            return LoginOutcome.failure("Invalid credentials!");
                        }

                        String email = rs.getString("email");
                        if (email == null || email.trim().isEmpty() || "N/A".equalsIgnoreCase(email.trim())) {
                            return LoginOutcome.failure("Registered email is missing for this account. Please contact bank support.");
                        }

                        String otp = EmailService.generateOtp();
                        boolean sentViaSmtp = EmailService.sendLoginOtpEmail(email, userId, otp);
                        return LoginOutcome.userOtpReady(userId, otp, email, sentViaSmtp);
                    }
                } catch (Exception ex) {
                    return LoginOutcome.failure("Login failed: " + ex.getMessage());
                }
            }

            @Override
            protected void done() {
                progressDialog.dispose();
                setCursor(Cursor.getDefaultCursor());

                try {
                    LoginOutcome outcome = get();
                    if (outcome.adminSuccess) {
                        JOptionPane.showMessageDialog(LoginFrame.this, "Admin login successful!");
                        openAdminPortal();
                        return;
                    }

                    if (!outcome.success) {
                        JOptionPane.showMessageDialog(LoginFrame.this, outcome.message, "Login Error", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    String promptMessage;
                    if (outcome.sentViaSmtp) {
                        promptMessage = "OTP sent via SMTP to your email (" + outcome.email + ").\n"
                            + "Please check your inbox and enter the 6-digit OTP:";
                    } else {
                        promptMessage = "OTP generated for " + outcome.email + "!\n\n"
                            + "(Note: SMTP is not configured. For testing, your OTP is: " + outcome.otp + ")\n"
                            + "Enter OTP to complete login:";
                    }

                    String enteredOtp = JOptionPane.showInputDialog(
                        LoginFrame.this,
                        promptMessage,
                        "Email OTP Verification",
                        JOptionPane.QUESTION_MESSAGE
                    );

                    if (enteredOtp == null) {
                        return;
                    }
                    if (!outcome.otp.equals(enteredOtp.trim())) {
                        JOptionPane.showMessageDialog(LoginFrame.this, "Invalid OTP. Login cancelled.", "OTP Error", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    JOptionPane.showMessageDialog(LoginFrame.this, "Login successful!");
                    openMainMenu(outcome.userId);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LoginFrame.this, "Unexpected login error: " + ex.getMessage(), "Login Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        worker.execute();
        progressDialog.setVisible(true);
    }
    
    private void openCreateAccount() {
        new CreateAccountFrame().setVisible(true);
        this.dispose();
    }
    
    private void openMainMenu(String userId) {
        try {
            new MainMenuFrame(userId).setVisible(true);
            this.dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Unable to open Main Menu: " + ex.getMessage(),
                "Navigation Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openAdminPortal() {
        try {
            new AdminPortalFrame().setVisible(true);
            this.dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Unable to open Admin Portal: " + ex.getMessage(),
                "Navigation Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean isAdminAuthenticated(String adminId, String adminPassword) {
        // Always keep a fallback admin login for local/demo usage.
        if (DEFAULT_ADMIN_ID.equalsIgnoreCase(adminId) && DEFAULT_ADMIN_PASSWORD.equals(adminPassword)) {
            return true;
        }

        // Also support admin accounts stored in users table using admin-like IDs.
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT user_id FROM users WHERE LOWER(user_id) = LOWER(?) AND password = ?")) {
            stmt.setString(1, adminId);
            stmt.setString(2, adminPassword);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String matchedUser = rs.getString("user_id");
                    return matchedUser != null && matchedUser.toLowerCase().startsWith("admin");
                }
            }
        } catch (SQLException ex) {
            return false;
        }
        return false;
    }
    
    private JDialog createProgressDialog(String message) {
        JDialog dialog = new JDialog(this, "Please wait", Dialog.ModalityType.MODELESS);
        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        panel.add(new JLabel(message), BorderLayout.NORTH);

        JProgressBar progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        panel.add(progressBar, BorderLayout.CENTER);

        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        return dialog;
    }

    private static class LoginOutcome {
        private boolean success;
        private boolean adminSuccess;
        private String userId;
        private String otp;
        private String email;
        private boolean sentViaSmtp;
        private String message;

        static LoginOutcome adminSuccess() {
            LoginOutcome outcome = new LoginOutcome();
            outcome.success = true;
            outcome.adminSuccess = true;
            return outcome;
        }

        static LoginOutcome userOtpReady(String userId, String otp, String email, boolean sentViaSmtp) {
            LoginOutcome outcome = new LoginOutcome();
            outcome.success = true;
            outcome.userId = userId;
            outcome.otp = otp;
            outcome.email = email;
            outcome.sentViaSmtp = sentViaSmtp;
            return outcome;
        }

        static LoginOutcome failure(String message) {
            LoginOutcome outcome = new LoginOutcome();
            outcome.success = false;
            outcome.message = message;
            return outcome;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}