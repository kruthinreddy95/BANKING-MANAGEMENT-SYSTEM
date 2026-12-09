package bank.ui;

import bank.service.BankingServicePortalService;
import bank.service.BankingServicePortalService.ActiveService;
import bank.service.BankingServicePortalService.PersonalizedOffer;
import bank.service.BankingServicePortalService.ServiceDefinition;
import bank.service.BankingServicePortalService.ServiceRequest;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;

public class BankingServicesFrame extends JFrame {
    private final String userId;
    private final JFrame previousFrame;

    private final DefaultTableModel catalogModel;
    private final DefaultTableModel requestsModel;
    private final DefaultTableModel activeModel;
    private JPanel rootPanel;

    public BankingServicesFrame(String userId) {
        this(userId, null);
    }

    public BankingServicesFrame(String userId, JFrame previousFrame) {
        this.userId = userId;
        this.previousFrame = previousFrame;

        setTitle("Digital Banking Services");
        setSize(1200, 680);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        if (this.previousFrame != null) {
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    BankingServicesFrame.this.previousFrame.setVisible(true);
                }
            });
        }

        String[] catalogColumns = {"Service Code", "Service Name", "Description", "Status"};
        catalogModel = new DefaultTableModel(catalogColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String[] requestColumns = {
            "Request ID", "Service", "Details", "Status", "Requested At", "Processed At", "Admin Remarks"
        };
        requestsModel = new DefaultTableModel(requestColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String[] activeColumns = {"Service", "Metadata", "Activated At", "Status"};
        activeModel = new DefaultTableModel(activeColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        rootPanel = buildRootPanel();
        add(rootPanel);

        loadCatalog();
        loadRequests();
        loadActiveServices();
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
        JLabel heading = new JLabel("Digital Banking Services Catalog");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Explore services, submit requests, and check activated features.");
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
        root.add(topPanel, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BODY_BOLD);

        JTable catalogTable = new JTable(catalogModel);
        styleTable(catalogTable);
        catalogTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        catalogTable.getColumnModel().getColumn(0).setPreferredWidth(160);
        catalogTable.getColumnModel().getColumn(1).setPreferredWidth(230);
        catalogTable.getColumnModel().getColumn(2).setPreferredWidth(550);
        catalogTable.getColumnModel().getColumn(3).setPreferredWidth(120);

        JPanel catalogPanel = new JPanel(new BorderLayout(8, 8));
        catalogPanel.setOpaque(false);
        JScrollPane catalogScroll = new JScrollPane(catalogTable);
        catalogScroll.getViewport().setBackground(Theme.COLOR_SURFACE);
        catalogScroll.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        catalogPanel.add(catalogScroll, BorderLayout.CENTER);

        JButton applyButton = new JButton("Apply for Selected Service");
        stylePrimaryButton(applyButton);
        applyButton.addActionListener(e -> applyForService(catalogTable));

        JButton refreshCatalogButton = new JButton("Refresh Catalog");
        styleSecondaryButton(refreshCatalogButton);
        refreshCatalogButton.addActionListener(e -> loadCatalog());

        JPanel catalogActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        catalogActions.setOpaque(false);
        catalogActions.add(applyButton);
        catalogActions.add(refreshCatalogButton);
        catalogPanel.add(catalogActions, BorderLayout.NORTH);

        tabs.add("Personalized Offers", createPersonalizedOffersPanel());
        tabs.add("Available Services", catalogPanel);

        JTable requestsTable = new JTable(requestsModel);
        styleTable(requestsTable);
        requestsTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        requestsTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        requestsTable.getColumnModel().getColumn(2).setPreferredWidth(300);
        requestsTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        requestsTable.getColumnModel().getColumn(4).setPreferredWidth(170);
        requestsTable.getColumnModel().getColumn(5).setPreferredWidth(170);
        requestsTable.getColumnModel().getColumn(6).setPreferredWidth(250);

        JPanel requestPanel = new JPanel(new BorderLayout(8, 8));
        requestPanel.setOpaque(false);
        JScrollPane requestScroll = new JScrollPane(requestsTable);
        requestScroll.getViewport().setBackground(Theme.COLOR_SURFACE);
        requestScroll.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        requestPanel.add(requestScroll, BorderLayout.CENTER);

        JButton refreshRequestsButton = new JButton("Refresh My Requests");
        styleSecondaryButton(refreshRequestsButton);
        refreshRequestsButton.addActionListener(e -> loadRequests());
        JPanel requestActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        requestActions.setOpaque(false);
        requestActions.add(refreshRequestsButton);
        requestPanel.add(requestActions, BorderLayout.NORTH);

        tabs.add("My Requests", requestPanel);

        JTable activeTable = new JTable(activeModel);
        styleTable(activeTable);
        activeTable.getColumnModel().getColumn(0).setPreferredWidth(230);
        activeTable.getColumnModel().getColumn(1).setPreferredWidth(560);
        activeTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        activeTable.getColumnModel().getColumn(3).setPreferredWidth(120);

        JPanel activePanel = new JPanel(new BorderLayout(8, 8));
        activePanel.setOpaque(false);
        JScrollPane activeScroll = new JScrollPane(activeTable);
        activeScroll.getViewport().setBackground(Theme.COLOR_SURFACE);
        activeScroll.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        activePanel.add(activeScroll, BorderLayout.CENTER);

        JButton refreshActiveButton = new JButton("Refresh Active Services");
        styleSecondaryButton(refreshActiveButton);
        refreshActiveButton.addActionListener(e -> loadActiveServices());
        JPanel activeActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        activeActions.setOpaque(false);
        activeActions.add(refreshActiveButton);
        activePanel.add(activeActions, BorderLayout.NORTH);

        tabs.add("Active Services", activePanel);

        root.add(tabs, BorderLayout.CENTER);
        return root;
    }

    private void loadCatalog() {
        if (catalogModel == null) return;
        catalogModel.setRowCount(0);
        List<ServiceDefinition> services = BankingServicePortalService.getServiceCatalog();
        for (ServiceDefinition service : services) {
            String status = "INACTIVE";
            try {
                status = BankingServicePortalService.isServiceActive(userId, service.code) ? "ACTIVE" : "INACTIVE";
            } catch (SQLException ignored) {
                status = "INACTIVE";
            }
            catalogModel.addRow(new Object[] {service.code, service.name, service.description, status});
        }
    }

    private void applyForService(JTable catalogTable) {
        int row = catalogTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a service first.");
            return;
        }

        String serviceCode = catalogModel.getValueAt(row, 0).toString();
        String serviceName = catalogModel.getValueAt(row, 1).toString();
        String status = catalogModel.getValueAt(row, 3).toString();

        if ("ACTIVE".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, serviceName + " is already active for your account.", "Service Active", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JTextArea detailsArea = new JTextArea(6, 30);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);

        String hint = "Examples: RD monthlyDeposit=2000;tenureMonths=24 | FD lumpsumAmount=50000;tenureMonths=12";
        Object[] message = {
            "Service:", serviceName,
            "Details/requirements:", new JScrollPane(detailsArea),
            hint
        };

        if ("LOCKER_FACILITY".equalsIgnoreCase(serviceCode)) {
            JComboBox<String> lockerType = new JComboBox<>(new String[] {"SMALL", "MEDIUM", "LARGE"});
            JLabel chargeInfo = new JLabel("SMALL: ₹1500/year | MEDIUM: ₹3000/year | LARGE: ₹5000/year");
            message = new Object[] {
                "Service:", serviceName,
                "Select Locker Type:", lockerType,
                chargeInfo,
                "Only one locker per user is allowed."
            };

            int lockerOption = JOptionPane.showConfirmDialog(
                this,
                message,
                "Apply for " + serviceName,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
            );

            if (lockerOption != JOptionPane.OK_OPTION) {
                return;
            }

            detailsArea.setText("lockerType=" + lockerType.getSelectedItem() + ";source=BankingServices");
        }

        int option = 0;
        if (!"LOCKER_FACILITY".equalsIgnoreCase(serviceCode)) {
            option = JOptionPane.showConfirmDialog(
                this,
                message,
                "Apply for " + serviceName,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
            );

            if (option != JOptionPane.OK_OPTION) {
                return;
            }
        }

        String details = detailsArea.getText().trim();
        if (details.isEmpty()) {
            details = "No extra details provided";
        }

        try {
            BankingServicePortalService.submitServiceRequest(userId, serviceCode, details);
            JOptionPane.showMessageDialog(this,
                "Service activated successfully.\nStatus: APPROVED\nConfirmation email has been sent.");
            loadCatalog();
            loadRequests();
            loadActiveServices();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to submit service request: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadRequests() {
        if (requestsModel == null) return;
        requestsModel.setRowCount(0);
        try {
            List<ServiceRequest> requests = BankingServicePortalService.getRequestsByUser(userId);
            for (ServiceRequest request : requests) {
                requestsModel.addRow(new Object[] {
                    request.requestId,
                    safe(request.serviceName),
                    safe(request.requestDetails),
                    safe(request.status),
                    request.requestedAt,
                    request.processedAt,
                    safe(request.adminRemarks)
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load service requests: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadActiveServices() {
        if (activeModel == null) return;
        activeModel.setRowCount(0);
        try {
            List<ActiveService> activeServices = BankingServicePortalService.getActiveServicesForUser(userId);
            for (ActiveService service : activeServices) {
                activeModel.addRow(new Object[] {
                    safe(service.serviceName),
                    safe(service.metadata),
                    service.activatedAt,
                    safe(service.status)
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load active services: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }

    private JPanel createPersonalizedOffersPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        JPanel headerPanel = new JPanel(new BorderLayout(8, 8));
        headerPanel.setOpaque(false);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));

        JLabel infoLabel = new JLabel("Curated banking benefits and pre-approved offers based on your profile & balances.");
        infoLabel.setFont(Theme.FONT_BODY);
        infoLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);
        headerPanel.add(infoLabel, BorderLayout.WEST);

        JButton refreshOffersBtn = new JButton("Refresh Recommendations");
        styleSecondaryButton(refreshOffersBtn);
        headerPanel.add(refreshOffersBtn, BorderLayout.EAST);

        panel.add(headerPanel, BorderLayout.NORTH);

        JPanel cardsContainer = new JPanel();
        cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));
        cardsContainer.setOpaque(false);

        Runnable populateCards = () -> {
            cardsContainer.removeAll();
            List<PersonalizedOffer> offers = BankingServicePortalService.getPersonalizedOffersForUser(userId);
            if (offers.isEmpty()) {
                JLabel emptyLabel = new JLabel("No personalized offers currently available for your account tier.");
                emptyLabel.setFont(Theme.FONT_BODY);
                emptyLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);
                cardsContainer.add(emptyLabel);
            } else {
                for (PersonalizedOffer offer : offers) {
                    JPanel card = new JPanel(new BorderLayout(12, 8));
                    Theme.styleCard(card);
                    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
                    card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
                        BorderFactory.createEmptyBorder(12, 16, 12, 16)
                    ));

                    JPanel left = new JPanel(new GridLayout(0, 1, 0, 4));
                    left.setOpaque(false);

                    JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
                    titleRow.setOpaque(false);

                    JLabel badgeLabel = new JLabel(offer.badge != null ? offer.badge.toUpperCase() : "RECOMMENDED");
                    badgeLabel.setFont(Theme.FONT_SMALL);
                    badgeLabel.setForeground(Theme.COLOR_BRAND);

                    JLabel titleLabel = new JLabel(offer.title);
                    titleLabel.setFont(Theme.FONT_HEADING);
                    titleLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

                    titleRow.add(badgeLabel);
                    titleRow.add(new JLabel("•"));
                    titleRow.add(titleLabel);

                    JLabel descLabel = new JLabel(offer.description);
                    descLabel.setFont(Theme.FONT_BODY);
                    descLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);

                    JLabel benefitLabel = new JLabel("Benefit: " + offer.benefit);
                    benefitLabel.setFont(Theme.FONT_BODY_BOLD);
                    benefitLabel.setForeground(Theme.COLOR_BRAND);

                    left.add(titleRow);
                    left.add(descLabel);
                    left.add(benefitLabel);

                    JPanel right = new JPanel(new GridBagLayout());
                    right.setOpaque(false);

                    JButton actionBtn = new JButton(offer.recommendedAction != null ? offer.recommendedAction : "Apply Now");
                    stylePrimaryButton(actionBtn);
                    actionBtn.addActionListener(e -> {
                        String details = JOptionPane.showInputDialog(
                            this,
                            "Confirm activation for: " + offer.title + "\nBenefit: " + offer.benefit + "\n\nAdditional instructions (optional):",
                            "Claim Personalized Offer",
                            JOptionPane.QUESTION_MESSAGE
                        );
                        if (details == null) return;
                        try {
                            String fullDetails = "Personalized Offer: " + offer.title + " | " + offer.benefit + (details.trim().isEmpty() ? "" : " | " + details.trim());
                            BankingServicePortalService.submitServiceRequest(userId, offer.targetServiceCode, fullDetails);
                            JOptionPane.showMessageDialog(this, "Personalized service request submitted successfully!\nOur team will provision your offer immediately.");
                            loadRequests();
                            loadActiveServices();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, "Error claiming offer: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                        }
                    });

                    right.add(actionBtn);

                    card.add(left, BorderLayout.CENTER);
                    card.add(right, BorderLayout.EAST);

                    cardsContainer.add(card);
                    cardsContainer.add(Box.createRigidArea(new Dimension(0, 10)));
                }
            }
            cardsContainer.revalidate();
            cardsContainer.repaint();
        };

        refreshOffersBtn.addActionListener(e -> populateCards.run());
        populateCards.run();

        JScrollPane scrollPane = new JScrollPane(cardsContainer);
        scrollPane.getViewport().setBackground(Theme.COLOR_BG);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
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
