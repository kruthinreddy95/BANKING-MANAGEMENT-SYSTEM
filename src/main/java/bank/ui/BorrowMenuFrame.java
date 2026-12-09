package bank.ui;

import bank.service.LoanService;
import bank.service.LoanService.LoanApplication;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.sql.SQLException;
import java.util.List;

public class BorrowMenuFrame extends JFrame {
    private final String userId;
    private final JFrame previousFrame;
    private final DefaultTableModel loanHistoryModel;
    private JPanel rootPanel;

    public BorrowMenuFrame(String userId) {
        this(userId, null);
    }

    public BorrowMenuFrame(String userId, JFrame previousFrame) {
        this.userId = userId;
        this.previousFrame = previousFrame;
        setTitle("Borrow & Credit Line");
        setSize(1040, 620);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        if (this.previousFrame != null) {
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    BorrowMenuFrame.this.previousFrame.setVisible(true);
                }
            });
        }

        String[] columns = {
            "Loan ID", "Type", "Amount", "Tenure (Months)",
            "Interest %", "Document", "Purpose", "Status", "Requested At", "Processed At", "Remarks"
        };
        loanHistoryModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        rootPanel = buildRootPanel();
        add(rootPanel);
        loadLoanHistory();
    }

    public JPanel getRootPanel() {
        return rootPanel;
    }

    private JPanel buildRootPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(16, 16));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        mainPanel.setBackground(Theme.COLOR_BG);

        JPanel topPanel = new JPanel(new BorderLayout(16, 16));
        topPanel.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(0, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel heading = new JLabel("Borrow & Credit Line");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Apply for personal, car, home, or education loans with instant interest calculator.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.COLOR_TEXT_SECONDARY);
        titleBlock.add(heading);
        titleBlock.add(subtitle);

        topPanel.add(titleBlock, BorderLayout.WEST);

        if (previousFrame != null) {
            JButton backButton = new JButton("Back");
            styleSecondaryButton(backButton);
            backButton.addActionListener(e -> {
                previousFrame.setVisible(true);
                dispose();
            });
            JPanel backPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            backPanel.setOpaque(false);
            backPanel.add(backButton);
            topPanel.add(backPanel, BorderLayout.EAST);
        }

        JPanel loanButtonsPanel = new JPanel(new GridLayout(2, 3, 10, 10));
        loanButtonsPanel.setOpaque(false);
        addLoanButton(loanButtonsPanel, "Personal Loan");
        addLoanButton(loanButtonsPanel, "Car Loan");
        addLoanButton(loanButtonsPanel, "Home Loan");
        addLoanButton(loanButtonsPanel, "Education Loan");
        addLoanButton(loanButtonsPanel, "Agriculture Loan");

        JButton refreshButton = new JButton("Refresh Applications");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> loadLoanHistory());
        loanButtonsPanel.add(refreshButton);

        JPanel northPanel = new JPanel(new BorderLayout(12, 12));
        northPanel.setOpaque(false);
        northPanel.add(topPanel, BorderLayout.NORTH);
        northPanel.add(loanButtonsPanel, BorderLayout.SOUTH);
        mainPanel.add(northPanel, BorderLayout.NORTH);

        JTable historyTable = new JTable(loanHistoryModel);
        styleTable(historyTable);
        historyTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        historyTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        historyTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        historyTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        historyTable.getColumnModel().getColumn(4).setPreferredWidth(90);
        historyTable.getColumnModel().getColumn(5).setPreferredWidth(180);
        historyTable.getColumnModel().getColumn(6).setPreferredWidth(220);
        historyTable.getColumnModel().getColumn(7).setPreferredWidth(100);
        historyTable.getColumnModel().getColumn(8).setPreferredWidth(170);
        historyTable.getColumnModel().getColumn(9).setPreferredWidth(170);
        historyTable.getColumnModel().getColumn(10).setPreferredWidth(220);

        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.getViewport().setBackground(Theme.COLOR_SURFACE);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        return mainPanel;
    }

    private void addLoanButton(JPanel panel, String loanType) {
        JButton button = new JButton(loanType);
        stylePrimaryButton(button);
        button.addActionListener(e -> openLoanApplicationDialog(loanType));
        panel.add(button);
    }

    private void openLoanApplicationDialog(String loanType) {
        JTextField amountField = new JTextField(16);
        JTextField tenureField = new JTextField(16);
        JTextArea purposeArea = new JTextArea(3, 20);
        JScrollPane purposePane = new JScrollPane(purposeArea);
        JLabel interestLabel = new JLabel("Estimated Interest: Enter amount");
        JLabel docLabel = new JLabel("No document selected");
        JButton uploadDocButton = new JButton("Upload Required Document");
        styleSecondaryButton(uploadDocButton);
        final File[] selectedDoc = new File[1];

        amountField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void refreshRate() {
                try {
                    double amount = Double.parseDouble(amountField.getText().trim());
                    double rate = LoanService.getInterestRateForAmount(amount);
                    interestLabel.setText(String.format("Estimated Interest: %.2f%%", rate));
                } catch (Exception ex) {
                    interestLabel.setText("Estimated Interest: Enter valid amount");
                }
            }

            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refreshRate(); }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refreshRate(); }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refreshRate(); }
        });

        uploadDocButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Loan Documents (PDF/Image/XML)", "pdf", "jpg", "jpeg", "png", "bmp", "gif", "xml"));
            int result = chooser.showOpenDialog(BorrowMenuFrame.this);
            if (result == JFileChooser.APPROVE_OPTION) {
                selectedDoc[0] = chooser.getSelectedFile();
                docLabel.setText("Selected: " + selectedDoc[0].getName());
            }
        });

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Loan Type:"), gbc);
        gbc.gridx = 1;
        panel.add(new JLabel(loanType), gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Loan Amount (₹):"), gbc);
        gbc.gridx = 1;
        panel.add(amountField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Tenure (months):"), gbc);
        gbc.gridx = 1;
        panel.add(tenureField, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        panel.add(interestLabel, gbc);

        gbc.gridy = 4;
        panel.add(uploadDocButton, gbc);

        gbc.gridy = 5;
        panel.add(docLabel, gbc);

        gbc.gridy = 6;
        panel.add(new JLabel("Purpose:"), gbc);

        gbc.gridy = 7;
        panel.add(purposePane, gbc);

        int option = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Apply for " + loanType,
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        double amount;
        int tenure;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
            tenure = Integer.parseInt(tenureField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numeric values for amount and tenure.");
            return;
        }

        String purpose = purposeArea.getText().trim();
        if (purpose.isEmpty()) {
            purpose = "No purpose provided";
        }

        if (selectedDoc[0] == null || !selectedDoc[0].exists()) {
            JOptionPane.showMessageDialog(this, "Please upload the required loan document.");
            return;
        }

        try {
            double interestRate = LoanService.getInterestRateForAmount(amount);
            LoanService.submitLoanApplication(userId, loanType, amount, tenure, purpose, selectedDoc[0]);
            JOptionPane.showMessageDialog(this,
                String.format("Loan application submitted successfully.\nStatus: PENDING\nInterest: %.2f%%\nBank will review your application.", interestRate));
            loadLoanHistory();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Unable to submit application: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadLoanHistory() {
        if (loanHistoryModel == null) return;
        loanHistoryModel.setRowCount(0);
        try {
            List<LoanApplication> history = LoanService.getLoanHistoryForUser(userId);
            for (LoanApplication loan : history) {
                loanHistoryModel.addRow(new Object[] {
                    loan.loanId,
                    safe(loan.loanType),
                    String.format("%.2f", loan.loanAmount),
                    loan.tenureMonths,
                    String.format("%.2f", loan.interestRate),
                    safe(loan.loanDocumentName),
                    safe(loan.purpose),
                    safe(loan.status),
                    loan.requestedAt,
                    loan.processedAt,
                    safe(loan.adminRemarks)
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to load loan history: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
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
