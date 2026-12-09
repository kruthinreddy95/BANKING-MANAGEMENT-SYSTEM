package bank.ui;

import bank.service.CustomerQueryService;
import bank.service.CustomerQueryService.CustomerQuery;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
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
    private JPanel rootPanel;

    public CustomerQueryFrame(String userId, JFrame previousFrame) {
        this.userId = userId;
        this.previousFrame = previousFrame;

        setTitle("Customer Support Queries");
        setSize(1100, 680);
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

        String[] columns = {
            "Query ID", "Subject", "Query", "Status", "Resolution", "Raised At", "Resolved At", "Resolved By"
        };
        queryTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        rootPanel = buildRootPanel();
        add(rootPanel);
        loadMyQueries();
    }

    public JPanel getRootPanel() {
        return rootPanel;
    }

    private JPanel buildRootPanel() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(Theme.COLOR_BG);

        JPanel topPanel = new JPanel(new BorderLayout(16, 16));
        topPanel.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(0, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel heading = new JLabel("Raise Support Query & Help Desk");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Submit tickets directly to support or ask our 24/7 Assistant.");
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
            JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            rightPanel.setOpaque(false);
            rightPanel.add(backButton);
            topPanel.add(rightPanel, BorderLayout.EAST);
        }
        root.add(topPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new BorderLayout(10, 10));
        Theme.styleCard(formPanel);

        JLabel formTitle = new JLabel("Submit New Query Ticket");
        formTitle.setFont(Theme.FONT_HEADING);
        formTitle.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JTextField subjectField = new JTextField();
        styleInputField(subjectField);

        JTextArea queryTextArea = new JTextArea(4, 20);
        queryTextArea.setFont(Theme.FONT_BODY);
        queryTextArea.setLineWrap(true);
        queryTextArea.setWrapStyleWord(true);
        queryTextArea.setBackground(Theme.COLOR_SURFACE_SUB);
        queryTextArea.setForeground(Theme.COLOR_TEXT_PRIMARY);
        queryTextArea.setCaretColor(Theme.COLOR_TEXT_PRIMARY);

        JPanel subjectPanel = new JPanel(new BorderLayout(6, 6));
        subjectPanel.setOpaque(false);
        JLabel subLabel = new JLabel("Subject:");
        subLabel.setFont(Theme.FONT_BODY_BOLD);
        subLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);
        subjectPanel.add(subLabel, BorderLayout.WEST);
        subjectPanel.add(subjectField, BorderLayout.CENTER);

        JPanel formTop = new JPanel(new BorderLayout(8, 8));
        formTop.setOpaque(false);
        formTop.add(formTitle, BorderLayout.NORTH);
        formTop.add(subjectPanel, BorderLayout.SOUTH);

        JScrollPane queryScroll = new JScrollPane(queryTextArea);
        queryScroll.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));

        formPanel.add(formTop, BorderLayout.NORTH);
        formPanel.add(queryScroll, BorderLayout.CENTER);

        JButton submitButton = new JButton("Submit Query");
        stylePrimaryButton(submitButton);

        JButton aiHelpButton = new JButton("Ask Assistant");
        styleSecondaryButton(aiHelpButton);

        JButton refreshButton = new JButton("Refresh My Queries");
        styleSecondaryButton(refreshButton);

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

        aiHelpButton.addActionListener(e -> new AiAssistantDialog(this, userId).setVisible(true));
        refreshButton.addActionListener(e -> loadMyQueries());

        JPanel formButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formButtons.setOpaque(false);
        formButtons.add(submitButton);
        formButtons.add(aiHelpButton);
        formButtons.add(refreshButton);
        formPanel.add(formButtons, BorderLayout.SOUTH);

        JTable queryTable = new JTable(queryTableModel);
        styleTable(queryTable);
        queryTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        queryTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        queryTable.getColumnModel().getColumn(2).setPreferredWidth(260);
        queryTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        queryTable.getColumnModel().getColumn(4).setPreferredWidth(260);
        queryTable.getColumnModel().getColumn(5).setPreferredWidth(160);
        queryTable.getColumnModel().getColumn(6).setPreferredWidth(160);
        queryTable.getColumnModel().getColumn(7).setPreferredWidth(120);

        JPanel historyPanel = new JPanel(new BorderLayout());
        Theme.styleCard(historyPanel);

        JLabel historyTitle = new JLabel("Your Support Ticket History");
        historyTitle.setFont(Theme.FONT_HEADING);
        historyTitle.setForeground(Theme.COLOR_TEXT_PRIMARY);
        historyPanel.add(historyTitle, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(queryTable);
        tableScroll.getViewport().setBackground(Theme.COLOR_SURFACE);
        tableScroll.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        historyPanel.add(tableScroll, BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new GridLayout(2, 1, 0, 14));
        centerPanel.setOpaque(false);
        centerPanel.add(formPanel);
        centerPanel.add(historyPanel);

        root.add(centerPanel, BorderLayout.CENTER);
        return root;
    }

    private void loadMyQueries() {
        if (queryTableModel == null) return;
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
            JOptionPane.showMessageDialog(this, "Failed to load queries: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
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
