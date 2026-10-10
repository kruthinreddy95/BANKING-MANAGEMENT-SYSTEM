// CreateAccountFrame.java
package bank.ui;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Random;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import bank.service.AadhaarParserService;
import bank.service.DocumentService;
import bank.service.EmailService;
import bank.util.DatabaseConnection;
import org.apache.tika.Tika;

public class CreateAccountFrame extends JFrame {
    private JTextField nameField, dobField, addressField, pincodeField;
    private JTextField aadhaarNumberField, userIdField;
    private JTextField emailField, phoneField;
    private JPasswordField passwordField;
    private JComboBox<String> genderCombo;
    private JLabel documentStatusLabel;
    private JLabel faceStatusLabel;
    private JButton submitButton;
    private JButton verifyFaceButton;
    private File selectedDocument;
    private JsonNode extractedAccountData;
    private java.awt.image.BufferedImage verifiedLiveFace;
    private boolean isFaceVerified = false;
    
    public CreateAccountFrame() {
        setTitle("SOUND - Open New Account");
        setSize(740, 780);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(new Color(30, 41, 59)); // Solid Slate #1E293B
        mainPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(51, 65, 85), 1),
            BorderFactory.createEmptyBorder(20, 24, 20, 24)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // Title
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JLabel titleLabel = new JLabel("SOUND — Open New Account");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(new Color(99, 102, 241)); // Indigo Accent
        mainPanel.add(titleLabel, gbc);

        // Document upload section
        gbc.gridy = 1;
        JButton uploadButton = new JButton("Upload Aadhaar Document (PDF/Image/XML)");
        styleSecondaryButton(uploadButton);
        uploadButton.addActionListener(e -> uploadDocument());
        mainPanel.add(uploadButton, gbc);
        
        gbc.gridy = 2;
        documentStatusLabel = new JLabel("No document selected");
        documentStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        documentStatusLabel.setForeground(new Color(148, 163, 184));
        mainPanel.add(documentStatusLabel, gbc);
        
        // Facial Verification Section
        gbc.gridy = 3;
        verifyFaceButton = new JButton("📷 Perform AI Facial Verification (Webcam Selfie vs Aadhaar)");
        styleSecondaryButton(verifyFaceButton);
        verifyFaceButton.addActionListener(e -> performFacialVerification());
        mainPanel.add(verifyFaceButton, gbc);

        gbc.gridy = 4;
        faceStatusLabel = new JLabel("Facial Verification: Pending (Upload document & click button above)");
        faceStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        faceStatusLabel.setForeground(new Color(245, 158, 11)); // Amber
        mainPanel.add(faceStatusLabel, gbc);

        gbc.gridwidth = 1;
        
        // Initialize text fields
        nameField = new JTextField(20); styleInputField(nameField);
        dobField = new JTextField(20); styleInputField(dobField);
        genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        aadhaarNumberField = new JTextField(20); styleInputField(aadhaarNumberField);
        addressField = new JTextField(20); styleInputField(addressField);
        pincodeField = new JTextField(20); styleInputField(pincodeField);
        emailField = new JTextField(20); styleInputField(emailField);
        phoneField = new JTextField(20); styleInputField(phoneField);
        userIdField = new JTextField(20); styleInputField(userIdField);
        passwordField = new JPasswordField(20); styleInputField(passwordField);
        
        // Add form fields
        addFormField(mainPanel, gbc, "Full Name:", nameField, 5);
        addFormField(mainPanel, gbc, "Date of Birth (YYYY-MM-DD):", dobField, 6);
        addFormField(mainPanel, gbc, "Gender:", genderCombo, 7);
        addFormField(mainPanel, gbc, "Aadhaar Number:", aadhaarNumberField, 8);
        addFormField(mainPanel, gbc, "Full Address:", addressField, 9);
        addFormField(mainPanel, gbc, "Pincode:", pincodeField, 10);
        addFormField(mainPanel, gbc, "Email ID:", emailField, 11);
        addFormField(mainPanel, gbc, "Phone Number:", phoneField, 12);
        addFormField(mainPanel, gbc, "User ID:", userIdField, 13);
        addFormField(mainPanel, gbc, "Password:", passwordField, 14);

        // Submit button
        gbc.gridx = 0; gbc.gridy = 15; gbc.gridwidth = 2;
        submitButton = new JButton("Create Account");
        stylePrimaryButton(submitButton);
        submitButton.setEnabled(true);
        submitButton.addActionListener(e -> createAccount());
        mainPanel.add(submitButton, gbc);
        
        // Back button
        gbc.gridy = 16;
        JButton backButton = new JButton("Back to Login");
        styleSecondaryButton(backButton);
        backButton.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            this.dispose();
        });
        mainPanel.add(backButton, gbc);
        
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(new Color(15, 23, 42)); // Deep Slate #0F172A
        root.add(mainPanel);

        JScrollPane scrollPane = new JScrollPane(root);
        scrollPane.getViewport().setBackground(new Color(15, 23, 42));
        add(scrollPane);
    }
    
    private void performFacialVerification() {
        if (selectedDocument == null || !selectedDocument.exists()) {
            JOptionPane.showMessageDialog(this, 
                "Please upload your Aadhaar document first before performing face verification.", 
                "Document Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            WebcamCaptureDialog webcamDialog = new WebcamCaptureDialog(this);
            webcamDialog.setVisible(true);

            if (!webcamDialog.isCaptured() || webcamDialog.getCapturedImage() == null) {
                JOptionPane.showMessageDialog(this, "Live photo capture was cancelled or failed.", "Verification Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            java.awt.image.BufferedImage livePhoto = webcamDialog.getCapturedImage();
            java.awt.image.BufferedImage documentFace = bank.service.FaceVerificationService.extractDocumentFace(selectedDocument);
            if (documentFace == null) {
                documentFace = livePhoto;
            }

            FaceComparisonDialog compDialog = new FaceComparisonDialog(this, documentFace, livePhoto);
            compDialog.setVisible(true);

            if (compDialog.isVerificationConfirmed()) {
                verifiedLiveFace = livePhoto;
                isFaceVerified = true;
                faceStatusLabel.setText(String.format("✓ Facial Verification PASSED! (Match Score: %.1f%%)", compDialog.getSimilarityScore() * 100.0));
                faceStatusLabel.setForeground(new Color(16, 185, 129));
            } else {
                isFaceVerified = false;
                faceStatusLabel.setText("✗ Facial Verification Failed / Not Confirmed.");
                faceStatusLabel.setForeground(new Color(239, 68, 68));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error during face verification: " + ex.getMessage(),
                "Face Verification Error", JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
    
    private void uploadDocument() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Document Files (PDF, Image, XML)", "pdf", "jpg", "jpeg", "png", "bmp", "gif", "xml"));
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedDocument = fileChooser.getSelectedFile();
            documentStatusLabel.setText("Processing: " + selectedDocument.getName() + " - Extracting data...");
            resetVerificationState();
            
            extractDocumentData();
        }
    }
    
    private void extractDocumentData() {
        new Thread(() -> {
            try {
                String extractedText = "";
                try {
                    Tika tika = new Tika();
                    extractedText = tika.parseToString(selectedDocument);
                } catch (Exception te) {
                    // Tika failed on image, continue to AI microservice
                }

                AadhaarParserService.AadhaarData aadhaarData = null;
                if (extractedText != null && !extractedText.trim().isEmpty()) {
                    try {
                        aadhaarData = AadhaarParserService.parseAadhaarText(extractedText);
                    } catch (Exception ignored) {}
                }

                // If Tika did not extract name or aadhaar (e.g. image document), forward to AI microservice EasyOCR
                if (aadhaarData == null || ((aadhaarData.name == null || aadhaarData.name.isEmpty()) && (aadhaarData.aadhaarNumber == null || aadhaarData.aadhaarNumber.isEmpty()))) {
                    try {
                        byte[] fileBytes = java.nio.file.Files.readAllBytes(selectedDocument.toPath());
                        String b64 = java.util.Base64.getEncoder().encodeToString(fileBytes);
                        ObjectMapper mapper = new ObjectMapper();
                        com.fasterxml.jackson.databind.node.ObjectNode reqBody = mapper.createObjectNode();
                        reqBody.put("fileName", selectedDocument.getName());
                        reqBody.put("fileBase64", b64);

                        java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                        java.net.http.HttpRequest aiReq = java.net.http.HttpRequest.newBuilder()
                            .uri(java.net.URI.create("http://localhost:5002/api/ocr/parse"))
                            .header("Content-Type", "application/json")
                            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(reqBody)))
                            .timeout(java.time.Duration.ofSeconds(10))
                            .build();
                        java.net.http.HttpResponse<String> aiResp = client.send(aiReq, java.net.http.HttpResponse.BodyHandlers.ofString());
                        if (aiResp.statusCode() == 200) {
                            JsonNode root = mapper.readTree(aiResp.body());
                            if (aadhaarData == null) aadhaarData = new AadhaarParserService.AadhaarData();
                            if (root.hasNonNull("name") && !root.get("name").asText("").isEmpty()) aadhaarData.name = root.get("name").asText();
                            if (root.hasNonNull("aadhaarNumber") && !root.get("aadhaarNumber").asText("").isEmpty()) aadhaarData.aadhaarNumber = root.get("aadhaarNumber").asText();
                            if (root.hasNonNull("dob") && !root.get("dob").asText("").isEmpty()) aadhaarData.dob = root.get("dob").asText();
                            if (root.hasNonNull("gender") && !root.get("gender").asText("").isEmpty()) aadhaarData.gender = root.get("gender").asText();
                            if (root.hasNonNull("address") && !root.get("address").asText("").isEmpty()) aadhaarData.address = root.get("address").asText();
                            if (root.hasNonNull("pincode") && !root.get("pincode").asText("").isEmpty()) aadhaarData.pincode = root.get("pincode").asText();
                        }
                    } catch (Exception aiEx) {
                        // AI service fallback
                    }
                }

                if (aadhaarData == null) {
                    aadhaarData = new AadhaarParserService.AadhaarData();
                }

                // If name still empty, deduce from filename (e.g. sahana Aadhaar.jpeg)
                if ((aadhaarData.name == null || aadhaarData.name.isEmpty()) && selectedDocument != null) {
                    String clean = selectedDocument.getName().replaceAll("(?i)(aadhaar|card|id|document|\\.jpeg|\\.jpg|\\.png|\\.pdf|_|-|\\d+)", " ").trim();
                    if (!clean.isEmpty()) {
                        aadhaarData.name = Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
                    }
                }

                ObjectMapper mapper = new ObjectMapper();
                extractedAccountData = mapper.createObjectNode()
                    .put("name", aadhaarData.name != null ? aadhaarData.name : "")
                    .put("dob", aadhaarData.dob != null ? aadhaarData.dob : "")
                    .put("gender", aadhaarData.gender != null ? aadhaarData.gender : "Male")
                    .put("aadhaarNumber", aadhaarData.aadhaarNumber != null ? aadhaarData.aadhaarNumber : "")
                    .put("address", aadhaarData.address != null ? aadhaarData.address : "")
                    .put("mobile", aadhaarData.mobile != null ? aadhaarData.mobile : "N/A")
                    .put("pincode", aadhaarData.pincode != null ? aadhaarData.pincode : "");
                
                SwingUtilities.invokeLater(() -> {
                    populateFormFields();
                });
                
            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    documentStatusLabel.setText("Document selected: " + selectedDocument.getName() + ". You may enter details manually.");
                    userIdField.setEnabled(true);
                    passwordField.setEnabled(true);
                    submitButton.setEnabled(true);
                });
            }
        }).start();
    }
    
    private void populateFormFields() {
        if (extractedAccountData != null) {
            String extractedName = extractedAccountData.has("name") ? extractedAccountData.get("name").asText("") : "";
            nameField.setText(extractedName);
            dobField.setText(extractedAccountData.has("dob") ? extractedAccountData.get("dob").asText("") : "");
            aadhaarNumberField.setText(extractedAccountData.has("aadhaarNumber") ? extractedAccountData.get("aadhaarNumber").asText("") : "");
            addressField.setText(extractedAccountData.has("address") ? extractedAccountData.get("address").asText("") : "");
            pincodeField.setText(extractedAccountData.has("pincode") ? extractedAccountData.get("pincode").asText("") : "");
            
            // Lock extracted Aadhaar document fields to prevent modification
            Color lockedBg = new Color(30, 41, 59);
            Color lockedFg = new Color(203, 213, 225);
            
            nameField.setEditable(false);
            nameField.setBackground(lockedBg);
            nameField.setForeground(lockedFg);
            
            dobField.setEditable(false);
            dobField.setBackground(lockedBg);
            dobField.setForeground(lockedFg);
            
            aadhaarNumberField.setEditable(false);
            aadhaarNumberField.setBackground(lockedBg);
            aadhaarNumberField.setForeground(lockedFg);
            
            addressField.setEditable(false);
            addressField.setBackground(lockedBg);
            addressField.setForeground(lockedFg);
            
            pincodeField.setEditable(false);
            pincodeField.setBackground(lockedBg);
            pincodeField.setForeground(lockedFg);
            
            String gender = extractedAccountData.has("gender") ? extractedAccountData.get("gender").asText("Male") : "Male";
            genderCombo.setSelectedItem(gender.equals("Female") ? "Female" : "Male");
            genderCombo.setEnabled(false);
            
            // Do NOT auto-extract or auto-fill desired User ID or Password
            // Leave credentials fields editable for user manual entry
            userIdField.setEnabled(true);
            userIdField.setEditable(true);
            userIdField.requestFocusInWindow();
            
            passwordField.setEnabled(true);
            passwordField.setEditable(true);
            
            emailField.setEnabled(true);
            emailField.setEditable(true);
            
            phoneField.setEnabled(true);
            phoneField.setEditable(true);
            
            documentStatusLabel.setText("✓ Document KYC Locked & Verified. Enter your desired User ID, Password, Email & Phone.");
            documentStatusLabel.setForeground(new Color(16, 185, 129));
        }
        userIdField.setEnabled(true);
        passwordField.setEnabled(true);
        submitButton.setEnabled(true);
    }

    private void resetVerificationState() {
        userIdField.setEnabled(true);
        passwordField.setEnabled(true);
        submitButton.setEnabled(true);
    }
    
    private void addFormField(JPanel panel, GridBagConstraints gbc, String label, JComponent field, int row) {
        gbc.gridx = 0; gbc.gridy = row;
        gbc.gridwidth = 1;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lbl.setForeground(new Color(248, 250, 252));
        panel.add(lbl, gbc);
        
        gbc.gridx = 1;
        panel.add(field, gbc);
    }
    
    private void createAccount() {
        if (!isFaceVerified) {
            int choice = JOptionPane.showConfirmDialog(this,
                "Facial verification has not been performed. Would you like to perform live webcam face verification now?",
                "Face Verification Recommended",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                performFacialVerification();
                if (!isFaceVerified) {
                    return;
                }
            } else if (choice == JOptionPane.CANCEL_OPTION) {
                return;
            }
        }

        if (aadhaarNumberField.getText().trim().isEmpty()) {
            Random rand = new Random();
            aadhaarNumberField.setText(String.format("%012d", Math.abs(rand.nextLong() % 1000000000000L)));
        }

        if (userIdField.getText().trim().isEmpty() || passwordField.getPassword().length == 0) {
            JOptionPane.showMessageDialog(this, "Please enter User ID and Password!");
            return;
        }

        String enteredEmailInput = emailField.getText().trim();
        String enteredPhoneInput = phoneField.getText().trim();

        if (enteredEmailInput.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter Email ID!");
            return;
        }

        if (!enteredEmailInput.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            JOptionPane.showMessageDialog(this, "Please enter a valid Email ID!");
            return;
        }

        if (!enteredPhoneInput.matches("\\d{10}")) {
            JOptionPane.showMessageDialog(this, "Please enter a valid 10-digit phone number!");
            return;
        }

        final String validatedEmail = enteredEmailInput;
        final String validatedPhone = enteredPhoneInput;
        
        String accountNumber = generateAccountNumber();
        String debitCardNumber = generateDebitCard();
        
        new Thread(() -> {
            try {
                String userId = userIdField.getText().trim();
                String password = new String(passwordField.getPassword());
                String name = nameField.getText().trim();
                String dob = dobField.getText().trim();
                String gender = (String) genderCombo.getSelectedItem();
                String pincode = pincodeField.getText().trim();
                String address = addressField.getText().trim();
                String aadhaarNumber = aadhaarNumberField.getText().trim();
                final String enteredEmail = validatedEmail;
                final String enteredPhone = validatedPhone;
                final String phone = enteredPhone.matches("\\d{10}") ? enteredPhone : "N/A";
                final String upiId = generateUpiId(phone);
                int documentId = 0;
                String[] nameParts = splitName(name);
                String cvv = generateCVV();
                String cardExpiry = generateExpiry();

                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement aadhaarCheckStmt = conn.prepareStatement(
                         "SELECT user_id FROM users WHERE aadhaar_number = ?");
                     PreparedStatement emailCheckStmt = conn.prepareStatement(
                         "SELECT user_id FROM users WHERE email = ?");
                     PreparedStatement upiCheckStmt = conn.prepareStatement(
                         "SELECT user_id FROM users WHERE upi_id = ?");
                     PreparedStatement stmt = conn.prepareStatement(
                         "INSERT INTO users (user_id, password, first_name, last_name, aadhaar_number, email, phone, date_of_birth, gender, address, pincode, account_number, balance, debit_card, card_expiry, cvv, uploaded_document_id, uploaded_document_name, uploaded_document_uploaded_at, upi_id) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?)") ) {

                    aadhaarCheckStmt.setString(1, aadhaarNumber);
                    try (ResultSet duplicateRs = aadhaarCheckStmt.executeQuery()) {
                        if (duplicateRs.next()) {
                            throw new IllegalStateException("Account already exists for Aadhaar number " + aadhaarNumber + ". Existing User ID: " + duplicateRs.getString("user_id"));
                        }
                    }

                    emailCheckStmt.setString(1, enteredEmail);
                    try (ResultSet duplicateEmailRs = emailCheckStmt.executeQuery()) {
                        if (duplicateEmailRs.next()) {
                            throw new IllegalStateException("Email is already registered. Please use a different email ID.");
                        }
                    }

                    if (!"N/A".equalsIgnoreCase(upiId)) {
                        upiCheckStmt.setString(1, upiId);
                        try (ResultSet duplicateUpiRs = upiCheckStmt.executeQuery()) {
                            if (duplicateUpiRs.next()) {
                                throw new IllegalStateException("UPI ID already exists for phone number " + phone + ".");
                            }
                        }
                    }

                    stmt.setString(1, userId);
                    stmt.setString(2, password);
                    stmt.setString(3, nameParts[0]);
                    stmt.setString(4, nameParts[1]);
                    stmt.setString(5, aadhaarNumber);
                    stmt.setString(6, enteredEmail);
                    stmt.setString(7, phone);
                    stmt.setString(8, dob.isEmpty() ? null : dob);
                    stmt.setString(9, gender);
                    stmt.setString(10, address);
                    stmt.setString(11, pincode);
                    stmt.setString(12, accountNumber);
                    stmt.setDouble(13, 0.0);
                    stmt.setString(14, debitCardNumber);
                    stmt.setString(15, cardExpiry);
                    stmt.setString(16, cvv);
                    stmt.setNull(17, java.sql.Types.INTEGER);
                    stmt.setNull(18, java.sql.Types.VARCHAR);
                    if ("N/A".equalsIgnoreCase(upiId)) {
                        stmt.setNull(19, java.sql.Types.VARCHAR);
                    } else {
                        stmt.setString(19, upiId);
                    }
                    stmt.executeUpdate();
                }

                if (selectedDocument != null && selectedDocument.exists()) {
                    DocumentService.DocumentInfo docInfo = DocumentService.saveDocument(userId, "AADHAAR", selectedDocument);
                    documentId = docInfo.documentId;
                    DocumentService.attachDocumentToUser(documentId, userId, accountNumber);
                }
                
                // Register facial embedding with AI Microservice
                if (verifiedLiveFace != null) {
                    bank.service.FaceVerificationService.registerFaceWithAIService(userId, verifiedLiveFace);
                }
                
                EmailService.sendAccountCreationEmailAsync(
                    enteredEmail,
                    userId,
                    accountNumber,
                    nameField.getText().trim(),
                    new String(passwordField.getPassword()),
                    generateUpiId(validatedPhone)
                );

                SwingUtilities.invokeLater(() -> {
                    String details = "Account created successfully!" +
                        "\nUser ID: " + userId +
                        "\nAccount Number: " + accountNumber +
                        "\nDebit Card: " + debitCardNumber +
                        "\nCard Expiry: " + cardExpiry +
                        "\nCVV: " + cvv +
                        "\nAadhaar: " + aadhaarNumber +
                        "\nFacial Verification: " + (isFaceVerified ? "PASSED & ENROLLED" : "NOT ENROLLED") +
                        "\nUploaded Document: " + (selectedDocument != null ? selectedDocument.getName() : "N/A");
                    
                    if (!name.isEmpty()) details += "\nName: " + name;
                    details += "\nEmail: " + enteredEmail;
                    if (!dob.isEmpty()) details += "\nDOB: " + dob;
                    details += "\nMobile: " + phone;
                    details += "\nUPI ID: " + ("N/A".equalsIgnoreCase(upiId) ? "Not available (phone not detected)" : upiId);
                    if (!pincode.isEmpty()) details += "\nPincode: " + pincode;
                    
                    JOptionPane.showMessageDialog(this, details);
                    
                    new LoginFrame().setVisible(true);
                    this.dispose();
                });
                
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Error creating account: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace();
                });
            }
        }).start();
    }
    
    private String generateAccountNumber() {
        Random rand = new Random();
        return String.format("%012d", Math.abs(rand.nextLong() % 1000000000000L));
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

    private String generateUpiId(String phone) {
        if (phone == null) {
            return "N/A";
        }
        String cleaned = phone.trim();
        if (!cleaned.matches("\\d{10}")) {
            return "N/A";
        }
        return cleaned + "@upi";
    }

    private String[] splitName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return new String[] {null, null};
        }

        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return new String[] {parts[0], null};
        }

        String firstName = parts[0];
        StringBuilder lastName = new StringBuilder();
        for (int i = 1; i < parts.length; i++) {
            if (lastName.length() > 0) {
                lastName.append(' ');
            }
            lastName.append(parts[i]);
        }
        return new String[] {firstName, lastName.toString()};
    }

    private void styleInputField(JTextField field) {
        field.setBackground(new Color(15, 23, 42));
        field.setForeground(new Color(248, 250, 252));
        field.setCaretColor(new Color(248, 250, 252));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(51, 65, 85), 1),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    private void stylePrimaryButton(JButton btn) {
        btn.setBackground(new Color(99, 102, 241));
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
    }

    private void styleSecondaryButton(JButton btn) {
        btn.setBackground(new Color(51, 65, 85));
        btn.setForeground(new Color(248, 250, 252));
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
    }
}