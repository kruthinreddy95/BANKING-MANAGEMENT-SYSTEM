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

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(new Color(245, 242, 252));

        root.add(createHeaderPanel(), BorderLayout.NORTH);
        root.add(createCenterPanel(), BorderLayout.CENTER);
        root.add(createFooterPanel(), BorderLayout.SOUTH);

        add(root);
        loadHistory();
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(16, 16));
        header.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(0, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel heading = new JLabel("Payments");
        heading.setFont(new Font("SansSerif", Font.BOLD, 24));
        JLabel subtitle = new JLabel("UPI, account transfers, and card payments in one place.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(new Color(95, 95, 115));
        titleBlock.add(heading);
        titleBlock.add(subtitle);

        JPanel upiCard = new JPanel(new BorderLayout(8, 8));
        upiCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 210, 238), 1, true),
            BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));
        upiCard.setBackground(Color.WHITE);

        JLabel upiTitle = new JLabel("Your UPI ID");
        upiTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        JTextField upiField = new JTextField(senderUpiId == null ? "Not available" : senderUpiId);
        upiField.setEditable(false);
        upiField.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        upiField.setBackground(new Color(250, 248, 255));

        JButton copyButton = new JButton("Copy");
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
        tabs.addTab("Quick Pay", createQuickPayPanel());
        tabs.addTab("Transaction History", createHistoryPanel());
        return tabs;
    }

    private JPanel createQuickPayPanel() {
        JPanel panel = new JPanel(new BorderLayout(16, 16));
        panel.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 14));
        cards.setOpaque(false);
        cards.add(createActionCard(
            "UPI Transfer",
            "Send money using a UPI ID or 10-digit phone number.",
            "Pay Now",
            e -> showUPIInterface()
        ));
        cards.add(createActionCard(
            "Bank Transfer",
            "Move funds to any account number through NEFT-style transfer.",
            "Transfer",
            e -> showMoneyTransferInterface()
        ));
        cards.add(createActionCard(
            "Card Transfer",
            "Use card details for a controlled transfer flow.",
            "Pay by Card",
            e -> showCardTransferInterface()
        ));

        JPanel info = new JPanel(new BorderLayout());
        info.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(228, 228, 240), 1, true),
            BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));
        info.setBackground(Color.WHITE);

        JTextArea notes = new JTextArea(
            "UPI mapping uses the registered mobile number in the form 9876543210@upi.\n" +
            "You can enter either the full UPI ID or just the 10-digit phone number.");
        notes.setEditable(false);
        notes.setOpaque(false);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setFont(new Font("SansSerif", Font.PLAIN, 13));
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
        historyTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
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
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(228, 228, 240), 1, true));

        JButton refreshButton = new JButton("Refresh History");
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

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> {
            if (previousFrame != null) {
                previousFrame.setVisible(true);
            }
            dispose();
        });
        footer.add(backButton);
        return footer;
    }

    private JPanel createActionCard(String title, String subtitle, String actionText, java.awt.event.ActionListener listener) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(222, 214, 236), 1, true),
            BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        card.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        JLabel subtitleLabel = new JLabel("<html><body style='width: 220px;'>" + subtitle + "</body></html>");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitleLabel.setForeground(new Color(92, 92, 110));

        JButton actionButton = new JButton(actionText);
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
                "UPI Not Available",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        JTextField upiIdField = new JTextField(senderUpiId);
        upiIdField.setEditable(false);

        panel.add(new JLabel("Your UPI ID:"));
        panel.add(upiIdField);
        panel.add(new JLabel("Beneficiary UPI ID or Mobile Number:"));
        panel.add(beneficiaryUpiField);
        panel.add(new JLabel("Enter Amount:"));
        panel.add(amountField);
        panel.add(new JLabel("Remarks:"));
        panel.add(remarksField);

        int result = JOptionPane.showConfirmDialog(this, panel, "UPI Payment", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            processUpiTransfer(
                beneficiaryUpiField.getText().trim(),
                amountField.getText().trim(),
                remarksField.getText().trim(),
                senderUpiId
            );
        }
    }

    private void processUpiTransfer(String beneficiaryUpiId, String amountText, String remarks, String senderUpiId) {
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            String txnNo = TransactionService.transferByUpi(
                userId,
                beneficiaryUpiId,
                amount,
                senderUpiId,
                remarks
            );
            JOptionPane.showMessageDialog(this,
                "UPI transaction successful.\nTransaction No: " + txnNo,
                "Success",
                JOptionPane.INFORMATION_MESSAGE);
            loadHistory();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Transaction Failed", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Transaction failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showMoneyTransferInterface() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 8, 8));
        JTextField accountNumberField = new JTextField();
        JTextField amountField = new JTextField();
        JTextField remarksField = new JTextField();

        panel.add(new JLabel("Enter Account Number:"));
        panel.add(accountNumberField);
        panel.add(new JLabel("Enter Amount:"));
        panel.add(amountField);
        panel.add(new JLabel("Remarks:"));
        panel.add(remarksField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Bank Transfer", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            processTransfer(
                "NEFT",
                accountNumberField.getText().trim(),
                amountField.getText().trim(),
                remarksField.getText().trim(),
                null
            );
        }
    }

    private void showCardTransferInterface() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 8, 8));
        JTextField cardNumberField = new JTextField();
        JTextField cvvField = new JTextField();
        JTextField expiryField = new JTextField();
        JTextField beneficiaryAccountField = new JTextField();
        JTextField amountField = new JTextField();

        panel.add(new JLabel("Enter Card Number:"));
        panel.add(cardNumberField);
        panel.add(new JLabel("Enter CVV:"));
        panel.add(cvvField);
        panel.add(new JLabel("Enter Expiry Date (MM/YY):"));
        panel.add(expiryField);
        panel.add(new JLabel("Beneficiary Account Number:"));
        panel.add(beneficiaryAccountField);
        panel.add(new JLabel("Enter Amount:"));
        panel.add(amountField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Card Transfer", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            String reference = "CARD=****" + last4(cardNumberField.getText().trim()) + ",EXP=" + expiryField.getText().trim();
            processTransfer(
                "CARD",
                beneficiaryAccountField.getText().trim(),
                amountField.getText().trim(),
                "Card transfer",
                reference
            );
        }
    }

    private void processTransfer(String channel, String destinationAccount, String amountText, String remarks, String referenceValue) {
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            String txnNo = TransactionService.transferBetweenAccounts(
                userId,
                destinationAccount,
                amount,
                channel,
                referenceValue,
                remarks
            );
            JOptionPane.showMessageDialog(this,
                "Transaction successful.\nTransaction No: " + txnNo,
                "Success",
                JOptionPane.INFORMATION_MESSAGE);
            loadHistory();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Transaction Failed", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Transaction failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadHistory() {
        historyTableModel.setRowCount(0);
        try {
            List<TransactionRecord> records = TransactionService.getUserTransactions(userId);
            for (TransactionRecord record : records) {
                historyTableModel.addRow(new Object[] {
                    safe(record.transactionNo),
                    safe(record.fromAccountNumber),
                    safe(record.toAccountNumber),
                    safe(record.channel),
                    safe(record.referenceValue),
                    String.format("%.2f", record.amount),
                    safe(record.remarks),
                    safe(record.status),
                    record.createdAt
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to load transaction history: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }

    private String last4(String value) {
        if (value == null || value.length() < 4) {
            return "0000";
        }
        return value.substring(value.length() - 4);
    }
}
