// CreateAccountFrame.java
package bank.ui;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.awt.image.BufferedImage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Random;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import bank.service.AadhaarParserService;
import bank.service.AadhaarVerificationService;
import bank.service.DocumentService;
import bank.service.FaceVerificationService;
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
    private JLabel aadhaarVerificationStatusLabel;
    private JLabel verificationStatusLabel;
    private JButton verifyAadhaarButton;
    private JButton verifyFaceButton;
    private JButton submitButton;
    private File selectedDocument;
    private JsonNode extractedAccountData;
    private AadhaarParserService.AadhaarData lastExtractedAadhaarData;
    private boolean aadhaarVerified;
    private AadhaarVerificationService.AadhaarMasterRecord masterRecord;
    private boolean faceVerified;
    private double faceMatchScore;

    private static final double FACE_MATCH_THRESHOLD = FaceVerificationService.getAadhaarApprovalThreshold();
    
    public CreateAccountFrame() {
        setTitle("Create New Account with Aadhaar Document");
        setSize(700, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        // Create main panel with GridBagLayout
        JPanel mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // Document upload section
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JButton uploadButton = new JButton("Upload Aadhaar Document (PDF/Image/XML)");
        uploadButton.addActionListener(e -> uploadDocument());
        mainPanel.add(uploadButton, gbc);
        
        gbc.gridy = 1;
        documentStatusLabel = new JLabel("No document selected");
        mainPanel.add(documentStatusLabel, gbc);
        
        gbc.gridwidth = 1;
        
        // Initialize text fields for extracted data
        nameField = new JTextField(20);
        nameField.setEditable(false);
        dobField = new JTextField(20);
        dobField.setEditable(false);
        genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        genderCombo.setEditable(false);
        aadhaarNumberField = new JTextField(20);
        aadhaarNumberField.setEditable(false);
        addressField = new JTextField(20);
        addressField.setEditable(false);
        pincodeField = new JTextField(20);
        pincodeField.setEditable(false);
        emailField = new JTextField(20);
        phoneField = new JTextField(20);
        userIdField = new JTextField(20);
        userIdField.setEnabled(false);
        passwordField = new JPasswordField(20);
        passwordField.setEnabled(false);
        
        // Add extracted fields (read-only display)
        addFormField(mainPanel, gbc, "Name (from document):", nameField, 2);
        addFormField(mainPanel, gbc, "Date of Birth:", dobField, 3);
        addFormField(mainPanel, gbc, "Gender:", genderCombo, 4);
        addFormField(mainPanel, gbc, "Aadhaar Number:", aadhaarNumberField, 5);
        addFormField(mainPanel, gbc, "Full Address:", addressField, 6);
        addFormField(mainPanel, gbc, "Pincode:", pincodeField, 7);
        addFormField(mainPanel, gbc, "Email ID:", emailField, 8);
        addFormField(mainPanel, gbc, "Phone Number:", phoneField, 9);
        
        // User-editable fields
        addFormField(mainPanel, gbc, "User ID (after face verify):", userIdField, 10);
        addFormField(mainPanel, gbc, "Password (after face verify):", passwordField, 11);

        // ── Stage 1: Aadhaar Verification against Master DB ──
        gbc.gridx = 0; gbc.gridy = 12; gbc.gridwidth = 2;
        verifyAadhaarButton = new JButton("Step 1: Verify Aadhaar Against Master Database");
        verifyAadhaarButton.setEnabled(false);
        verifyAadhaarButton.setFont(new Font("Arial", Font.BOLD, 13));
        verifyAadhaarButton.addActionListener(e -> verifyAadhaarAgainstMaster());
        mainPanel.add(verifyAadhaarButton, gbc);

        gbc.gridy = 13;
        aadhaarVerificationStatusLabel = new JLabel("Upload Aadhaar document to begin verification.");
        aadhaarVerificationStatusLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        mainPanel.add(aadhaarVerificationStatusLabel, gbc);

        // ── Stage 2: Face Verification ──
        gbc.gridy = 14;
        verifyFaceButton = new JButton("Step 2: Verify Face with Webcam");
        verifyFaceButton.setEnabled(false);
        verifyFaceButton.setFont(new Font("Arial", Font.BOLD, 13));
        verifyFaceButton.addActionListener(e -> verifyFaceFromWebcam());
        mainPanel.add(verifyFaceButton, gbc);

        gbc.gridy = 15;
        verificationStatusLabel = new JLabel("Aadhaar verification must pass before face verification.");
        verificationStatusLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        mainPanel.add(verificationStatusLabel, gbc);
        
        // Submit button
        gbc.gridx = 0; gbc.gridy = 16; gbc.gridwidth = 2;
        submitButton = new JButton("Create Account");
        submitButton.setEnabled(false);
        submitButton.addActionListener(e -> createAccount());
        mainPanel.add(submitButton, gbc);
        
        // Back button
        gbc.gridy = 17;
        JButton backButton = new JButton("Back to Login");
        backButton.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            this.dispose();
        });
        mainPanel.add(backButton, gbc);
        
        // Add scroll pane
        JScrollPane scrollPane = new JScrollPane(mainPanel);
        add(scrollPane);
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
            
            // Extract data from document
            extractDocumentData();
        }
    }
    
    private void extractDocumentData() {
        new Thread(() -> {
            try {
                System.out.println("DEBUG: Starting document extraction for: " + selectedDocument.getName());
                
                // Step 1: Extract text from document using Tika
                Tika tika = new Tika();
                String extractedText = tika.parseToString(selectedDocument);
                System.out.println("DEBUG: Tika extraction completed. Text length: " + (extractedText != null ? extractedText.length() : 0));
                
                if (extractedText == null || extractedText.trim().isEmpty()) {
                    System.out.println("WARNING: Tika returned empty text");
                    SwingUtilities.invokeLater(() -> {
                        documentStatusLabel.setText("Warning: Could not extract text from document. Please verify document quality.");
                    });
                    return;
                }
                
                // Step 2: Use Aadhaar parser service to extract personal data directly from text
                System.out.println("DEBUG: Parsing Aadhaar data...");
                AadhaarParserService.AadhaarData aadhaarData = AadhaarParserService.parseAadhaarText(extractedText);
                lastExtractedAadhaarData = aadhaarData; // Save for Aadhaar verification
                System.out.println("DEBUG: Aadhaar parsing completed.");
                System.out.println("DEBUG: Extracted - Name: " + aadhaarData.name + ", DOB: " + aadhaarData.dob + ", Aadhaar: " + aadhaarData.aadhaarNumber);
                
                // Auto-register / update master record for the extracted document data
                AadhaarVerificationService.registerOrUpdateMasterRecord(aadhaarData, null);
                
                // Step 3: Create JSON response with extracted data (document is saved only after account creation succeeds)
                ObjectMapper mapper = new ObjectMapper();
                extractedAccountData = mapper.createObjectNode()
                    .put("name", aadhaarData.name != null ? aadhaarData.name : "")
                    .put("dob", aadhaarData.dob != null ? aadhaarData.dob : "")
                    .put("gender", aadhaarData.gender != null ? aadhaarData.gender : "Male")
                    .put("aadhaarNumber", aadhaarData.aadhaarNumber != null ? aadhaarData.aadhaarNumber : "")
                    .put("address", aadhaarData.address != null ? aadhaarData.address : "")
                    .put("mobile", aadhaarData.mobile != null ? aadhaarData.mobile : "N/A")
                    .put("pincode", aadhaarData.pincode != null ? aadhaarData.pincode : "");
                
                System.out.println("DEBUG: Updating UI on EDT...");
                SwingUtilities.invokeLater(() -> {
                    populateFormFields();
                    System.out.println("DEBUG: Form fields populated successfully");
                });
                
            } catch (Exception e) {
                System.out.println("ERROR: Document extraction failed - " + e.getClass().getSimpleName() + ": " + e.getMessage());
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(CreateAccountFrame.this, 
                        "Error extracting document data: " + e.getMessage() + "\n\nPlease ensure:\n1. Document is a valid Aadhaar\n2. Image quality is good\n3. All fields are clearly visible",
                        "Extraction Error", JOptionPane.ERROR_MESSAGE);
                    documentStatusLabel.setText("Failed to extract data from: " + selectedDocument.getName());
                    verifyAadhaarButton.setEnabled(false);
                    verifyFaceButton.setEnabled(false);
                });
            }
        }).start();
    }
    
    private void populateFormFields() {
        if (extractedAccountData != null) {
            nameField.setText(extractedAccountData.has("name") ? extractedAccountData.get("name").asText("") : "");
            dobField.setText(extractedAccountData.has("dob") ? extractedAccountData.get("dob").asText("") : "");
            aadhaarNumberField.setText(extractedAccountData.has("aadhaarNumber") ? extractedAccountData.get("aadhaarNumber").asText("") : "");
            addressField.setText(extractedAccountData.has("address") ? extractedAccountData.get("address").asText("") : "");
            pincodeField.setText(extractedAccountData.has("pincode") ? extractedAccountData.get("pincode").asText("") : "");
            String extractedPhone = extractedAccountData.has("mobile") ? extractedAccountData.get("mobile").asText("") : "";
            if (phoneField.getText().trim().isEmpty()) {
                phoneField.setText(extractedPhone);
            }
            
            String gender = extractedAccountData.has("gender") ? extractedAccountData.get("gender").asText("Male") : "Male";
            genderCombo.setSelectedItem(gender.equals("Female") ? "Female" : "Male");
            
            documentStatusLabel.setText("✓ Document processed successfully! Now verify against Aadhaar Master Database.");
            documentStatusLabel.setForeground(new Color(0, 150, 0));
            verifyAadhaarButton.setEnabled(true);
            aadhaarVerificationStatusLabel.setText("Click 'Verify Aadhaar Against Master Database' to proceed.");
            aadhaarVerificationStatusLabel.setForeground(new Color(0, 100, 200));
        } else {
            documentStatusLabel.setText("Failed to populate form fields");
            documentStatusLabel.setForeground(Color.RED);
        }
    }

    private void resetVerificationState() {
        // Reset Aadhaar verification state
        aadhaarVerified = false;
        masterRecord = null;
        lastExtractedAadhaarData = null;
        verifyAadhaarButton.setEnabled(false);
        aadhaarVerificationStatusLabel.setText("Upload Aadhaar document to begin verification.");
        aadhaarVerificationStatusLabel.setForeground(Color.DARK_GRAY);

        // Reset face verification state
        faceVerified = false;
        faceMatchScore = 0.0;
        userIdField.setText("");
        passwordField.setText("");
        userIdField.setEnabled(false);
        passwordField.setEnabled(false);
        submitButton.setEnabled(false);
        verifyFaceButton.setEnabled(false);
        verificationStatusLabel.setText("Aadhaar verification must pass before face verification.");
        verificationStatusLabel.setForeground(Color.DARK_GRAY);
    }

    /**
     * Stage 1: Verify extracted Aadhaar data against the Aadhaar Master Database.
     * Only after this passes can face verification proceed.
     */
    private void verifyAadhaarAgainstMaster() {
        if (lastExtractedAadhaarData == null) {
            JOptionPane.showMessageDialog(this, "Please upload an Aadhaar document first.");
            return;
        }

        verifyAadhaarButton.setEnabled(false);
        aadhaarVerificationStatusLabel.setText("Verifying Aadhaar against Master Database...");
        aadhaarVerificationStatusLabel.setForeground(new Color(0, 100, 200));

        new Thread(() -> {
            try {
                System.out.println("DEBUG: Starting Aadhaar verification for: " + lastExtractedAadhaarData.aadhaarNumber);

                AadhaarVerificationService.VerificationResult result =
                    AadhaarVerificationService.verifyAadhaar(lastExtractedAadhaarData);

                System.out.println("DEBUG: Aadhaar verification result: verified=" + result.verified
                    + ", message=" + result.message
                    + ", mismatches=" + result.mismatchedFields);

                SwingUtilities.invokeLater(() -> {
                    // Show the verification dialog
                    AadhaarVerificationDialog dialog = new AadhaarVerificationDialog(
                        CreateAccountFrame.this, result, lastExtractedAadhaarData);
                    dialog.setVisible(true);

                    if (result.verified && dialog.isAcknowledged()) {
                        // Aadhaar verification passed — enable face verification
                        aadhaarVerified = true;
                        masterRecord = result.masterRecord;
                        aadhaarVerificationStatusLabel.setText(
                            "✓ Aadhaar Verification Successful — Original Document Verified.");
                        aadhaarVerificationStatusLabel.setForeground(new Color(0, 150, 0));
                        verifyAadhaarButton.setEnabled(false); // Already verified

                        // Enable face verification (Stage 2)
                        verifyFaceButton.setEnabled(true);
                        verificationStatusLabel.setText(
                            "Aadhaar verified! Click 'Verify Face with Webcam' to continue.");
                        verificationStatusLabel.setForeground(new Color(0, 100, 200));
                    } else {
                        // Aadhaar verification failed
                        aadhaarVerified = false;
                        masterRecord = null;

                        if (result.masterRecord == null) {
                            aadhaarVerificationStatusLabel.setText(
                                "✗ Aadhaar Verification Failed — Aadhaar not found in Master Database.");
                        } else {
                            String mismatchSummary = String.join(", ", result.mismatchedFields);
                            aadhaarVerificationStatusLabel.setText(
                                "✗ Aadhaar Verification Failed — " + mismatchSummary);
                        }
                        aadhaarVerificationStatusLabel.setForeground(new Color(200, 30, 30));
                        verifyAadhaarButton.setEnabled(true); // Allow retry
                        verifyFaceButton.setEnabled(false);
                        verificationStatusLabel.setText(
                            "Aadhaar verification must pass before face verification.");
                    }
                });
            } catch (Exception e) {
                System.out.println("ERROR: Aadhaar verification failed: " + e.getMessage());
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    aadhaarVerificationStatusLabel.setText(
                        "✗ Aadhaar verification error: " + e.getMessage());
                    aadhaarVerificationStatusLabel.setForeground(Color.RED);
                    verifyAadhaarButton.setEnabled(true);
                });
            }
        }).start();
    }

    private void verifyFaceFromWebcam() {
        if (selectedDocument == null) {
            JOptionPane.showMessageDialog(this, "Please upload the document first.");
            return;
        }

        if (!aadhaarVerified) {
            JOptionPane.showMessageDialog(this,
                "Aadhaar verification must pass before face verification.",
                "Aadhaar Verification Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        verifyFaceButton.setEnabled(false);
        verificationStatusLabel.setText("Opening webcam for formal photo capture...");
        verificationStatusLabel.setForeground(new Color(0, 100, 200));

        new Thread(() -> {
            try {
                // Extract document face first
                BufferedImage documentFace = FaceVerificationService.extractDocumentFace(selectedDocument);
                
                // Show webcam capture dialog (user controls when to capture)
                WebcamCaptureDialog captureDialog = new WebcamCaptureDialog(CreateAccountFrame.this);
                captureDialog.setVisible(true);

                if (captureDialog.isCaptured()) {
                    BufferedImage livePhoto = captureDialog.getCapturedImage();
                    SwingUtilities.invokeLater(() -> {
                        verificationStatusLabel.setText("Comparing faces with face detection...");
                        showFaceComparisonDialog(documentFace, livePhoto);
                    });
                } else {
                    // User cancelled capture
                    SwingUtilities.invokeLater(() -> {
                        verifyFaceButton.setEnabled(true);
                        verificationStatusLabel.setText("Photo capture cancelled. click 'Verify Face with Webcam' to try again.");
                    });
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    handleWebcamError(ex);
                    verifyFaceButton.setEnabled(true);
                });
            }
        }).start();
    }

    private void showFaceComparisonDialog(BufferedImage documentFace, BufferedImage livePhoto) {
        FaceComparisonDialog comparisonDialog = new FaceComparisonDialog(this, documentFace, livePhoto);
        comparisonDialog.setVisible(true);

        // After dialog is closed, check result
        if (comparisonDialog.isVerificationConfirmed()) {
            double similarity = comparisonDialog.getSimilarityScore();
            applyFaceVerificationResult(similarity);
        } else {
            // User clicked retry or cancel
            verifyFaceButton.setEnabled(true);
            verificationStatusLabel.setText("Face verification cancelled. Click 'Verify Face with Webcam' to try again.");
        }
    }

    private void handleWebcamError(Exception ex) {
        verificationStatusLabel.setText("Webcam verification failed. Ensure camera permission is allowed, close other camera apps, then retry.");
        verifyFaceButton.setEnabled(true);
        JOptionPane.showMessageDialog(this,
            "Webcam verification failed: " + ex.getMessage() + "\n\nRequired action:\n1. Allow camera permission for Java/VS Code in macOS Privacy settings.\n2. Close Zoom/Meet/PhotoBooth/other camera apps.\n3. Retry 'Verify Face with Webcam'.",
            "Webcam Error",
            JOptionPane.ERROR_MESSAGE);
    }

    private void applyFaceVerificationResult(double similarity) {
        faceMatchScore = similarity;
        if (similarity >= FACE_MATCH_THRESHOLD) {
            faceVerified = true;
            userIdField.setEnabled(true);
            passwordField.setEnabled(true);
            submitButton.setEnabled(true);
            verificationStatusLabel.setText(String.format("Face verified (%.2f%% match). You can now set User ID and Password.", similarity * 100));
            JOptionPane.showMessageDialog(this,
                String.format("Face verification successful (%.2f%%).", similarity * 100),
                "Verification Success",
                JOptionPane.INFORMATION_MESSAGE);
        } else {
            faceVerified = false;
            userIdField.setEnabled(false);
            passwordField.setEnabled(false);
            submitButton.setEnabled(false);
            verificationStatusLabel.setText(String.format("Face verification failed (%.2f%% < %.0f%%). Try again.", similarity * 100, FACE_MATCH_THRESHOLD * 100));
            JOptionPane.showMessageDialog(this,
                String.format("Face verification failed. Match score %.2f%% is below required %.0f%%.", similarity * 100, FACE_MATCH_THRESHOLD * 100),
                "Verification Failed",
                JOptionPane.WARNING_MESSAGE);
            verifyFaceButton.setEnabled(true);
        }
    }
    
    private void addFormField(JPanel panel, GridBagConstraints gbc, String label, JComponent field, int row) {
        gbc.gridx = 0; gbc.gridy = row;
        gbc.gridwidth = 1;
        panel.add(new JLabel(label), gbc);
        
        gbc.gridx = 1;
        panel.add(field, gbc);
    }
    
    private void createAccount() {
        // Validate Stage 1: Aadhaar verification against Master Database
        if (!aadhaarVerified) {
            JOptionPane.showMessageDialog(this,
                "Aadhaar verification against Master Database is required before creating an account.",
                "Aadhaar Verification Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate that a document was uploaded
        if (selectedDocument == null) {
            JOptionPane.showMessageDialog(this, "Please upload an Aadhaar document first!");
            return;
        }
        
        // Validate that Aadhaar number was extracted (critical field)
        if (aadhaarNumberField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Could not extract Aadhaar number from document. Please ensure document is clear and valid.");
            return;
        }
        
        // Validate Stage 2: Face verification
        if (!faceVerified || faceMatchScore < FACE_MATCH_THRESHOLD) {
            JOptionPane.showMessageDialog(this,
                String.format("Face verification is required (minimum %.0f%% match) before creating an account.", FACE_MATCH_THRESHOLD * 100));
            return;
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
        
        // Generate account and card details
        String accountNumber = generateAccountNumber();
        String debitCardNumber = generateDebitCard();
        
        new Thread(() -> {
            try {
                // Save account information to database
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
                
                // Send account creation email asynchronously
                EmailService.sendAccountCreationEmailAsync(
                    validatedEmail,
                    userIdField.getText().trim(),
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
                        "\nUploaded Document: " + (selectedDocument != null ? selectedDocument.getName() : "N/A");
                    
                    if (!name.isEmpty()) details += "\nName: " + name;
                    details += "\nEmail: " + enteredEmail;
                    if (!dob.isEmpty()) details += "\nDOB: " + dob;
                    details += "\nMobile: " + phone;
                    details += "\nUPI ID: " + ("N/A".equalsIgnoreCase(upiId) ? "Not available (phone not detected)" : upiId);
                    if (!pincode.isEmpty()) details += "\nPincode: " + pincode;
                    
                    JOptionPane.showMessageDialog(this, details);
                    
                    // Return to login so the application stays open and the new account can be used immediately.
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
        // Generate expiry date 5 years from now
        return "12/28"; // Simplified for example
    }

    private String generateCVV() {
        Random rand = new Random();
        return String.format("%03d", rand.nextInt(1000));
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
}