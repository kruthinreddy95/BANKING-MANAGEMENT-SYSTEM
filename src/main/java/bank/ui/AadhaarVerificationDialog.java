package bank.ui;

import bank.service.AadhaarVerificationService.VerificationResult;
import bank.service.AadhaarVerificationService.AadhaarMasterRecord;
import bank.service.AadhaarParserService;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.List;

/**
 * Modal dialog that displays the result of Aadhaar verification
 * against the master database. Shows a side-by-side comparison of
 * extracted vs master data with green checkmarks for matches and
 * red X marks for mismatches.
 */
public class AadhaarVerificationDialog extends JDialog {

    private final VerificationResult result;
    private final AadhaarParserService.AadhaarData extractedData;
    private boolean acknowledged = false;

    private static final Color GREEN_PASS = new Color(0, 150, 0);
    private static final Color RED_FAIL = new Color(200, 30, 30);
    private static final Color BG_PASS = new Color(230, 255, 230);
    private static final Color BG_FAIL = new Color(255, 230, 230);
    private static final Color HEADER_BG = new Color(63, 81, 181);
    private static final Font HEADER_FONT = new Font("Arial", Font.BOLD, 18);
    private static final Font FIELD_FONT = new Font("Arial", Font.PLAIN, 13);
    private static final Font STATUS_FONT = new Font("Arial", Font.BOLD, 14);
    private static final Font DECISION_FONT = new Font("Arial", Font.BOLD, 20);

    public AadhaarVerificationDialog(JFrame parent,
                                      VerificationResult result,
                                      AadhaarParserService.AadhaarData extractedData) {
        super(parent, "Aadhaar Verification Result", true);
        this.result = result;
        this.extractedData = extractedData;
        initializeUI();
    }

    private void initializeUI() {
        setSize(750, 580);
        setLocationRelativeTo(getParent());
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 0));

        // ── Header ──
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(HEADER_BG);
        headerPanel.setPreferredSize(new Dimension(750, 50));
        JLabel headerLabel = new JLabel("Aadhaar Verification Against Master Database");
        headerLabel.setFont(HEADER_FONT);
        headerLabel.setForeground(Color.WHITE);
        headerPanel.add(headerLabel);
        root.add(headerPanel, BorderLayout.NORTH);

        // ── Content ──
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 10, 20));

        // Decision banner
        JPanel decisionPanel = createDecisionBanner();
        contentPanel.add(decisionPanel);
        contentPanel.add(Box.createVerticalStrut(12));

        if (result.masterRecord != null) {
            // Field comparison table
            JPanel comparisonPanel = createComparisonPanel();
            contentPanel.add(comparisonPanel);
            contentPanel.add(Box.createVerticalStrut(12));
        }

        // Mismatch details (if any)
        if (!result.mismatchedFields.isEmpty()) {
            JPanel mismatchPanel = createMismatchPanel();
            contentPanel.add(mismatchPanel);
            contentPanel.add(Box.createVerticalStrut(8));
        }

        // Message
        JPanel messagePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel messageLabel = new JLabel(result.message);
        messageLabel.setFont(STATUS_FONT);
        messageLabel.setForeground(result.verified ? GREEN_PASS : RED_FAIL);
        messagePanel.add(messageLabel);
        contentPanel.add(messagePanel);

        JScrollPane scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        root.add(scrollPane, BorderLayout.CENTER);

        // ── Button ──
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton okButton = new JButton(result.verified ? "Continue to Face Verification →" : "Close");
        okButton.setFont(new Font("Arial", Font.BOLD, 14));
        okButton.setPreferredSize(new Dimension(280, 38));
        if (result.verified) {
            okButton.setBackground(GREEN_PASS);
            okButton.setForeground(Color.WHITE);
        }
        okButton.addActionListener(e -> {
            acknowledged = true;
            dispose();
        });
        buttonPanel.add(okButton);
        root.add(buttonPanel, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel createDecisionBanner() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        panel.setBackground(result.verified ? BG_PASS : BG_FAIL);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(result.verified ? GREEN_PASS : RED_FAIL, 2),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));

        String icon = result.verified ? "✓" : "✗";
        String text = result.verified
            ? "Aadhaar Verification Successful"
            : "Aadhaar Verification Failed";

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setFont(DECISION_FONT);
        iconLabel.setForeground(result.verified ? GREEN_PASS : RED_FAIL);

        JLabel textLabel = new JLabel(text);
        textLabel.setFont(DECISION_FONT);
        textLabel.setForeground(result.verified ? GREEN_PASS : RED_FAIL);

        panel.add(iconLabel);
        panel.add(textLabel);
        return panel;
    }

    private JPanel createComparisonPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        TitledBorder border = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.GRAY),
            "Field Comparison — Uploaded vs Master Database"
        );
        border.setTitleFont(new Font("Arial", Font.BOLD, 13));
        panel.setBorder(border);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 8, 4, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Column headers
        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0.1;
        panel.add(createHeaderLabel("Status"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.2;
        panel.add(createHeaderLabel("Field"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.35;
        panel.add(createHeaderLabel("Uploaded Document"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.35;
        panel.add(createHeaderLabel("Master Database"), gbc);

        AadhaarMasterRecord master = result.masterRecord;
        List<String> mismatches = result.mismatchedFields;

        addComparisonRow(panel, gbc, 1, "Aadhaar Number",
            safe(extractedData.aadhaarNumber), safe(master.aadhaarNumber),
            !mismatches.contains("Aadhaar Number Mismatch"));

        addComparisonRow(panel, gbc, 2, "Full Name",
            safe(extractedData.name), safe(master.fullName),
            !mismatches.contains("Name Mismatch"));

        addComparisonRow(panel, gbc, 3, "Date of Birth",
            safe(extractedData.dob), safe(master.dob),
            !mismatches.contains("Date of Birth Mismatch"));

        addComparisonRow(panel, gbc, 4, "Gender",
            safe(extractedData.gender), safe(master.gender),
            !mismatches.contains("Gender Mismatch"));

        addComparisonRow(panel, gbc, 5, "Address",
            safe(extractedData.address), safe(master.address),
            !mismatches.contains("Address Mismatch"));

        if (extractedData.pincode != null && !extractedData.pincode.isEmpty()) {
            addComparisonRow(panel, gbc, 6, "Pincode",
                safe(extractedData.pincode), safe(master.pincode),
                true);
        }

        return panel;
    }

    private void addComparisonRow(JPanel panel, GridBagConstraints gbc,
                                   int row, String fieldName,
                                   String extractedValue, String masterValue,
                                   boolean matches) {
        gbc.gridy = row;

        // Status icon
        gbc.gridx = 0;
        JLabel statusLabel = new JLabel(matches ? "✓" : "✗");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(matches ? GREEN_PASS : RED_FAIL);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(statusLabel, gbc);

        // Field name
        gbc.gridx = 1;
        JLabel fieldLabel = new JLabel(fieldName);
        fieldLabel.setFont(new Font("Arial", Font.BOLD, 12));
        if (!matches) {
            fieldLabel.setForeground(RED_FAIL);
        }
        panel.add(fieldLabel, gbc);

        // Extracted value
        gbc.gridx = 2;
        JLabel extractedLabel = new JLabel("<html><body style='width: 180px'>" + extractedValue + "</body></html>");
        extractedLabel.setFont(FIELD_FONT);
        if (!matches) {
            extractedLabel.setForeground(RED_FAIL);
        }
        panel.add(extractedLabel, gbc);

        // Master value
        gbc.gridx = 3;
        JLabel masterLabel = new JLabel("<html><body style='width: 180px'>" + masterValue + "</body></html>");
        masterLabel.setFont(FIELD_FONT);
        if (!matches) {
            masterLabel.setForeground(RED_FAIL);
        }
        panel.add(masterLabel, gbc);
    }

    private JPanel createMismatchPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_FAIL);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(RED_FAIL),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JLabel titleLabel = new JLabel("Mismatched Fields:");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 13));
        titleLabel.setForeground(RED_FAIL);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);

        for (String mismatch : result.mismatchedFields) {
            JLabel mismatchLabel = new JLabel("  ✗ " + mismatch);
            mismatchLabel.setFont(new Font("Arial", Font.PLAIN, 13));
            mismatchLabel.setForeground(RED_FAIL);
            mismatchLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(mismatchLabel);
        }

        return panel;
    }

    private JLabel createHeaderLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 12));
        label.setForeground(HEADER_BG);
        return label;
    }

    private static String safe(String value) {
        return (value == null || value.trim().isEmpty()) ? "N/A" : value.trim();
    }

    /**
     * Returns true if the user acknowledged the result
     * (clicked OK/Continue on a successful verification).
     */
    public boolean isAcknowledged() {
        return acknowledged;
    }
}
