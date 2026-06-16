// BorrowMenuFrame.java
package bank.ui;

import javax.swing.*;
import java.awt.*;

public class BorrowMenuFrame extends JFrame {
    private String userId;

    public BorrowMenuFrame(String userId) {
        this.userId = userId;
        setTitle("Borrow Menu");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // Create main panel
        JPanel mainPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Add Personal Loan, Car Loan, and Home Loan buttons
        JButton personalLoanButton = new JButton("Personal Loan");
        personalLoanButton.addActionListener(e -> showPersonalLoanOptions());
        mainPanel.add(personalLoanButton);

        JButton carLoanButton = new JButton("Car Loan");
        carLoanButton.addActionListener(e -> showCarLoanOptions());
        mainPanel.add(carLoanButton);

        JButton homeLoanButton = new JButton("Home Loan");
        homeLoanButton.addActionListener(e -> showHomeLoanOptions());
        mainPanel.add(homeLoanButton);

        add(mainPanel);
    }

    private void showPersonalLoanOptions() {
        // Logic to display personal loan options (placeholder)
        JOptionPane.showMessageDialog(this, "Personal loan options displayed here.");
    }

    private void showCarLoanOptions() {
        // Logic to display car loan options (placeholder)
        JOptionPane.showMessageDialog(this, "Car loan options displayed here.");
    }

    private void showHomeLoanOptions() {
        // Logic to display home loan options (placeholder)
        JOptionPane.showMessageDialog(this, "Home loan options displayed here.");
    }
}
