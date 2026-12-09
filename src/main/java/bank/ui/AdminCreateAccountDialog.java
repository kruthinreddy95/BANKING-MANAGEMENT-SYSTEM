package bank.ui;

import bank.service.EmailService;
import bank.util.DatabaseConnection;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Random;
import java.util.regex.Pattern;

public class AdminCreateAccountDialog extends JDialog {
    private JTextField firstNameField, lastNameField, emailField, phoneField;
    private JTextField aadhaarField, addressField, pincodeField;
    private JSpinner initialBalanceSpinner;
    private JComboBox<String> genderCombo;
    private JButton createButton, cancelButton;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10}$");
    private static final Pattern AADHAAR_PATTERN = Pattern.compile("^[0-9]{12}$");
    private static final Pattern PINCODE_PATTERN = Pattern.compile("^[0-9]{6}$");

    public AdminCreateAccountDialog(JFrame parent) {
        super(parent, "Create Account Manually (Admin Only)", true);
        setSize(500, 600);
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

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
        JLabel titleLabel = new JLabel("Manual Account Creation by Admin");
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        mainPanel.add(titleLabel, gbc);
        gbc.gridwidth = 1;

        // First Name
        gbc.gridy = 1;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("First Name*:"), gbc);
        gbc.gridx = 1;
        firstNameField = new JTextField(20);
        mainPanel.add(firstNameField, gbc);

        // Last Name
        gbc.gridy = 2;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Last Name*:"), gbc);
        gbc.gridx = 1;
        lastNameField = new JTextField(20);
        mainPanel.add(lastNameField, gbc);

        // Email
        gbc.gridy = 3;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Email*:"), gbc);
        gbc.gridx = 1;
        emailField = new JTextField(20);
        mainPanel.add(emailField, gbc);

        // Phone
        gbc.gridy = 4;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Phone (10 digits)*:"), gbc);
        gbc.gridx = 1;
        phoneField = new JTextField(20);
        mainPanel.add(phoneField, gbc);

        // Aadhaar
        gbc.gridy = 5;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Aadhaar (12 digits)*:"), gbc);
        gbc.gridx = 1;
        aadhaarField = new JTextField(20);
        mainPanel.add(aadhaarField, gbc);

        // Gender
        gbc.gridy = 6;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Gender*:"), gbc);
        gbc.gridx = 1;
        genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        mainPanel.add(genderCombo, gbc);

        // Address
        gbc.gridy = 7;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Full Address*:"), gbc);
        gbc.gridx = 1;
        addressField = new JTextField(20);
        mainPanel.add(addressField, gbc);

        // Pincode
        gbc.gridy = 8;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Pincode (6 digits)*:"), gbc);
        gbc.gridx = 1;
        pincodeField = new JTextField(20);
        mainPanel.add(pincodeField, gbc);

        // Initial Balance
        gbc.gridy = 9;
        gbc.gridx = 0;
        mainPanel.add(new JLabel("Initial Balance (₹)*:"), gbc);
        gbc.gridx = 1;
        initialBalanceSpinner = new JSpinner(new SpinnerNumberModel(10000.0, 0.0, 10000000.0, 1000.0));
        mainPanel.add(initialBalanceSpinner, gbc);

        // Buttons
        gbc.gridy = 10;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        createButton = new JButton("Create Account");
        createButton.addActionListener(e -> createAccount());
        cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());
        buttonPanel.add(createButton);
        buttonPanel.add(cancelButton);
        mainPanel.add(buttonPanel, gbc);

        add(mainPanel);
    }

    private void createAccount() {
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String aadhaar = aadhaarField.getText().trim();
        String gender = (String) genderCombo.getSelectedItem();
        String address = addressField.getText().trim();
        String pincode = pincodeField.getText().trim();
        double initialBalance = (double) initialBalanceSpinner.getValue();

        // Validation
        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty() || phone.isEmpty() ||
            aadhaar.isEmpty() || address.isEmpty() || pincode.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            JOptionPane.showMessageDialog(this, "Invalid email format.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!PHONE_PATTERN.matcher(phone).matches()) {
            JOptionPane.showMessageDialog(this, "Phone must be exactly 10 digits.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!AADHAAR_PATTERN.matcher(aadhaar).matches()) {
            JOptionPane.showMessageDialog(this, "Aadhaar must be exactly 12 digits.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!PINCODE_PATTERN.matcher(pincode).matches()) {
            JOptionPane.showMessageDialog(this, "Pincode must be exactly 6 digits.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (initialBalance < 0) {
            JOptionPane.showMessageDialog(this, "Initial balance cannot be negative.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            createButtonActionPerformed(firstName, lastName, email, phone, aadhaar, gender, address, pincode, initialBalance);
            JOptionPane.showMessageDialog(this, "Account created successfully! Credentials sent to email.", "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error creating account: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void createButtonActionPerformed(String firstName, String lastName, String email, String phone,
                                            String aadhaar, String gender, String address, String pincode,
                                            double initialBalance) throws Exception {
        String userId = generateUserId();
        String accountNumber = generateAccountNumber();
        String password = generatePassword();
        String upiId = generateUpiId(phone);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Check if email already exists
                try (PreparedStatement checkStmt = conn.prepareStatement("SELECT user_id FROM users WHERE email = ?")) {
                    checkStmt.setString(1, email);
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next()) {
                            throw new Exception("Email already registered in the system.");
                        }
                    }
                }

                // Check if Aadhaar already exists
                try (PreparedStatement checkStmt = conn.prepareStatement("SELECT user_id FROM users WHERE aadhaar_number = ?")) {
                    checkStmt.setString(1, aadhaar);
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next()) {
                            throw new Exception("Aadhaar number already registered in the system.");
                        }
                    }
                }

                if (upiId != null) {
                    try (PreparedStatement checkStmt = conn.prepareStatement("SELECT user_id FROM users WHERE upi_id = ?")) {
                        checkStmt.setString(1, upiId);
                        try (ResultSet rs = checkStmt.executeQuery()) {
                            if (rs.next()) {
                                throw new Exception("UPI ID already exists for another user. Please verify phone number.");
                            }
                        }
                    }
                }

                String debitCard = generateDebitCard();
                String cardExpiry = generateExpiry();
                String cvv = generateCVV();

                // Insert into users table
                try (PreparedStatement insertStmt = conn.prepareStatement(
                    "INSERT INTO users (user_id, account_number, aadhaar_number, first_name, last_name, " +
                        "email, phone, gender, address, pincode, password, balance, upi_id, debit_card, card_expiry, cvv) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                    insertStmt.setString(1, userId);
                    insertStmt.setString(2, accountNumber);
                    insertStmt.setString(3, aadhaar);
                    insertStmt.setString(4, firstName);
                    insertStmt.setString(5, lastName);
                    insertStmt.setString(6, email);
                    insertStmt.setString(7, phone);
                    insertStmt.setString(8, gender);
                    insertStmt.setString(9, address);
                    insertStmt.setString(10, pincode);
                    insertStmt.setString(11, password);
                    insertStmt.setDouble(12, initialBalance);
                    if (upiId == null) {
                        insertStmt.setNull(13, java.sql.Types.VARCHAR);
                    } else {
                        insertStmt.setString(13, upiId);
                    }
                    insertStmt.setString(14, debitCard);
                    insertStmt.setString(15, cardExpiry);
                    insertStmt.setString(16, cvv);
                    insertStmt.executeUpdate();
                }

                conn.commit();

                // Send account creation email asynchronously
                try {
                    EmailService.sendAccountCreationEmailAsync(
                        email,
                        userId,
                        accountNumber,
                        firstName + " " + lastName,
                        password,
                        upiId
                    );
                } catch (Exception ex) {
                    System.err.println("Failed to send account creation email: " + ex.getMessage());
                    // Do not fail the account creation if email fails
                }

            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private String generateUserId() {
        return "USR" + System.currentTimeMillis() + (int) (Math.random() * 1000);
    }

    private String generateAccountNumber() {
        Random rand = new Random();
        StringBuilder accountNum = new StringBuilder("ACCT");
        for (int i = 0; i < 12; i++) {
            accountNum.append(rand.nextInt(10));
        }
        return accountNum.toString();
    }

    private String generateUpiId(String phone) {
        if (phone == null) {
            return null;
        }

        String cleaned = phone.trim();
        if (!cleaned.matches("\\d{10}")) {
            return null;
        }
        return cleaned + "@upi";
    }

    private String generatePassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789@#$%";
        StringBuilder password = new StringBuilder();
        Random rand = new Random();
        for (int i = 0; i < 12; i++) {
            password.append(chars.charAt(rand.nextInt(chars.length())));
        }
        return password.toString();
    }

    private String generateDebitCard() {
        Random rand = new Random();
        return String.format("%015d", Math.abs(rand.nextLong() % 1000000000000000L));
    }

    private String generateExpiry() {
        return "12/28";
    }

    private String generateCVV() {
        Random rand = new Random();
        return String.valueOf(100 + rand.nextInt(900));
    }
}
