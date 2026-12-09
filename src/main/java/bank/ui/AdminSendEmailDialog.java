package bank.ui;

import bank.service.EmailService;
import bank.util.DatabaseConnection;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

public class AdminSendEmailDialog extends JDialog {
    private JComboBox<String> customerCombo;
    private Map<String, String> customerEmailMap; // Maps display name to email
    private JTextField subjectField;
    private JTextArea messageArea;

    public AdminSendEmailDialog(JFrame parent) {
        super(parent, "Send Email to Customer", true);
        setSize(600, 500);
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        customerEmailMap = new HashMap<>();
        
        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        // Title
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        JLabel titleLabel = new JLabel("Send Email to Customer");
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        mainPanel.add(titleLabel, gbc);
        gbc.gridwidth = 1;

        // Customer Selection
        gbc.gridy = 1;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Select Customer:"), gbc);
        gbc.gridx = 1;
        customerCombo = new JComboBox<>();
        loadCustomers();
        mainPanel.add(customerCombo, gbc);

        // Subject
        gbc.gridy = 2;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Subject:"), gbc);
        gbc.gridx = 1;
        subjectField = new JTextField(30);
        mainPanel.add(subjectField, gbc);

        // Message
        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.NORTH;
        mainPanel.add(new JLabel("Message:"), gbc);
        gbc.gridx = 1;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        messageArea = new JTextArea(15, 40);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        mainPanel.add(new JScrollPane(messageArea), gbc);

        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Buttons
        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        
        JButton sendButton = new JButton("Send Email");
        sendButton.addActionListener(e -> sendEmail());
        
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());
        
        buttonPanel.add(sendButton);
        buttonPanel.add(cancelButton);
        mainPanel.add(buttonPanel, gbc);

        add(mainPanel);
    }

    private void loadCustomers() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT user_id, first_name, last_name, email FROM users WHERE is_verified = true ORDER BY first_name, last_name")) {
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String userId = rs.getString("user_id");
                    String firstName = rs.getString("first_name");
                    String lastName = rs.getString("last_name");
                    String email = rs.getString("email");
                    
                    String displayName = (firstName != null ? firstName : "") + " " + 
                                        (lastName != null ? lastName : "") + 
                                        " (" + userId + ")";
                    customerCombo.addItem(displayName.trim());
                    customerEmailMap.put(displayName.trim(), email);
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, 
                "Error loading customers: " + ex.getMessage(), 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sendEmail() {
        if (customerCombo.getSelectedIndex() < 0) {
            JOptionPane.showMessageDialog(this, 
                "Please select a customer.", 
                "Validation Error", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        String subject = subjectField.getText().trim();
        if (subject.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Subject cannot be empty.", 
                "Validation Error", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        String message = messageArea.getText().trim();
        if (message.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Message cannot be empty.", 
                "Validation Error", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            String selectedCustomer = (String) customerCombo.getSelectedItem();
            String customerEmail = customerEmailMap.get(selectedCustomer);

            if (customerEmail == null || customerEmail.trim().isEmpty() || "N/A".equalsIgnoreCase(customerEmail)) {
                JOptionPane.showMessageDialog(this, 
                    "Selected customer does not have a valid email address.", 
                    "Error", 
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!EmailService.isSmtpConfigured()) {
                String appPass = JOptionPane.showInputDialog(this,
                    "Gmail App Password is required for " + EmailService.getAdminEmail() + ":\n" +
                    "(Generate a 16-character App Password in Google Account Security settings)",
                    "SMTP Credentials Required",
                    JOptionPane.QUESTION_MESSAGE);
                if (appPass != null && !appPass.trim().isEmpty()) {
                    EmailService.setSmtpPassword(appPass);
                } else {
                    return;
                }
            }

            // Send email using EmailService
            String fullMessage = message + "\n\n---\nThis email was sent by Bank Admin (" + EmailService.getAdminEmail() + ").\n\nRegards,\nBank Management";
            EmailService.sendTransactionEmail(customerEmail, subject, fullMessage);

            JOptionPane.showMessageDialog(this, 
                "Email sent successfully from " + EmailService.getAdminEmail() + " to " + customerEmail, 
                "Success", 
                JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, 
                "Error sending email: " + ex.getMessage(), 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
}
