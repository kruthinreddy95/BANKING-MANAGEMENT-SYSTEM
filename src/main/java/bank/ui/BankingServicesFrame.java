package bank.ui;

import bank.service.BankingServicePortalService;
import bank.service.BankingServicePortalService.ActiveService;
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

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel heading = new JLabel("Apply for Modern Banking Services");
        heading.setFont(new Font("SansSerif", Font.BOLD, 20));
        topPanel.add(heading, BorderLayout.WEST);

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> {
            if (BankingServicesFrame.this.previousFrame != null) {
                BankingServicesFrame.this.previousFrame.setVisible(true);
            }
            dispose();
        });
        JPanel backPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        backPanel.add(backButton);
        topPanel.add(backPanel, BorderLayout.EAST);
        root.add(topPanel, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        String[] catalogColumns = {"Service Code", "Service Name", "Description", "Status"};
        catalogModel = new DefaultTableModel(catalogColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable catalogTable = new JTable(catalogModel);
        catalogTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        catalogTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        catalogTable.getColumnModel().getColumn(0).setPreferredWidth(160);
        catalogTable.getColumnModel().getColumn(1).setPreferredWidth(230);
        catalogTable.getColumnModel().getColumn(2).setPreferredWidth(550);
        catalogTable.getColumnModel().getColumn(3).setPreferredWidth(120);

        JPanel catalogPanel = new JPanel(new BorderLayout(8, 8));
        catalogPanel.add(new JScrollPane(catalogTable), BorderLayout.CENTER);

        JButton applyButton = new JButton("Apply for Selected Service");
        applyButton.addActionListener(e -> applyForService(catalogTable));

        JButton refreshCatalogButton = new JButton("Refresh Catalog");
        refreshCatalogButton.addActionListener(e -> loadCatalog());

        JPanel catalogActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        catalogActions.add(applyButton);
        catalogActions.add(refreshCatalogButton);
        catalogPanel.add(catalogActions, BorderLayout.NORTH);

        tabs.add("Available Services", catalogPanel);

        String[] requestColumns = {
            "Request ID", "Service", "Details", "Status", "Requested At", "Processed At", "Admin Remarks"
        };
        requestsModel = new DefaultTableModel(requestColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable requestsTable = new JTable(requestsModel);
        requestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        requestsTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        requestsTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        requestsTable.getColumnModel().getColumn(2).setPreferredWidth(300);
        requestsTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        requestsTable.getColumnModel().getColumn(4).setPreferredWidth(170);
        requestsTable.getColumnModel().getColumn(5).setPreferredWidth(170);
        requestsTable.getColumnModel().getColumn(6).setPreferredWidth(250);

        JPanel requestPanel = new JPanel(new BorderLayout(8, 8));
        requestPanel.add(new JScrollPane(requestsTable), BorderLayout.CENTER);

        JButton refreshRequestsButton = new JButton("Refresh My Requests");
        refreshRequestsButton.addActionListener(e -> loadRequests());
        JPanel requestActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        requestActions.add(refreshRequestsButton);
        requestPanel.add(requestActions, BorderLayout.NORTH);

        tabs.add("My Requests", requestPanel);

        String[] activeColumns = {"Service", "Metadata", "Activated At", "Status"};
        activeModel = new DefaultTableModel(activeColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable activeTable = new JTable(activeModel);
        activeTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        activeTable.getColumnModel().getColumn(0).setPreferredWidth(230);
        activeTable.getColumnModel().getColumn(1).setPreferredWidth(560);
        activeTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        activeTable.getColumnModel().getColumn(3).setPreferredWidth(120);

        JPanel activePanel = new JPanel(new BorderLayout(8, 8));
        activePanel.add(new JScrollPane(activeTable), BorderLayout.CENTER);

        JButton refreshActiveButton = new JButton("Refresh Active Services");
        refreshActiveButton.addActionListener(e -> loadActiveServices());
        JPanel activeActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        activeActions.add(refreshActiveButton);
        activePanel.add(activeActions, BorderLayout.NORTH);

        tabs.add("Active Services", activePanel);

        root.add(tabs, BorderLayout.CENTER);

        JButton closeButton = new JButton("Back");
        closeButton.addActionListener(e -> {
            if (BankingServicesFrame.this.previousFrame != null) {
                BankingServicesFrame.this.previousFrame.setVisible(true);
            }
            dispose();
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(closeButton);
        root.add(footer, BorderLayout.SOUTH);

        add(root);

        loadCatalog();
        loadRequests();
        loadActiveServices();
    }

    private void loadCatalog() {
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
            JLabel chargeInfo = new JLabel("SMALL: Rs 1500/year | MEDIUM: Rs 3000/year | LARGE: Rs 5000/year");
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
}
