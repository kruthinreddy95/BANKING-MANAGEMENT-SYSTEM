package bank.ui;

import bank.util.DatabaseConnection;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class MainMenuFrame extends JFrame {
    private final String userId;
    private JLabel balanceLabel;
    private Timer balanceRefreshTimer;

    private CardLayout contentCardLayout;
    private JPanel contentContainer;
    private Map<String, JButton> navButtonsMap = new HashMap<>();

    public MainMenuFrame(String userId) {
        this.userId = userId;
        setTitle("SOUND - Intelligent Banking, Simplified");
        setSize(1320, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.COLOR_BG);

        root.add(createTopHeaderPanel(), BorderLayout.NORTH);

        contentCardLayout = new CardLayout();
        contentContainer = new JPanel(contentCardLayout);
        contentContainer.setOpaque(false);

        // Build views embedded inside the SINGLE window
        SaveMenuFrame saveFrame = new SaveMenuFrame(userId);
        contentContainer.add(createDashboardOverviewPanel(), "OVERVIEW");
        contentContainer.add(new PayMenuFrame(userId).getRootPanel(), "PAY");
        contentContainer.add(saveFrame.getRootPanel(), "SAVE");
        contentContainer.add(new InvestMenuFrame(userId).getRootPanel(), "INVEST");
        contentContainer.add(new BorrowMenuFrame(userId).getRootPanel(), "BORROW");
        contentContainer.add(new BankingServicesFrame(userId).getRootPanel(), "SERVICES");
        contentContainer.add(new PersonalizedFinancialServicesPanel(
            userId,
            () -> switchToCard("SAVE"),
            () -> switchToCard("INVEST"),
            () -> switchToCard("SERVICES"),
            (monthly, tenure) -> {
                switchToCard("SAVE");
                saveFrame.openRecurringDepositWithParams(monthly, tenure);
            }
        ), "PERSONALIZED");
        contentContainer.add(new CustomerQueryFrame(userId, null).getRootPanel(), "SUPPORT");

        root.add(contentContainer, BorderLayout.CENTER);
        add(root);

        loadUserDetails();
        startAutoBalanceRefresh();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                stopAutoBalanceRefresh();
            }
        });
    }

    private JPanel createTopHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setBackground(Theme.COLOR_SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.COLOR_BORDER),
            BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));

        // Left Branding: SOUND - Personal Banking
        JPanel brandPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        brandPanel.setOpaque(false);

        JLabel logoLabel = new JLabel("SOUND");
        logoLabel.setFont(Theme.FONT_TITLE);
        logoLabel.setForeground(Theme.COLOR_BRAND);

        JLabel subtitleLabel = new JLabel("Personal Banking");
        subtitleLabel.setFont(Theme.FONT_SMALL);
        subtitleLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);

        brandPanel.add(logoLabel);
        brandPanel.add(subtitleLabel);

        // Center Navigation Bar
        JPanel navBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        navBar.setOpaque(false);

        addNavTab(navBar, "Overview", "OVERVIEW");
        addNavTab(navBar, "Pay & Transfer", "PAY");
        addNavTab(navBar, "Save & Deposits", "SAVE");
        addNavTab(navBar, "Invest & Demat", "INVEST");
        addNavTab(navBar, "Borrow Loans", "BORROW");
        addNavTab(navBar, "Services Catalog", "SERVICES");
        addNavTab(navBar, "★ Personalized Services", "PERSONALIZED");
        addNavTab(navBar, "Help & Support", "SUPPORT");

        // Right User Actions & Security Status Badge
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JLabel secBadge = new JLabel("● Secured & Regulated");
        secBadge.setFont(Theme.FONT_SMALL_BOLD);
        secBadge.setForeground(Theme.COLOR_SUCCESS);
        secBadge.setBackground(Theme.COLOR_SUCCESS_BG);
        secBadge.setOpaque(true);
        secBadge.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.COLOR_SUCCESS_BORDER, 1),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));

        JButton aiBtn = new JButton("Ask SOUND AI");
        styleSecondaryButton(aiBtn);
        aiBtn.addActionListener(e -> showAiAssistant());

        JButton profileBtn = new JButton("Profile");
        styleSecondaryButton(profileBtn);
        profileBtn.addActionListener(e -> showProfile());

        JButton logoutBtn = new JButton("Logout");
        styleDangerButton(logoutBtn);
        logoutBtn.addActionListener(e -> logout());

        actions.add(secBadge);
        actions.add(aiBtn);
        actions.add(profileBtn);
        actions.add(logoutBtn);

        header.add(brandPanel, BorderLayout.WEST);
        header.add(navBar, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);

        // Set default active tab style
        setActiveNavTab("OVERVIEW");
        return header;
    }

    private void addNavTab(JPanel navBar, String title, String cardName) {
        JButton btn = new JButton(title);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> {
            contentCardLayout.show(contentContainer, cardName);
            setActiveNavTab(cardName);
        });
        navButtonsMap.put(cardName, btn);
        navBar.add(btn);
    }

    private void setActiveNavTab(String activeCardName) {
        for (Map.Entry<String, JButton> entry : navButtonsMap.entrySet()) {
            JButton btn = entry.getValue();
            if (entry.getKey().equalsIgnoreCase(activeCardName)) {
                btn.setBackground(Theme.COLOR_BRAND);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            } else {
                btn.setBackground(Theme.COLOR_SURFACE);
                btn.setForeground(Theme.COLOR_TEXT_SECONDARY);
                btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            }
        }
    }

    private JPanel createDashboardOverviewPanel() {
        JPanel panel = new JPanel(new BorderLayout(16, 16));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(Theme.COLOR_BG);

        // Top Banner Card with Balance & Quick Actions
        JPanel heroCard = new JPanel(new BorderLayout(16, 16));
        heroCard.setBackground(Theme.COLOR_BRAND);
        heroCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.COLOR_BRAND, 1),
            BorderFactory.createEmptyBorder(20, 24, 20, 24)
        ));

        // Left: Balance Info
        JPanel balanceBlock = new JPanel(new GridLayout(0, 1, 0, 4));
        balanceBlock.setOpaque(false);

        JLabel welcomeTitle = new JLabel("Welcome back to SOUND");
        welcomeTitle.setFont(Theme.FONT_BODY);
        welcomeTitle.setForeground(new Color(200, 200, 195));

        balanceLabel = new JLabel("₹ 0.00");
        balanceLabel.setFont(Theme.FONT_DISPLAY);
        balanceLabel.setForeground(Color.WHITE);

        JLabel availLabel = new JLabel("AVAILABLE BALANCE · Real-time Synced");
        availLabel.setFont(Theme.FONT_SMALL_BOLD);
        availLabel.setForeground(new Color(150, 150, 145));

        balanceBlock.add(welcomeTitle);
        balanceBlock.add(balanceLabel);
        balanceBlock.add(availLabel);

        // Right: Quick Action Buttons Bar
        JPanel quickActionsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickActionsBar.setOpaque(false);

        JButton sendBtn = new JButton("Send Money");
        stylePrimaryButton(sendBtn);
        sendBtn.addActionListener(e -> switchToCard("PAY"));

        JButton plannerBtn = new JButton("★ Personalized Services");
        stylePrimaryButton(plannerBtn);
        plannerBtn.addActionListener(e -> switchToCard("PERSONALIZED"));

        JButton payBtn = new JButton("Pay & Transfer");
        styleSecondaryButton(payBtn);
        payBtn.addActionListener(e -> switchToCard("PAY"));

        JButton saveBtn = new JButton("Save & Deposits");
        styleSecondaryButton(saveBtn);
        saveBtn.addActionListener(e -> switchToCard("SAVE"));

        JButton investBtn = new JButton("Invest & Demat");
        styleSecondaryButton(investBtn);
        investBtn.addActionListener(e -> switchToCard("INVEST"));

        JButton borrowBtn = new JButton("Borrow Loans");
        styleSecondaryButton(borrowBtn);
        borrowBtn.addActionListener(e -> switchToCard("BORROW"));

        quickActionsBar.add(sendBtn);
        quickActionsBar.add(plannerBtn);
        quickActionsBar.add(payBtn);
        quickActionsBar.add(saveBtn);
        quickActionsBar.add(investBtn);
        quickActionsBar.add(borrowBtn);

        heroCard.add(balanceBlock, BorderLayout.WEST);
        heroCard.add(quickActionsBar, BorderLayout.EAST);

        // Menu Grid of Banking Features
        JPanel menuGrid = new JPanel(new GridLayout(0, 3, 16, 16));
        menuGrid.setOpaque(false);

        menuGrid.add(createFeatureCard("Pay & Transfer", "UPI, direct account transfers, and card payments.", "Open Pay", e -> switchToCard("PAY")));
        menuGrid.add(createFeatureCard("Save & Deposits", "Create Fixed Deposits, RDs, and manage lockers.", "Open Save", e -> switchToCard("SAVE")));
        menuGrid.add(createFeatureCard("Invest & Demat", "Demat account trading, stock market, and SIPs.", "Open Invest", e -> switchToCard("INVEST")));
        menuGrid.add(createFeatureCard("Borrow Loans", "Personal, car, home, and education loan applications.", "Open Borrow", e -> switchToCard("BORROW")));
        menuGrid.add(createFeatureCard("Services Catalog", "Explore digital banking catalog and request features.", "Open Services", e -> switchToCard("SERVICES")));
        menuGrid.add(createFeatureCard("Personalized Services", "AI wealth assessment, net worth, and pre-approved offers.", "Open Services", e -> switchToCard("PERSONALIZED")));
        menuGrid.add(createFeatureCard("Support Queries", "Submit support tickets and review resolutions.", "Open Support", e -> switchToCard("SUPPORT")));
        menuGrid.add(createFeatureCard("SOUND AI Advisor", "Generative AI financial guidance & 24/7 support.", "Ask SOUND AI", e -> showAiAssistant()));
        menuGrid.add(createFeatureCard("My Profile & Holdings", "View detailed profile, debit card, and asset holdings.", "View Profile", e -> showProfile()));

        panel.add(heroCard, BorderLayout.NORTH);
        panel.add(menuGrid, BorderLayout.CENTER);
        return panel;
    }

    private void switchToCard(String cardName) {
        contentCardLayout.show(contentContainer, cardName);
        setActiveNavTab(cardName);
    }

    private JPanel createFeatureCard(String title, String subtitle, String buttonText, java.awt.event.ActionListener listener) {
        JPanel card = new JPanel(new BorderLayout(12, 12));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));
        card.setBackground(Theme.COLOR_SURFACE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_HEADING);
        titleLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("<html><body style='width: 220px; color: #6B6B6B; font-family: sans-serif; font-size: 11px;'>" + subtitle + "</body></html>");

        JButton actionButton = new JButton(buttonText);
        Theme.stylePrimaryButton(actionButton);
        actionButton.addActionListener(listener);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(subtitleLabel, BorderLayout.CENTER);
        card.add(actionButton, BorderLayout.SOUTH);
        return card;
    }

    private void loadUserDetails() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                "SELECT balance FROM users WHERE user_id = ?")) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double balance = rs.getDouble("balance");
                balanceLabel.setText(String.format("Balance: ₹%.2f", balance));
            } else {
                balanceLabel.setText("Balance: N/A");
            }
        } catch (SQLException ex) {
            balanceLabel.setText("Balance: N/A");
        }
    }

    private void logout() {
        new LoginFrame().setVisible(true);
        this.dispose();
    }

    private void showAiAssistant() {
        new AiAssistantDialog(this, userId).setVisible(true);
    }

    private void showProfile() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                "SELECT first_name, last_name, email, phone, date_of_birth, gender, nationality, address, pincode, district, state, user_id, account_number, balance, debit_card, card_expiry, cvv, upi_id " +
                "FROM users WHERE user_id = ?")) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String firstName = rs.getString("first_name");
                String lastName = rs.getString("last_name");
                String email = rs.getString("email");
                String phone = rs.getString("phone");
                String dateOfBirth = rs.getString("date_of_birth");
                String gender = rs.getString("gender");
                String nationality = rs.getString("nationality");
                String address = rs.getString("address");
                String pincode = rs.getString("pincode");
                String district = rs.getString("district");
                String state = rs.getString("state");
                String profileUserId = rs.getString("user_id");
                String accountNumber = rs.getString("account_number");
                double balance = rs.getDouble("balance");
                String cardNumber = rs.getString("debit_card");
                String cardCVV = rs.getString("cvv");
                String cardExpiry = rs.getString("card_expiry");
                String upiId = rs.getString("upi_id");
                String holdingsSummary = buildHoldingsSummary(conn);

                String cardLast4 = (cardNumber != null && cardNumber.length() >= 4) ? cardNumber.substring(cardNumber.length() - 4) : "N/A";
                String profileInfo = String.format(
                    "First Name: %s\nLast Name: %s\nEmail: %s\nPhone: %s\nDate Of Birth: %s\nGender: %s\nNationality: %s\nAddress: %s\nPincode: %s\nDistrict: %s\nState: %s\nUser ID: %s\nAccount Number: %s\nUPI ID: %s\nBalance: ₹%.2f\nCard Number: **** **** **** %s\nCVV: %s\nExpiry Date: %s\n\nHoldings\n%s",
                    firstName, lastName, email, phone, dateOfBirth, gender, nationality, address, pincode, district, state, profileUserId, accountNumber, upiId, balance, cardLast4, cardCVV, cardExpiry, holdingsSummary
                );
                JOptionPane.showMessageDialog(this, profileInfo, "Profile Information", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "No account information found.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading profile: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String buildHoldingsSummary(Connection conn) throws SQLException {
        int fdCount = fetchCount(conn, "SELECT COUNT(*) FROM fd_accounts WHERE user_id = ? AND status = 'ACTIVE'");
        int rdCount = fetchCount(conn, "SELECT COUNT(*) FROM rd_accounts WHERE user_id = ? AND status = 'ACTIVE'");
        int lockerCount = fetchCount(conn, "SELECT COUNT(*) FROM lockers WHERE user_id = ?");
        int dematCount = fetchCount(conn, "SELECT COUNT(*) FROM demat_accounts WHERE user_id = ? AND status = 'ACTIVE'");
        return String.format("FD: %d | RD: %d | Lockers: %d | Demat: %d", fdCount, rdCount, lockerCount, dematCount);
    }

    private int fetchCount(Connection conn, String sql) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void startAutoBalanceRefresh() {
        balanceRefreshTimer = new Timer(4000, e -> loadUserDetails());
        balanceRefreshTimer.start();
    }

    private void stopAutoBalanceRefresh() {
        if (balanceRefreshTimer != null) {
            balanceRefreshTimer.stop();
        }
    }

    private void showWealthPlanner() {
        bank.service.BankingServicePortalService.FinancialHealthProfile hp =
            bank.service.BankingServicePortalService.getFinancialHealthProfile(userId);

        JDialog dialog = new JDialog(this, "AI Financial Health & Wealth Planner", true);
        dialog.setSize(620, 560);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setBackground(Theme.COLOR_BG);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel top = new JPanel(new GridLayout(0, 1, 0, 4));
        top.setOpaque(false);
        JLabel title = new JLabel("Personalized Financial Health Assessment");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel sub = new JLabel("Dynamic analysis of liquidity, portfolio assets, and debt exposure.");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.COLOR_TEXT_SECONDARY);
        top.add(title);
        top.add(sub);
        panel.add(top, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(0, 2, 12, 12));
        body.setOpaque(false);

        body.add(createPlannerCard("FINANCIAL HEALTH SCORE", hp.healthScore + " / 100", hp.healthTier));
        body.add(createPlannerCard("ESTIMATED NET WORTH", String.format(java.util.Locale.ROOT, "Rs. %,.2f", hp.totalNetWorth), "Liquid & Term Assets"));
        body.add(createPlannerCard("SAVINGS BALANCE", String.format(java.util.Locale.ROOT, "Rs. %,.2f", hp.savingsBalance), "Immediate Liquidity"));
        body.add(createPlannerCard("TERM DEPOSITS (FD + RD)", String.format(java.util.Locale.ROOT, "Rs. %,.2f", hp.fdHoldings + hp.rdHoldings), "Fixed Yield Assets"));
        body.add(createPlannerCard("ACTIVE LOAN DEBT", String.format(java.util.Locale.ROOT, "Rs. %,.2f", hp.activeLoanDebt), hp.activeLoanDebt > 0 ? "Managed Liability" : "Zero Debt"));
        body.add(createPlannerCard("MONTHLY SAVINGS CAPACITY", String.format(java.util.Locale.ROOT, "Rs. %,.2f", hp.monthlySavingsCapacity), "Recommended RD / SIP"));

        JPanel centerContainer = new JPanel(new BorderLayout(10, 10));
        centerContainer.setOpaque(false);
        centerContainer.add(body, BorderLayout.NORTH);

        JPanel adviceCard = new JPanel(new BorderLayout(6, 6));
        Theme.styleCard(adviceCard);
        JLabel recTitle = new JLabel("Strategic Recommendation:");
        recTitle.setFont(Theme.FONT_BODY_BOLD);
        recTitle.setForeground(Theme.COLOR_BRAND);

        JTextArea recText = new JTextArea(hp.recommendedAction + "\n\nKey Insights:\n" + String.join("\n• ", hp.financialTips));
        recText.setFont(Theme.FONT_BODY);
        recText.setLineWrap(true);
        recText.setWrapStyleWord(true);
        recText.setEditable(false);
        recText.setOpaque(false);
        recText.setForeground(Theme.COLOR_TEXT_PRIMARY);

        adviceCard.add(recTitle, BorderLayout.NORTH);
        adviceCard.add(recText, BorderLayout.CENTER);
        centerContainer.add(adviceCard, BorderLayout.CENTER);

        panel.add(centerContainer, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottom.setOpaque(false);

        JButton viewOffersBtn = new JButton("View Pre-Approved Offers");
        stylePrimaryButton(viewOffersBtn);
        viewOffersBtn.addActionListener(e -> {
            dialog.dispose();
            switchToCard("SERVICES");
        });

        JButton closeBtn = new JButton("Close");
        styleSecondaryButton(closeBtn);
        closeBtn.addActionListener(e -> dialog.dispose());

        bottom.add(viewOffersBtn);
        bottom.add(closeBtn);
        panel.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    private JPanel createPlannerCard(String label, String value, String sub) {
        JPanel card = new JPanel(new GridLayout(0, 1, 0, 3));
        Theme.styleCard(card);
        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL_BOLD);
        lbl.setForeground(Theme.COLOR_TEXT_SECONDARY);

        JLabel val = new JLabel(value);
        val.setFont(Theme.FONT_HEADING);
        val.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel s = new JLabel(sub);
        s.setFont(Theme.FONT_SMALL);
        s.setForeground(Theme.COLOR_BRAND);

        card.add(lbl);
        card.add(val);
        card.add(s);
        return card;
    }

    private void stylePrimaryButton(JButton btn) {
        Theme.stylePrimaryButton(btn);
    }

    private void styleSecondaryButton(JButton btn) {
        Theme.styleSecondaryButton(btn);
    }

    private void styleDangerButton(JButton btn) {
        btn.setBackground(Theme.COLOR_ERROR);
        btn.setForeground(Color.WHITE);
        btn.setFont(Theme.FONT_BODY_BOLD);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
    }
}
