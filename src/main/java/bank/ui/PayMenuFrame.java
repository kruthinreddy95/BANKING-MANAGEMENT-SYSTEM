package bank.ui;

import bank.service.TransactionService;
import bank.service.TransactionService.TransactionRecord;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;

public class PayMenuFrame extends JFrame {
    private final String userId;
    private final JFrame previousFrame;
    private DefaultTableModel historyTableModel;
    private final String senderUpiId;
    private JPanel rootPanel;

    public PayMenuFrame(String userId) {
        this(userId, null);
    }

    public PayMenuFrame(String userId, JFrame previousFrame) {
        this.userId = userId;
        this.previousFrame = previousFrame;
        this.senderUpiId = TransactionService.resolveOrCreateUserUpiId(userId);

        setTitle("Payments & Transfers");
        setSize(1240, 720);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        if (this.previousFrame != null) {
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    PayMenuFrame.this.previousFrame.setVisible(true);
                }
            });
        }

        rootPanel = buildRootPanel();
        add(rootPanel);
        loadHistory();
    }

    public JPanel getRootPanel() {
        return rootPanel;
    }

    private JPanel buildRootPanel() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(Theme.COLOR_BG);

        root.add(createHeaderPanel(), BorderLayout.NORTH);
        root.add(createCenterPanel(), BorderLayout.CENTER);
        root.add(createFooterPanel(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(16, 16));
        header.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(0, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel heading = new JLabel("Payments & Transfers");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Instant UPI transfers, account payments, and card transactions.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.COLOR_TEXT_SECONDARY);
        titleBlock.add(heading);
        titleBlock.add(subtitle);

        JPanel upiCard = new JPanel(new BorderLayout(8, 8));
        upiCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        upiCard.setBackground(Theme.COLOR_SURFACE);

        JLabel upiTitle = new JLabel("Your Registered UPI ID");
        upiTitle.setFont(Theme.FONT_SMALL_BOLD);
        upiTitle.setForeground(Theme.COLOR_TEXT_SECONDARY);

        JTextField upiField = new JTextField(senderUpiId == null ? "Not available" : senderUpiId);
        upiField.setEditable(false);
        styleInputField(upiField);

        JButton copyButton = new JButton("Copy");
        styleSecondaryButton(copyButton);
        copyButton.addActionListener(e -> copyUpiId(upiField.getText()));

        JPanel row = new JPanel(new BorderLayout(8, 8));
        row.setOpaque(false);
        row.add(upiField, BorderLayout.CENTER);
        row.add(copyButton, BorderLayout.EAST);

        upiCard.add(upiTitle, BorderLayout.NORTH);
        upiCard.add(row, BorderLayout.CENTER);

        header.add(titleBlock, BorderLayout.WEST);
        header.add(upiCard, BorderLayout.EAST);
        return header;
    }

    private JComponent createCenterPanel() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BODY_BOLD);
        tabs.setBackground(Theme.COLOR_SURFACE);
        tabs.setForeground(Theme.COLOR_TEXT_PRIMARY);

        tabs.addTab("Quick Transfer Options", createQuickPayPanel());
        tabs.addTab("Payment History", createHistoryPanel());
        return tabs;
    }

    private JPanel createQuickPayPanel() {
        JPanel panel = new JPanel(new BorderLayout(16, 16));
        panel.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 14));
        cards.setOpaque(false);
        cards.add(createActionCard(
            "UPI Transfer",
            "Send funds instantly using a VPA UPI ID or phone number.",
            "Pay via UPI",
            e -> showUPIInterface()
        ));
        cards.add(createActionCard(
            "Bank Transfer",
            "Direct money transfer to any bank account number.",
            "Account Transfer",
            e -> showMoneyTransferInterface()
        ));
        cards.add(createActionCard(
            "Card Payment",
            "Use card details for secure merchant or user transfer.",
            "Pay by Card",
            e -> showCardTransferInterface()
        ));

        JPanel info = new JPanel(new BorderLayout());
        info.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        info.setBackground(Theme.COLOR_SURFACE);

        JTextArea notes = new JTextArea(
            "UPI Transfer Note:\n" +
            "• Mobile UPI format: 9876543210@upi\n" +
            "• You can enter either the full UPI address or 10-digit phone number.\n" +
            "• All debit transfers send immediate confirmation emails and record in your ledger.");
        notes.setEditable(false);
        notes.setOpaque(false);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setFont(Theme.FONT_BODY);
        notes.setForeground(Theme.COLOR_TEXT_SECONDARY);
        info.add(notes, BorderLayout.CENTER);

        panel.add(cards, BorderLayout.NORTH);
        panel.add(info, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        String[] columns = {
            "Txn No", "From Account", "To Account", "Channel", "Reference", "Amount", "Remarks", "Status", "Created At"
        };
        historyTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable historyTable = new JTable(historyTableModel);
        styleTable(historyTable);
        historyTable.getColumnModel().getColumn(0).setPreferredWidth(190);
        historyTable.getColumnModel().getColumn(1).setPreferredWidth(130);
        historyTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        historyTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        historyTable.getColumnModel().getColumn(4).setPreferredWidth(220);
        historyTable.getColumnModel().getColumn(5).setPreferredWidth(90);
        historyTable.getColumnModel().getColumn(6).setPreferredWidth(190);
        historyTable.getColumnModel().getColumn(7).setPreferredWidth(90);
        historyTable.getColumnModel().getColumn(8).setPreferredWidth(180);

        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.getViewport().setBackground(Theme.COLOR_SURFACE);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));

        JButton refreshButton = new JButton("Refresh History");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> loadHistory());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        actions.add(refreshButton);

        panel.add(actions, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createFooterPanel() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);

        if (previousFrame != null) {
            JButton backButton = new JButton("Back");
            styleSecondaryButton(backButton);
            backButton.addActionListener(e -> {
                previousFrame.setVisible(true);
                dispose();
            });
            footer.add(backButton);
        }
        return footer;
    }

    private JPanel createActionCard(String title, String subtitle, String actionText, java.awt.event.ActionListener listener) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
            BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));
        card.setBackground(Theme.COLOR_SURFACE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_HEADING);
        titleLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("<html><body style='width: 220px; color: #6B6B6B; font-family: sans-serif; font-size: 11px;'>" + subtitle + "</body></html>");

        JButton actionButton = new JButton(actionText);
        stylePrimaryButton(actionButton);
        actionButton.addActionListener(listener);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(subtitleLabel, BorderLayout.CENTER);
        card.add(actionButton, BorderLayout.SOUTH);
        return card;
    }

    private void copyUpiId(String value) {
        if (value == null || value.trim().isEmpty() || "Not available".equalsIgnoreCase(value.trim())) {
            JOptionPane.showMessageDialog(this, "No UPI ID is available to copy.", "UPI", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(value.trim()), null);
        JOptionPane.showMessageDialog(this, "UPI ID copied to clipboard.", "UPI", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showUPIInterface() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 8, 8));
        JTextField beneficiaryUpiField = new JTextField();
        JTextField amountField = new JTextField();
        JTextField remarksField = new JTextField();

        if (senderUpiId == null || senderUpiId.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "UPI ID is not available. Please update a valid 10-digit phone number in your profile.",
                "UPI Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        panel.add(new JLabel("Beneficiary UPI ID or Phone Number:"));
        panel.add(beneficiaryUpiField);
        panel.add(new JLabel("Amount (₹):"));
        panel.add(amountField);
        panel.add(new JLabel("Remarks:"));
        panel.add(remarksField);

        int result = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Send Money via UPI",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String recipientInput = beneficiaryUpiField.getText() == null ? "" : beneficiaryUpiField.getText().trim();
        String amountText = amountField.getText() == null ? "" : amountField.getText().trim();
        String remarks = remarksField.getText() == null ? "" : remarksField.getText().trim();

        if (recipientInput.isEmpty() || amountText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Recipient UPI ID / Phone and Amount are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid positive transfer amount.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            TransactionService.transferByUpi(userId, recipientInput, amount, senderUpiId, remarks);
            JOptionPane.showMessageDialog(this, "UPI Payment of ₹" + String.format("%.2f", amount) + " completed successfully.");
            loadHistory();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "🚨 Security Alert - Transaction Blocked", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Transfer Failed", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error during UPI transfer: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showMoneyTransferInterface() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 8, 8));
        JTextField toAccountField = new JTextField();
        JTextField amountField = new JTextField();
        JTextField remarksField = new JTextField();

        panel.add(new JLabel("Target Account Number:"));
        panel.add(toAccountField);
        panel.add(new JLabel("Amount (₹):"));
        panel.add(amountField);
        panel.add(new JLabel("Remarks:"));
        panel.add(remarksField);

        int result = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Direct Bank Account Transfer",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String toAccount = toAccountField.getText() == null ? "" : toAccountField.getText().trim();
        String amountText = amountField.getText() == null ? "" : amountField.getText().trim();
        String remarks = remarksField.getText() == null ? "" : remarksField.getText().trim();

        if (toAccount.isEmpty() || amountText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Target Account Number and Amount are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid positive transfer amount.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            TransactionService.transferBetweenAccounts(userId, toAccount, amount, "NEFT", "NEFT_TRANSFER", remarks);
            JOptionPane.showMessageDialog(this, "Account Transfer of ₹" + String.format("%.2f", amount) + " completed successfully.");
            loadHistory();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "🚨 Security Alert - Transaction Blocked", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Transfer Failed", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error during account transfer: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showCardTransferInterface() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 8, 8));
        JTextField cardNumberField = new JTextField();
        JTextField expiryField = new JTextField();
        JPasswordField cvvField = new JPasswordField();
        JTextField recipientField = new JTextField();
        JTextField amountField = new JTextField();

        panel.add(new JLabel("Debit Card Number (16 digits):"));
        panel.add(cardNumberField);
        panel.add(new JLabel("Expiry (MM/YY):"));
        panel.add(expiryField);
        panel.add(new JLabel("CVV (3 digits):"));
        panel.add(cvvField);
        panel.add(new JLabel("Recipient Account Number:"));
        panel.add(recipientField);
        panel.add(new JLabel("Amount (₹):"));
        panel.add(amountField);

        int result = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Card-Based Payment",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String cardNumber = cardNumberField.getText() == null ? "" : cardNumberField.getText().trim();
        String expiry = expiryField.getText() == null ? "" : expiryField.getText().trim();
        String cvv = new String(cvvField.getPassword()).trim();
        String recipient = recipientField.getText() == null ? "" : recipientField.getText().trim();
        String amountText = amountField.getText() == null ? "" : amountField.getText().trim();

        if (cardNumber.isEmpty() || expiry.isEmpty() || cvv.isEmpty() || recipient.isEmpty() || amountText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All card payment fields are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid positive transfer amount.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            String cardRef = "Card ending ****" + (cardNumber.length() >= 4 ? cardNumber.substring(cardNumber.length() - 4) : "1234");
            TransactionService.transferBetweenAccounts(userId, recipient, amount, "CARD", cardRef, "Card transfer payment");
            JOptionPane.showMessageDialog(this, "Card Transfer of ₹" + String.format("%.2f", amount) + " completed successfully.");
            loadHistory();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "🚨 Security Alert - Transaction Blocked", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Card Payment Failed", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error during card transfer: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadHistory() {
        if (historyTableModel == null) return;
        historyTableModel.setRowCount(0);
        try {
            List<TransactionRecord> records = TransactionService.getUserTransactions(userId);
            for (TransactionRecord r : records) {
                historyTableModel.addRow(new Object[] {
                    safe(r.transactionNo),
                    safe(r.fromAccountNumber),
                    safe(r.toAccountNumber),
                    safe(r.channel),
                    safe(r.referenceValue),
                    String.format("%.2f", r.amount),
                    safe(r.remarks),
                    safe(r.status),
                    r.createdAt == null ? "N/A" : r.createdAt.toString()
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load payment history: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String safe(String v) {
        return v == null || v.trim().isEmpty() ? "N/A" : v;
    }

    private void styleInputField(JTextField field) {
        Theme.styleInputField(field);
    }

    private void stylePrimaryButton(JButton btn) {
        Theme.stylePrimaryButton(btn);
    }

    private void styleSecondaryButton(JButton btn) {
        Theme.styleSecondaryButton(btn);
    }

    private void styleTable(JTable table) {
        Theme.styleTable(table);
    }
}
