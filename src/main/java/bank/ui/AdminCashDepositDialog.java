package bank.ui;

import javax.swing.*;
import java.awt.*;

public class AdminCashDepositDialog extends JDialog {
    private final JTextField userIdField;
    private final JTextField amountField;
    private boolean confirmed = false;

    public AdminCashDepositDialog(JFrame parent) {
        super(parent, "Cash Deposit to User", true);
        setSize(350, 220);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 0, 16));
        form.add(new JLabel("User ID:"));
        userIdField = new JTextField();
        form.add(userIdField);
        form.add(new JLabel("Amount (₹):"));
        amountField = new JTextField();
        form.add(amountField);

        add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton depositBtn = new JButton("Deposit");
        JButton cancelBtn = new JButton("Cancel");
        buttons.add(depositBtn);
        buttons.add(cancelBtn);
        add(buttons, BorderLayout.SOUTH);

        depositBtn.addActionListener(e -> {
            confirmed = true;
            setVisible(false);
        });
        cancelBtn.addActionListener(e -> setVisible(false));
    }

    public String getUserId() {
        return userIdField.getText().trim();
    }

    public String getAmount() {
        return amountField.getText().trim();
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
