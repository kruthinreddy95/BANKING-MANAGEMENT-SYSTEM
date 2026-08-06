// InvestMenuFrame.java
package bank.ui;

import javax.swing.*;
import java.awt.*;

public class InvestMenuFrame extends JFrame {
    private String userId;

    public InvestMenuFrame(String userId) {
        this.userId = userId;
        setTitle("Invest Menu");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // Create main panel
        JPanel mainPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Add Demat and Mutual Fund buttons
        JButton dematButton = new JButton("Demat Option");
        dematButton.addActionListener(e -> showDematOptions());
        mainPanel.add(dematButton);

        JButton mutualFundButton = new JButton("Mutual Fund Option");
        mutualFundButton.addActionListener(e -> showMutualFundOptions());
        mainPanel.add(mutualFundButton);

        add(mainPanel);
    }

    private void showDematOptions() {
        // Logic to display demat options (placeholder)
        JOptionPane.showMessageDialog(this, "Demat options displayed here.");
    }

    private void showMutualFundOptions() {
        // Logic to display mutual fund options (placeholder)
        JOptionPane.showMessageDialog(this, "Mutual fund options displayed here.");
    }
}
