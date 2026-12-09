package bank.ui;

import bank.service.BankingServicePortalService;
import bank.service.DematTradingService;
import bank.service.DematTradingService.DematAccountInfo;
import bank.service.DematTradingService.DematTrade;
import bank.service.StockMarketService;
import bank.service.StockMarketService.StockQuote;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;

public class InvestMenuFrame extends JFrame {
    private final String userId;
    private final JFrame previousFrame;
    private final DefaultTableModel tradesTableModel;
    private final JLabel dematStatusLabel;
    private JPanel rootPanel;

    public InvestMenuFrame(String userId) {
        this(userId, null);
    }

    public InvestMenuFrame(String userId, JFrame previousFrame) {
        this.userId = userId;
        this.previousFrame = previousFrame;

        setTitle("Investments & Demat");
        setSize(1180, 720);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        if (this.previousFrame != null) {
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    InvestMenuFrame.this.previousFrame.setVisible(true);
                }
            });
        }

        String[] columns = {"Trade ID", "Type", "Symbol", "Qty", "Price", "Total", "Status", "Created At"};
        tradesTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        dematStatusLabel = new JLabel("Demat Status: Checking...");
        dematStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        rootPanel = buildRootPanel();
        add(rootPanel);

        refreshDematStatus();
        loadTradeHistory();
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
        JLabel heading = new JLabel("Investments & Demat Trading");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Activate Demat accounts, trade stocks live, and manage portfolios.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.COLOR_TEXT_SECONDARY);

        titleBlock.add(heading);
        titleBlock.add(subtitle);
        titleBlock.add(dematStatusLabel);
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
        root.add(topPanel, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 14));
        cards.setOpaque(false);
        cards.add(createActionCard("Open Demat", "Activate demat account (opening charges apply).", "Activate", e -> showDematOptions()));
        cards.add(createActionCard("Trade (BUY/SELL)", "Place equity trades from your linked savings balance.", "Place Trade", e -> openTradeDialog()));
        cards.add(createActionCard("Demat Details", "View DP ID, BO ID, and broker details.", "View Details", e -> showDematAccountInfo()));
        cards.add(createActionCard("Mutual Fund SIP", "Activate SIP and auto-debit first installment.", "Activate SIP", e -> showMutualFundOptions()));

        JTable tradesTable = new JTable(tradesTableModel);
        styleTable(tradesTable);
        tradesTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        tradesTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        tradesTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        tradesTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        tradesTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        tradesTable.getColumnModel().getColumn(5).setPreferredWidth(130);
        tradesTable.getColumnModel().getColumn(6).setPreferredWidth(110);
        tradesTable.getColumnModel().getColumn(7).setPreferredWidth(180);

        JPanel historyCard = new JPanel(new BorderLayout(8, 8));
        Theme.styleCard(historyCard);

        JPanel historyActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        historyActions.setOpaque(false);
        JButton refreshButton = new JButton("Refresh Trade History");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> loadTradeHistory());

        JButton moreServicesButton = new JButton("More Investment Services");
        styleSecondaryButton(moreServicesButton);
        moreServicesButton.addActionListener(e -> openChildFrame(new BankingServicesFrame(userId, this)));
        historyActions.add(refreshButton);
        historyActions.add(moreServicesButton);

        historyCard.add(historyActions, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(tradesTable);
        scrollPane.getViewport().setBackground(Theme.COLOR_SURFACE);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        historyCard.add(scrollPane, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);
        center.add(historyCard, BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);
        return root;
    }

    private void showDematOptions() {
        JTextField nomineeField = new JTextField();
        JTextField tradingExperienceField = new JTextField();

        Object[] message = {
            "Nominee Name:", nomineeField,
            "Trading Experience (years):", tradingExperienceField
        };

        int result = JOptionPane.showConfirmDialog(this, message, "Demat Account Request", JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String details = "nominee=" + nomineeField.getText().trim() + ";experienceYears=" + tradingExperienceField.getText().trim() + ";source=InvestMenu";
        submitServiceRequest("DEMAT_ACCOUNT", details, "Demat service activated successfully. Email notification sent.");
    }

    private void openTradeDialog() {
        JComboBox<String> tradeTypeBox = new JComboBox<>(new String[] {"BUY", "SELL"});
        JTextField searchField = new JTextField();
        JTextField selectedSymbolField = new JTextField();
        selectedSymbolField.setEditable(false);
        JTextField quantityField = new JTextField();
        JTextField priceField = new JTextField();

        DefaultTableModel stockModel = new DefaultTableModel(new String[] {"Symbol", "Company", "Market Price"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable stockTable = new JTable(stockModel);
        styleTable(stockTable);
        stockTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stockTable.getColumnModel().getColumn(0).setPreferredWidth(130);
        stockTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        stockTable.getColumnModel().getColumn(2).setPreferredWidth(120);

        populateStockTable(stockModel, StockMarketService.getAllQuotes());

        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void refresh() {
                populateStockTable(stockModel, StockMarketService.searchQuotes(searchField.getText()));
            }

            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
        });

        stockTable.getSelectionModel().addListSelectionListener(e -> {
            int selectedRow = stockTable.getSelectedRow();
            if (selectedRow >= 0) {
                String symbol = String.valueOf(stockTable.getValueAt(selectedRow, 0));
                String marketPrice = String.valueOf(stockTable.getValueAt(selectedRow, 2));
                selectedSymbolField.setText(symbol);
                priceField.setText(marketPrice);
            }
        });

        JPanel panel = new JPanel(new BorderLayout(8, 8));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Trade Type:"));
        form.add(tradeTypeBox);
        form.add(new JLabel("Search Stock:"));
        form.add(searchField);
        form.add(new JLabel("Selected Symbol:"));
        form.add(selectedSymbolField);
        form.add(new JLabel("Quantity:"));
        form.add(quantityField);
        form.add(new JLabel("Price per Unit (₹):"));
        form.add(priceField);

        panel.add(form, BorderLayout.NORTH);
        JScrollPane stockScroll = new JScrollPane(stockTable);
        stockScroll.setPreferredSize(new Dimension(500, 200));
        panel.add(stockScroll, BorderLayout.CENTER);

        int result = JOptionPane.showConfirmDialog(this, panel, "Place Demat Trade", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        int quantity;
        double price;
        try {
            quantity = Integer.parseInt(quantityField.getText().trim());
            price = Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity and price must be numeric values.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            DematTradingService.TradeResult tradeResult = DematTradingService.placeTrade(
                userId,
                String.valueOf(tradeTypeBox.getSelectedItem()),
                selectedSymbolField.getText().trim(),
                quantity,
                price
            );
            JOptionPane.showMessageDialog(this,
                String.format("Trade successful.\nTrade ID: %d\nTxn No: %s\nTotal: ₹%.2f",
                    tradeResult.tradeId,
                    tradeResult.transactionNo,
                    tradeResult.totalAmount),
                "Trade Recorded",
                JOptionPane.INFORMATION_MESSAGE);
            loadTradeHistory();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Trade Failed", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to place trade: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showDematAccountInfo() {
        try {
            DematAccountInfo account = DematTradingService.getActiveDematAccount(userId);
            if (account == null) {
                JOptionPane.showMessageDialog(this,
                    "No active demat account found. Please activate Demat service first.",
                    "Demat",
                    JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String info = String.format(
                "Demat ID: %d\nDP ID: %s\nBO ID: %s\nBroker: %s\nOpened At: %s\nStatus: %s",
                account.dematId,
                account.dpId,
                account.boId,
                account.brokerName,
                account.openedAt,
                account.status
            );
            JOptionPane.showMessageDialog(this, info, "Demat Account", JOptionPane.INFORMATION_MESSAGE);
            refreshDematStatus();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to fetch demat account: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void populateStockTable(DefaultTableModel model, List<StockQuote> quotes) {
        model.setRowCount(0);
        for (StockQuote quote : quotes) {
            model.addRow(new Object[] {
                quote.symbol,
                quote.company,
                String.format("%.2f", quote.marketPrice)
            });
        }
    }

    private void refreshDematStatus() {
        try {
            DematAccountInfo account = DematTradingService.getActiveDematAccount(userId);
            if (account == null) {
                dematStatusLabel.setText("Demat Status: INACTIVE");
                dematStatusLabel.setForeground(Theme.COLOR_ERROR);
            } else {
                dematStatusLabel.setText("Demat Status: ACTIVE (DP " + account.dpId + ")");
                dematStatusLabel.setForeground(Theme.COLOR_SUCCESS);
            }
        } catch (SQLException ex) {
            dematStatusLabel.setText("Demat Status: Unknown");
            dematStatusLabel.setForeground(Theme.COLOR_ERROR);
        }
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

        JLabel subtitleLabel = new JLabel("<html><body style='width: 200px; color: #6B6B6B; font-size: 11px;'>" + subtitle + "</body></html>");

        JButton actionButton = new JButton(actionText);
        stylePrimaryButton(actionButton);
        actionButton.addActionListener(listener);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(subtitleLabel, BorderLayout.CENTER);
        card.add(actionButton, BorderLayout.SOUTH);
        return card;
    }

    private void loadTradeHistory() {
        if (tradesTableModel == null) return;
        tradesTableModel.setRowCount(0);
        try {
            List<DematTrade> trades = DematTradingService.getTradeHistory(userId);
            for (DematTrade trade : trades) {
                tradesTableModel.addRow(new Object[] {
                    trade.tradeId,
                    trade.tradeType,
                    trade.symbol,
                    trade.quantity,
                    String.format("%.2f", trade.price),
                    String.format("%.2f", trade.totalAmount),
                    trade.status,
                    trade.createdAt
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unable to load trade history: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showMutualFundOptions() {
        JTextField sipAmountField = new JTextField();
        JTextField riskProfileField = new JTextField();

        Object[] message = {
            "SIP Amount (₹):", sipAmountField,
            "Risk Profile (Low/Medium/High):", riskProfileField
        };

        int result = JOptionPane.showConfirmDialog(this, message, "Mutual Fund SIP Request", JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String details = "sipAmount=" + sipAmountField.getText().trim() + ";riskProfile=" + riskProfileField.getText().trim() + ";source=InvestMenu";
        submitServiceRequest("MUTUAL_FUND_SIP", details, "Mutual fund SIP service activated successfully. Email notification sent.");
    }

    private void submitServiceRequest(String serviceCode, String details, String successMessage) {
        try {
            BankingServicePortalService.submitServiceRequest(userId, serviceCode, details);
            JOptionPane.showMessageDialog(this, successMessage, "Submitted", JOptionPane.INFORMATION_MESSAGE);
            refreshDematStatus();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not submit request: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openChildFrame(JFrame frame) {
        setVisible(false);
        frame.setVisible(true);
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
