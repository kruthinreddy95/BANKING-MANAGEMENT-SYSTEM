package bank.ui;

import bank.service.CustomerQueryService;
import bank.service.CustomerQueryService.CustomerQuery;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;

public class CustomerQueryFrame extends JFrame {
    private final String userId;
    private final JFrame previousFrame;
    private final DefaultTableModel queryTableModel;

    public CustomerQueryFrame(String userId, JFrame previousFrame) {
        this.userId = userId;
        this.previousFrame = previousFrame;

        setTitle("Customer Support Queries");
        setSize(1100, 620);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        if (this.previousFrame != null) {
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    previousFrame.setVisible(true);
                }
            });
        }

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel heading = new JLabel("Raise Query / Support Ticket");
        heading.setFont(new Font("SansSerif", Font.BOLD, 20));
        topPanel.add(heading, BorderLayout.WEST);

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> {
            if (previousFrame != null) {
                previousFrame.setVisible(true);
            }
            dispose();
        });
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightPanel.add(backButton);
        topPanel.add(rightPanel, BorderLayout.EAST);
        root.add(topPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new BorderLayout(8, 8));
        formPanel.setBorder(BorderFactory.createTitledBorder("Create New Query Request"));

        JTextField subjectField = new JTextField();
        JTextArea queryTextArea = new JTextArea(4, 20);
        queryTextArea.setLineWrap(true);
        queryTextArea.setWrapStyleWord(true);

        JPanel subjectPanel = new JPanel(new BorderLayout(6, 6));
        subjectPanel.add(new JLabel("Subject:"), BorderLayout.WEST);
        subjectPanel.add(subjectField, BorderLayout.CENTER);

        formPanel.add(subjectPanel, BorderLayout.NORTH);
        formPanel.add(new JScrollPane(queryTextArea), BorderLayout.CENTER);

        JButton submitButton = new JButton("Submit Query");
        JButton refreshButton = new JButton("Refresh My Queries");

        submitButton.addActionListener(e -> {
            String subject = subjectField.getText() == null ? "" : subjectField.getText().trim();
            String queryText = queryTextArea.getText() == null ? "" : queryTextArea.getText().trim();

            try {
                CustomerQueryService.submitQuery(userId, subject, queryText);
                JOptionPane.showMessageDialog(this, "Query request created successfully. Admin will review it soon.");
                subjectField.setText("");
                queryTextArea.setText("");
                loadMyQueries();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Unable to submit query: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        refreshButton.addActionListener(e -> loadMyQueries());

        JPanel formButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formButtons.add(submitButton);
        formButtons.add(refreshButton);
        formPanel.add(formButtons, BorderLayout.SOUTH);

        root.add(formPanel, BorderLayout.CENTER);

        String[] columns = {
            "Query ID", "Subject", "Query", "Status", "Resolution", "Raised At", "Resolved At", "Resolved By"
        };
        queryTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable queryTable = new JTable(queryTableModel);
        queryTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        queryTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        queryTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        queryTable.getColumnModel().getColumn(2).setPreferredWidth(260);
        queryTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        queryTable.getColumnModel().getColumn(4).setPreferredWidth(260);
        queryTable.getColumnModel().getColumn(5).setPreferredWidth(160);
        queryTable.getColumnModel().getColumn(6).setPreferredWidth(160);
        queryTable.getColumnModel().getColumn(7).setPreferredWidth(120);

        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("My Query History"));
        historyPanel.add(new JScrollPane(queryTable), BorderLayout.CENTER);
        root.add(historyPanel, BorderLayout.SOUTH);

        add(root);
        loadMyQueries();
    }

    private void loadMyQueries() {
        queryTableModel.setRowCount(0);
        try {
            List<CustomerQuery> queries = CustomerQueryService.getQueriesByUser(userId);
            for (CustomerQuery query : queries) {
                queryTableModel.addRow(new Object[] {
                    query.queryId,
                    safe(query.subject),
                    safe(query.queryText),
                    safe(query.status),
                    safe(query.resolutionText),
                    query.requestedAt,
                    query.resolvedAt,
                    safe(query.resolvedBy)
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to load query history: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }
}
