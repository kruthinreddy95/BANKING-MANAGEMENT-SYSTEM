// PayMenuFrame.java
package bank.ui;

import javax.swing.*;
import java.awt.*;

public class PayMenuFrame extends JFrame {
    private String userId; // Store userId for use in this frame

    public PayMenuFrame(String userId) {
        this.userId = userId; // Initialize userId
        setTitle("Pay Menu");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // Create main panel
        JPanel mainPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Add UPI, Money Transfer, and Card Transaction buttons
        JButton upiButton = new JButton("UPI");
        upiButton.addActionListener(e -> showUPIInterface());
        mainPanel.add(upiButton);

        JButton moneyTransferButton = new JButton("Money Transfer");
        moneyTransferButton.addActionListener(e -> showMoneyTransferInterface());
        mainPanel.add(moneyTransferButton);

        JButton cardTransactionButton = new JButton("Card Transfer");
        cardTransactionButton.addActionListener(e -> showCardTransferInterface());
        mainPanel.add(cardTransactionButton);

        add(mainPanel);
    }

    private void showUPIInterface() {
        // Input dialog for UPI payment
        JPanel panel = new JPanel(new GridLayout(0, 1));
        JTextField upiIdField = new JTextField();
        JTextField amountField = new JTextField();
        JTextField remarksField = new JTextField();

        panel.add(new JLabel("Enter UPI ID:"));
        panel.add(upiIdField);
        panel.add(new JLabel("Enter Amount:"));
        panel.add(amountField);
        panel.add(new JLabel("Remarks:"));
        panel.add(remarksField);

        int result = JOptionPane.showConfirmDialog(this, panel, "UPI Payment", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            // Process the payment here (e.g., validate inputs)
            String upiId = upiIdField.getText().trim();
            String amount = amountField.getText().trim();
            String remarks = remarksField.getText().trim();

            // Here you can add validation for UPI ID and amount

            // Show success message
            JOptionPane.showMessageDialog(this, "Payment Successful!", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void showMoneyTransferInterface() {
        // Input dialog for Money Transfer
        JPanel panel = new JPanel(new GridLayout(0, 1));
        JTextField accountNumberField = new JTextField();
        JTextField ifscCodeField = new JTextField();
        JTextField bankNameField = new JTextField();
        JTextField amountField = new JTextField();
        JTextField remarksField = new JTextField();

        panel.add(new JLabel("Enter Account Number:"));
        panel.add(accountNumberField);
        panel.add(new JLabel("Enter IFSC Code:"));
        panel.add(ifscCodeField);
        panel.add(new JLabel("Enter Bank Name:"));
        panel.add(bankNameField);
        panel.add(new JLabel("Enter Amount:"));
        panel.add(amountField);
        panel.add(new JLabel("Remarks:"));
        panel.add(remarksField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Money Transfer", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            // Process the payment here (e.g., validate inputs)
            String accountNumber = accountNumberField.getText().trim();
            String ifscCode = ifscCodeField.getText().trim();
            String bankName = bankNameField.getText().trim();
            String amount = amountField.getText().trim();
            String remarks = remarksField.getText().trim();

            // Here you can add validation for inputs

            // Show success message
            JOptionPane.showMessageDialog(this, "Payment Successful!", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void showCardTransferInterface() {
        // Input dialog for Card Transfer
        JPanel panel = new JPanel(new GridLayout(0, 1));
        JTextField cardNumberField = new JTextField();
        JTextField cvvField = new JTextField();
        JTextField expiryField = new JTextField();
        JTextField amountField = new JTextField();

        panel.add(new JLabel("Enter Card Number:"));
        panel.add(cardNumberField);
        panel.add(new JLabel("Enter CVV:"));
        panel.add(cvvField);
        panel.add(new JLabel("Enter Expiry Date (MM/YY):"));
        panel.add(expiryField);
        panel.add(new JLabel("Enter Amount:"));
        panel.add(amountField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Card Transfer", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            // Process the payment here (e.g., validate inputs)
            String cardNumber = cardNumberField.getText().trim();
            String cvv = cvvField.getText().trim();
            String expiry = expiryField.getText().trim();
            String amount = amountField.getText().trim();

            // Here you can add validation for card details and amount

            // Show success message
            JOptionPane.showMessageDialog(this, "Payment Successful!", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
