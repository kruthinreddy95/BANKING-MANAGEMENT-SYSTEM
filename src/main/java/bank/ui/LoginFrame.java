package bank.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import bank.service.CustomerQueryService;
import bank.service.EmailService;
import bank.util.DatabaseConnection;

public class LoginFrame extends JFrame {
    private static final String DEFAULT_ADMIN_ID = "admin";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123";

    // Exact Clean & Minimal Design Tokens
    private static final Color COLOR_BG_LIGHT_GRADIENT_START = Theme.COLOR_BG;
    private static final Color COLOR_BG_LIGHT_GRADIENT_END = Theme.COLOR_BG;
    private static final Color COLOR_WAVE_GRADIENT_START = new Color(24, 30, 37);
    private static final Color COLOR_WAVE_GRADIENT_END = new Color(24, 30, 37);
    private static final Color COLOR_PURPLE = Theme.COLOR_TEXT_PRIMARY;
    private static final Color COLOR_PURPLE_HOVER = new Color(45, 45, 43);
    private static final Color COLOR_INDIGO = Theme.COLOR_ACCENT;
    private static final Color COLOR_TEXT_DARK = Theme.COLOR_TEXT_PRIMARY;
    private static final Color COLOR_TEXT_MUTED = Theme.COLOR_TEXT_SECONDARY;
    private static final Color COLOR_BORDER_PURPLE = Theme.COLOR_BORDER;
    private static final Color COLOR_BORDER_LIGHT = Theme.COLOR_BORDER;
    private static final Color COLOR_CARD_HEADER_BG = Theme.COLOR_SURFACE_SUB;

    private JTextField userIdField;
    private JPasswordField passwordField;

    private CardLayout cardLayout;
    private JPanel cardPanel;

    // OTP Card components
    private JTextField otpField;
    private JLabel otpStatusLabel;
    private String activeOtp;
    private String pendingUserId;
    private String pendingEmail;

    public LoginFrame() {
        // Enable system anti-aliased font rendering
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        setTitle("SOUND — Net-Banking Portal");
        setSize(1100, 760);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        startWebServerInBackground();

        JPanel rootPanel = new JPanel(new BorderLayout(0, 0));
        rootPanel.setBackground(Color.WHITE);

        // 1. Top Utility Header Bar (Deep Violet Gradient)
        rootPanel.add(createTopUtilityHeader(), BorderLayout.NORTH);

        // 2. Main Body Container (Main Nav + Split Hero)
        JPanel bodyContainer = new JPanel(new BorderLayout(0, 0));
        bodyContainer.setOpaque(false);

        // Main Navigation Bar (White, Sticky style)
        bodyContainer.add(createMainNavHeader(), BorderLayout.NORTH);

        // Split Hero Container with Light Gradient Background
        JPanel heroWrapper = new SmoothHeroWrapperPanel();
        heroWrapper.setLayout(new GridBagLayout());

        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        cardPanel.setOpaque(false);

        cardPanel.add(createSplitHeroContent(), "CREDENTIALS");
        cardPanel.add(createOtpCardContent(), "OTP");

        heroWrapper.add(cardPanel);
        bodyContainer.add(heroWrapper, BorderLayout.CENTER);

        rootPanel.add(bodyContainer, BorderLayout.CENTER);

        // 3. Bottom Quick Actions Wave Section
        rootPanel.add(createQuickActionsWaveSection(), BorderLayout.SOUTH);

        add(rootPanel);
    }

    private void startWebServerInBackground() {
        new Thread(() -> {
            try {
                bank.web.WebServer.startServer();
            } catch (Exception ignored) {
            }
        }).start();
    }

    // --- 1. Top Utility Header Bar ---
    private JPanel createTopUtilityHeader() {
        JPanel bar = new SmoothWavePanel(0);
        bar.setLayout(new BorderLayout());
        bar.setPreferredSize(new Dimension(1100, 36));
        bar.setBorder(new EmptyBorder(4, 24, 4, 24));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        JButton tabPersonal = new JButton("Personal Banking");
        tabPersonal.setFont(new Font("SansSerif", Font.BOLD, 11));
        tabPersonal.setForeground(COLOR_PURPLE);
        tabPersonal.setBackground(Color.WHITE);
        tabPersonal.setFocusPainted(false);
        tabPersonal.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));

        JButton tabCorp = new JButton("Corporate Website");
        tabCorp.setFont(new Font("SansSerif", Font.BOLD, 11));
        tabCorp.setForeground(Color.WHITE);
        tabCorp.setBackground(new Color(255, 255, 255, 40));
        tabCorp.setFocusPainted(false);
        tabCorp.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        tabCorp.setCursor(new Cursor(Cursor.HAND_CURSOR));
        tabCorp.addActionListener(e -> openQuickActionDialog("CORPORATE", "Corporate Banking Info"));

        left.add(tabPersonal);
        left.add(tabCorp);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        right.add(createUtilLink("Admin Portal ⚙", e -> promptAdminLoginOrOpen()));
        right.add(createUtilDivider());
        right.add(createUtilLink("Get Help", e -> openQuickActionDialog("HELP", "Customer Helpdesk")));
        right.add(createUtilDivider());
        right.add(createUtilLink("Send OTP", e -> openQuickActionDialog("SEND_OTP", "Request / Send Security OTP Passcode")));
        right.add(createUtilDivider());
        right.add(createUtilLink("WhatsApp Support", e -> openQuickActionDialog("WHATSAPP", "WhatsApp Banking Support")));

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JButton createUtilLink(String text, ActionListener listener) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 11));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addActionListener(listener);
        return btn;
    }

    private JLabel createUtilDivider() {
        JLabel lbl = new JLabel("|");
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lbl.setForeground(new Color(255, 255, 255, 100));
        return lbl;
    }

    // --- 2. Main Navigation Bar ---
    private JPanel createMainNavHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER_LIGHT),
            new EmptyBorder(12, 24, 12, 24)
        ));

        // Brand Block
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brand.setOpaque(false);

        JLabel brandTitle = new JLabel("SOUND");
        brandTitle.setFont(new Font("SansSerif", Font.BOLD, 24));
        brandTitle.setForeground(COLOR_PURPLE);

        JLabel brandBadge = new JLabel(" NET-BANKING ");
        brandBadge.setFont(new Font("SansSerif", Font.BOLD, 10));
        brandBadge.setForeground(COLOR_PURPLE);
        brandBadge.setBackground(COLOR_BG_LIGHT_GRADIENT_START);
        brandBadge.setOpaque(true);
        brandBadge.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));

        brand.add(brandTitle);
        brand.add(brandBadge);

        // Menu Items
        JPanel menu = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        menu.setOpaque(false);

        menu.add(createMenuItem("Home", true, null));
        menu.add(createMenuItem("Accounts & Deposits", false, e -> promptLoginNotice("Accounts")));
        menu.add(createMenuItem("Loans", false, e -> promptLoginNotice("Loans")));
        menu.add(createMenuItem("Cards & UPI", false, e -> promptLoginNotice("Cards")));
        menu.add(createMenuItem("Investments", false, e -> promptLoginNotice("Investments")));

        JButton aiHighlightBtn = new SmoothPillButton("Assistant", Theme.COLOR_SURFACE_SUB, new Color(230, 230, 226));
        aiHighlightBtn.setForeground(Theme.COLOR_TEXT_PRIMARY);
        aiHighlightBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        aiHighlightBtn.setPreferredSize(new Dimension(110, 32));
        aiHighlightBtn.addActionListener(e -> promptLoginNotice("Assistant"));
        menu.add(aiHighlightBtn);

        JButton adminNavBtn = new SmoothPillButton("Admin Portal", Theme.COLOR_BRAND, new Color(45, 45, 43));
        adminNavBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        adminNavBtn.setPreferredSize(new Dimension(120, 32));
        adminNavBtn.addActionListener(e -> promptAdminLoginOrOpen());
        menu.add(adminNavBtn);

        header.add(brand, BorderLayout.WEST);
        header.add(menu, BorderLayout.EAST);
        return header;
    }

    private JButton createMenuItem(String title, boolean active, ActionListener listener) {
        JButton btn = new JButton(title);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));

        if (active) {
            btn.setBackground(COLOR_BG_LIGHT_GRADIENT_START);
            btn.setForeground(COLOR_PURPLE);
        } else {
            btn.setContentAreaFilled(false);
            btn.setForeground(COLOR_TEXT_DARK);
            btn.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    btn.setContentAreaFilled(true);
                    btn.setBackground(COLOR_BG_LIGHT_GRADIENT_START);
                    btn.setForeground(COLOR_PURPLE);
                }
                public void mouseExited(MouseEvent e) {
                    btn.setContentAreaFilled(false);
                    btn.setForeground(COLOR_TEXT_DARK);
                }
            });
        }
        if (listener != null) btn.addActionListener(listener);
        return btn;
    }

    private void promptLoginNotice(String featureName) {
        JOptionPane.showMessageDialog(this, "Please log in with your Net-Banking Username and Password to access " + featureName + ".", "Login Required", JOptionPane.INFORMATION_MESSAGE);
    }

    // --- 3. Split Hero Content Container ---
    private JPanel createSplitHeroContent() {
        JPanel split = new JPanel(new GridLayout(1, 2, 40, 0));
        split.setOpaque(false);
        split.setPreferredSize(new Dimension(1000, 380));

        // Left Side: Hero Banner Wording
        JPanel heroLeft = new JPanel();
        heroLeft.setLayout(new BoxLayout(heroLeft, BoxLayout.Y_AXIS));
        heroLeft.setOpaque(false);
        heroLeft.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel greeting = new JLabel("Hello!");
        greeting.setFont(new Font("SansSerif", Font.BOLD, 52));
        greeting.setForeground(COLOR_PURPLE);

        JLabel subtitle = new JLabel("Welcome to SOUND Net-Banking");
        subtitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        subtitle.setForeground(COLOR_TEXT_DARK);

        JTextArea desc = new JTextArea("Experience fast, secure, and seamless digital banking. Open an account online in minutes or log in to manage your finances.");
        desc.setFont(new Font("SansSerif", Font.PLAIN, 14));
        desc.setForeground(COLOR_TEXT_MUTED);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setEditable(false);
        desc.setOpaque(false);
        desc.setMaximumSize(new Dimension(460, 60));

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        actionBtns.setOpaque(false);

        JButton openAccBtn = new SmoothPillButton("Open New Account", COLOR_PURPLE, COLOR_PURPLE_HOVER);
        openAccBtn.setPreferredSize(new Dimension(190, 42));
        openAccBtn.addActionListener(e -> openCreateAccount());
        actionBtns.add(openAccBtn);

        JPanel subtextRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        subtextRow.setOpaque(false);
        JLabel needPasscode = new JLabel("Need a passcode?");
        needPasscode.setFont(new Font("SansSerif", Font.PLAIN, 13));
        needPasscode.setForeground(COLOR_TEXT_MUTED);

        JButton reqOtpLink = new JButton("Request Security OTP");
        reqOtpLink.setFont(new Font("SansSerif", Font.BOLD, 13));
        reqOtpLink.setForeground(COLOR_PURPLE);
        reqOtpLink.setContentAreaFilled(false);
        reqOtpLink.setBorderPainted(false);
        reqOtpLink.setFocusPainted(false);
        reqOtpLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        reqOtpLink.addActionListener(e -> openQuickActionDialog("SEND_OTP", "Request / Send Security OTP Passcode"));

        subtextRow.add(needPasscode);
        subtextRow.add(reqOtpLink);

        heroLeft.add(greeting);
        heroLeft.add(Box.createRigidArea(new Dimension(0, 8)));
        heroLeft.add(subtitle);
        heroLeft.add(Box.createRigidArea(new Dimension(0, 12)));
        heroLeft.add(desc);
        heroLeft.add(Box.createRigidArea(new Dimension(0, 20)));
        heroLeft.add(actionBtns);
        heroLeft.add(Box.createRigidArea(new Dimension(0, 12)));
        heroLeft.add(subtextRow);

        // Right Side: Card Login Form
        JPanel heroRight = createCredentialsCard();

        split.add(heroLeft);
        split.add(heroRight);
        return split;
    }

    private JPanel createCredentialsCard() {
        SmoothCardPanel card = new SmoothCardPanel(16);
        card.setLayout(new BorderLayout());

        // Header
        JPanel cardHeader = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 12));
        cardHeader.setBackground(COLOR_CARD_HEADER_BG);
        cardHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER_LIGHT));

        JLabel title = new JLabel("Username / Password");
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        title.setForeground(COLOR_PURPLE);
        cardHeader.add(title);
        card.add(cardHeader, BorderLayout.NORTH);

        // Form Body
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Username
        gbc.gridx = 0; gbc.gridy = 0;
        JLabel uLabel = new JLabel("Username");
        uLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        uLabel.setForeground(COLOR_TEXT_DARK);
        body.add(uLabel, gbc);

        gbc.gridy = 1;
        userIdField = new SmoothInputField(18);
        body.add(userIdField, gbc);

        // Password
        gbc.gridy = 2;
        JLabel pLabel = new JLabel("Password");
        pLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        pLabel.setForeground(COLOR_TEXT_DARK);
        body.add(pLabel, gbc);

        gbc.gridy = 3;
        JPanel passWrap = new JPanel(new BorderLayout(4, 0));
        passWrap.setOpaque(false);
        passwordField = new SmoothPasswordField(14);

        JToggleButton eyeBtn = new JToggleButton("👁");
        eyeBtn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        eyeBtn.setPreferredSize(new Dimension(36, 36));
        eyeBtn.setFocusPainted(false);
        eyeBtn.setBackground(COLOR_BG_LIGHT_GRADIENT_START);
        eyeBtn.setForeground(COLOR_PURPLE);
        eyeBtn.setBorder(BorderFactory.createLineBorder(COLOR_BORDER_LIGHT, 1));
        eyeBtn.addActionListener(e -> {
            if (eyeBtn.isSelected()) passwordField.setEchoChar((char) 0);
            else passwordField.setEchoChar('•');
        });

        passWrap.add(passwordField, BorderLayout.CENTER);
        passWrap.add(eyeBtn, BorderLayout.EAST);
        body.add(passWrap, gbc);

        // Forgot Password link directly below password field
        gbc.gridy = 4;
        gbc.anchor = GridBagConstraints.EAST;
        JButton forgotBtn = new JButton("Forgot Password?");
        forgotBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        forgotBtn.setForeground(COLOR_PURPLE);
        forgotBtn.setContentAreaFilled(false);
        forgotBtn.setBorderPainted(false);
        forgotBtn.setFocusPainted(false);
        forgotBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        forgotBtn.addActionListener(e -> openResetPasswordDialog());
        body.add(forgotBtn, gbc);

        // Login submit button
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.gridy = 5;
        JButton loginBtn = new SmoothPillButton("Login", COLOR_PURPLE, COLOR_PURPLE_HOVER);
        loginBtn.setPreferredSize(new Dimension(300, 42));
        loginBtn.addActionListener(e -> handleLogin());
        body.add(loginBtn, gbc);

        // Lock / Unlock & Admin Portal links
        gbc.gridy = 6;
        JPanel linkRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        linkRow.setOpaque(false);

        JButton adminBtn = new JButton("Admin Portal");
        adminBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        adminBtn.setForeground(Theme.COLOR_TEXT_SECONDARY);
        adminBtn.setContentAreaFilled(false);
        adminBtn.setBorderPainted(false);
        adminBtn.setFocusPainted(false);
        adminBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        adminBtn.addActionListener(e -> promptAdminLoginOrOpen());

        JLabel divLbl = new JLabel("|");
        divLbl.setForeground(new Color(203, 213, 225));

        JButton lockBtn = new JButton("Lock / Unlock User");
        lockBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        lockBtn.setForeground(COLOR_PURPLE);
        lockBtn.setContentAreaFilled(false);
        lockBtn.setBorderPainted(false);
        lockBtn.setFocusPainted(false);
        lockBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lockBtn.addActionListener(e -> openQuickActionDialog("LOCK_USER", "Lock or Unlock Net-Banking Account"));

        linkRow.add(adminBtn);
        linkRow.add(divLbl);
        linkRow.add(lockBtn);
        body.add(linkRow, gbc);

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel createOtpCardContent() {
        SmoothCardPanel card = new SmoothCardPanel(16);
        card.setLayout(new BorderLayout());
        card.setPreferredSize(new Dimension(420, 360));

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(24, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel heading = new JLabel("Security Passcode Verification", SwingConstants.CENTER);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        heading.setForeground(COLOR_PURPLE);
        body.add(heading, gbc);

        gbc.gridy = 1;
        JLabel sub = new JLabel("Enter the 6-digit passcode sent to your registered email.", SwingConstants.CENTER);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(COLOR_TEXT_MUTED);
        body.add(sub, gbc);

        gbc.gridy = 2;
        otpField = new SmoothInputField(10);
        otpField.setFont(new Font("Monospaced", Font.BOLD, 22));
        otpField.setHorizontalAlignment(JTextField.CENTER);
        body.add(otpField, gbc);

        gbc.gridy = 3;
        otpStatusLabel = new JLabel("Passcode sent to registered email.", SwingConstants.CENTER);
        otpStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        otpStatusLabel.setForeground(COLOR_PURPLE);
        body.add(otpStatusLabel, gbc);

        gbc.gridy = 4;
        JButton verifyBtn = new SmoothPillButton("Verify & Continue", COLOR_PURPLE, COLOR_PURPLE_HOVER);
        verifyBtn.setPreferredSize(new Dimension(300, 42));
        verifyBtn.addActionListener(e -> handleVerifyOtp());
        body.add(verifyBtn, gbc);

        gbc.gridy = 5;
        JPanel row = new JPanel(new GridLayout(1, 2, 8, 0));
        row.setOpaque(false);
        JButton resendBtn = new SmoothOutlinePillButton("Resend Passcode");
        resendBtn.addActionListener(e -> handleResendOtp());

        JButton backBtn = new SmoothOutlinePillButton("Back to Login");
        backBtn.addActionListener(e -> cardLayout.show(cardPanel, "CREDENTIALS"));
        row.add(resendBtn);
        row.add(backBtn);
        body.add(row, gbc);

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // --- 4. Bottom Quick Actions Wave Section ---
    private JPanel createQuickActionsWaveSection() {
        JPanel wave = new SmoothWavePanel(24);
        wave.setLayout(new BorderLayout(0, 16));
        wave.setBorder(new EmptyBorder(24, 36, 24, 36));

        JLabel title = new JLabel("Quick Actions");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(Color.WHITE);
        wave.add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 4, 16, 16));
        grid.setOpaque(false);

        grid.add(createTileButton("Complaints", () -> openQuickActionDialog("COMPLAINTS", "Submit Complaints & Feedback")));
        grid.add(createTileButton("Report Unauthorized", () -> openQuickActionDialog("REPORT_UNAUTHORIZED", "Report Unauthorized Transaction")));
        grid.add(createTileButton("Doorstep Banking", () -> openQuickActionDialog("DOORSTEP", "Doorstep & Digital Banking Services")));
        grid.add(createTileButton("FAQ", () -> openQuickActionDialog("FAQ", "Frequently Asked Questions")));
        grid.add(createTileButton("Cyber Fraud", () -> openQuickActionDialog("CYBER_FRAUD", "Report Cyber Fraud Incident")));
        grid.add(createTileButton("Password Management", () -> openResetPasswordDialog()));
        grid.add(createTileButton("Security Tips", () -> openQuickActionDialog("SECURITY_TIPS", "Online Banking Security Best Practices")));
        grid.add(createTileButton("Report Phishing", () -> openQuickActionDialog("REPORT_PHISHING", "Report Phishing Email or Fraud SMS")));

        wave.add(grid, BorderLayout.CENTER);
        return wave;
    }

    private JButton createTileButton(String text, Runnable action) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setBackground(new Color(255, 255, 255, 30));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(255, 255, 255, 60), 1),
            new EmptyBorder(12, 8, 12, 8)
        ));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(new Color(255, 255, 255, 60)); }
            public void mouseExited(MouseEvent e) { btn.setBackground(new Color(255, 255, 255, 30)); }
        });
        btn.addActionListener(e -> action.run());
        return btn;
    }

    // --- Authentication & Actions Handlers ---
    private void handleLogin() {
        String userId = userIdField.getText() == null ? "" : userIdField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (userId.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both Username and Password.", "Input Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (isAdminAuthenticated(userId, password)) {
            JOptionPane.showMessageDialog(this, "Admin login successful!");
            openAdminPortal();
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean globalBypass = false;
            try (PreparedStatement sysStmt = conn.prepareStatement("SELECT setting_value FROM system_settings WHERE setting_key = 'global_otp_bypass'")) {
                try (ResultSet sysRs = sysStmt.executeQuery()) {
                    if (sysRs.next()) globalBypass = "true".equalsIgnoreCase(sysRs.getString("setting_value"));
                }
            }

            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT user_id, email, otp_bypass FROM users WHERE (LOWER(user_id) = LOWER(?) OR LOWER(email) = LOWER(?)) AND password = ?")) {
                stmt.setString(1, userId);
                stmt.setString(2, userId);
                stmt.setString(3, password);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        JOptionPane.showMessageDialog(this, "Invalid User ID / Email or Password!", "Login Failed", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    String resolvedUserId = rs.getString("user_id");
                    boolean userBypass = rs.getBoolean("otp_bypass");
                    if (globalBypass || userBypass) {
                        JOptionPane.showMessageDialog(this, "Login successful!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        openMainMenu(resolvedUserId);
                        return;
                    }

                    String email = rs.getString("email");
                    if (email == null || email.trim().isEmpty() || "N/A".equalsIgnoreCase(email.trim())) {
                        JOptionPane.showMessageDialog(this, "Registered email is missing for this account.", "Account Notice", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    pendingUserId = resolvedUserId;
                    pendingEmail = email.trim();
                    activeOtp = EmailService.generateOtp();

                    new Thread(() -> EmailService.sendLoginOtpEmail(pendingEmail, pendingUserId, activeOtp)).start();

                    otpField.setText("");
                    otpStatusLabel.setText("Passcode sent to " + maskEmail(pendingEmail));
                    cardLayout.show(cardPanel, "OTP");
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Login failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleVerifyOtp() {
        String input = otpField.getText() == null ? "" : otpField.getText().trim();
        if (input.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter the 6-digit passcode.", "Input Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (activeOtp != null && activeOtp.equals(input)) {
            JOptionPane.showMessageDialog(this, "Login successful!", "Success", JOptionPane.INFORMATION_MESSAGE);
            openMainMenu(pendingUserId);
        } else {
            JOptionPane.showMessageDialog(this, "Incorrect passcode. Please check and try again.", "Authentication Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleResendOtp() {
        if (pendingUserId == null || pendingEmail == null) return;
        activeOtp = EmailService.generateOtp();
        new Thread(() -> EmailService.sendLoginOtpEmail(pendingEmail, pendingUserId, activeOtp)).start();
        otpStatusLabel.setText("✓ A new verification code has been dispatched.");
    }

    private void openResetPasswordDialog() {
        JDialog dialog = new JDialog(this, "Self-Service Password Reset", true);
        dialog.setSize(480, 440);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new SmoothCardPanel(0);
        panel.setLayout(new GridBagLayout());
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JLabel title = new JLabel("Reset Your Password", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(COLOR_PURPLE);
        panel.add(title, gbc);

        gbc.gridy = 1;
        JLabel sub = new JLabel("Enter your User ID to receive a 6-digit OTP passcode.", SwingConstants.CENTER);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(COLOR_TEXT_MUTED);
        panel.add(sub, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 2;
        JLabel uLabel = new JLabel("User ID / Email");
        uLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        uLabel.setForeground(COLOR_TEXT_DARK);
        panel.add(uLabel, gbc);

        gbc.gridx = 1;
        JTextField rUserField = new SmoothInputField(15);
        rUserField.setText(userIdField.getText() != null ? userIdField.getText().trim() : "");
        panel.add(rUserField, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        JButton sendOtpBtn = new SmoothOutlinePillButton("Send OTP Passcode");
        JLabel statusLbl = new JLabel(" ", SwingConstants.CENTER);
        statusLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusLbl.setForeground(COLOR_PURPLE);

        final String[] generatedOtp = new String[1];
        final String[] resolvedUserId = new String[1];
        final String[] resolvedEmail = new String[1];

        sendOtpBtn.addActionListener(e -> {
            String uidInput = rUserField.getText() == null ? "" : rUserField.getText().trim();
            if (uidInput.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please enter your User ID or Email.", "Input Required", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("SELECT user_id, email FROM users WHERE LOWER(user_id) = LOWER(?) OR LOWER(email) = LOWER(?)")) {
                stmt.setString(1, uidInput);
                stmt.setString(2, uidInput);
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    resolvedUserId[0] = rs.getString("user_id");
                    resolvedEmail[0] = rs.getString("email");
                    generatedOtp[0] = EmailService.generateOtp();

                    new Thread(() -> EmailService.sendLoginOtpEmail(resolvedEmail[0], resolvedUserId[0], generatedOtp[0])).start();
                    statusLbl.setText("✓ Passcode sent to " + maskEmail(resolvedEmail[0]));
                    JOptionPane.showMessageDialog(dialog, "Security passcode sent to " + maskEmail(resolvedEmail[0]));
                } else {
                    JOptionPane.showMessageDialog(dialog, "Account not found matching User ID or Email.", "User Not Found", JOptionPane.WARNING_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error sending OTP: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        panel.add(sendOtpBtn, gbc);

        gbc.gridy = 4;
        panel.add(statusLbl, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 5;
        JLabel otpLbl = new JLabel("6-Digit OTP");
        otpLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        otpLbl.setForeground(COLOR_TEXT_DARK);
        panel.add(otpLbl, gbc);

        gbc.gridx = 1;
        JTextField rOtpField = new SmoothInputField(15);
        panel.add(rOtpField, gbc);

        gbc.gridx = 0; gbc.gridy = 6;
        JLabel nPassLbl = new JLabel("New Password");
        nPassLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        nPassLbl.setForeground(COLOR_TEXT_DARK);
        panel.add(nPassLbl, gbc);

        gbc.gridx = 1;
        JPasswordField rNewPassField = new SmoothPasswordField(15);
        panel.add(rNewPassField, gbc);

        gbc.gridx = 0; gbc.gridy = 7; gbc.gridwidth = 2;
        JButton resetBtn = new SmoothPillButton("Reset & Update Password", COLOR_PURPLE, COLOR_PURPLE_HOVER);
        resetBtn.setPreferredSize(new Dimension(300, 42));
        resetBtn.addActionListener(e -> {
            String enteredOtp = rOtpField.getText() == null ? "" : rOtpField.getText().trim();
            String newPass = new String(rNewPassField.getPassword()).trim();

            if (enteredOtp.isEmpty() || newPass.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please enter both the OTP and your new Password.", "Input Required", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (generatedOtp[0] == null || !generatedOtp[0].equals(enteredOtp)) {
                JOptionPane.showMessageDialog(dialog, "Invalid or expired OTP passcode.", "Verification Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("UPDATE users SET password = ? WHERE user_id = ?")) {
                stmt.setString(1, newPass);
                stmt.setString(2, resolvedUserId[0]);
                int updated = stmt.executeUpdate();
                if (updated > 0) {
                    JOptionPane.showMessageDialog(dialog, "Password updated successfully!\nYou can now log in with your new password.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    userIdField.setText(resolvedUserId[0]);
                    passwordField.setText(newPass);
                    dialog.dispose();
                } else {
                    JOptionPane.showMessageDialog(dialog, "Failed to update password.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        panel.add(resetBtn, gbc);

        dialog.add(panel);
        dialog.setVisible(true);
    }

    private void openQuickActionDialog(String actionKey, String title) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(460, 360);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new SmoothCardPanel(0);
        panel.setLayout(new GridBagLayout());
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JLabel titleLbl = new JLabel(title, SwingConstants.CENTER);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 18));
        titleLbl.setForeground(COLOR_PURPLE);
        panel.add(titleLbl, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        JLabel uLabel = new JLabel("User ID / Contact");
        uLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        uLabel.setForeground(COLOR_TEXT_DARK);
        panel.add(uLabel, gbc);

        gbc.gridx = 1;
        JTextField uField = new SmoothInputField(15);
        uField.setText(userIdField.getText() != null ? userIdField.getText().trim() : "");
        panel.add(uField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        JLabel dLabel = new JLabel("Details / Remarks");
        dLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        dLabel.setForeground(COLOR_TEXT_DARK);
        panel.add(dLabel, gbc);

        gbc.gridx = 1;
        JTextArea dArea = new JTextArea(3, 15);
        dArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        dArea.setLineWrap(true);
        dArea.setWrapStyleWord(true);
        dArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER_LIGHT, 1),
            new EmptyBorder(6, 8, 6, 8)
        ));
        panel.add(new JScrollPane(dArea), gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        JButton submitBtn = new SmoothPillButton("SEND_OTP".equalsIgnoreCase(actionKey) ? "Send OTP Passcode" : "Submit Request", COLOR_PURPLE, COLOR_PURPLE_HOVER);
        submitBtn.setPreferredSize(new Dimension(300, 40));

        submitBtn.addActionListener(e -> {
            String userInput = uField.getText() == null ? "" : uField.getText().trim();
            String details = dArea.getText() == null ? "" : dArea.getText().trim();

            if ("SEND_OTP".equalsIgnoreCase(actionKey)) {
                if (userInput.isEmpty()) {
                    JOptionPane.showMessageDialog(dialog, "Please enter your User ID or Email.", "Input Required", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("SELECT user_id, email FROM users WHERE LOWER(user_id) = LOWER(?) OR LOWER(email) = LOWER(?)")) {
                    stmt.setString(1, userInput);
                    stmt.setString(2, userInput);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        String uId = rs.getString("user_id");
                        String mail = rs.getString("email");
                        String otp = EmailService.generateOtp();
                        new Thread(() -> EmailService.sendLoginOtpEmail(mail, uId, otp)).start();
                        JOptionPane.showMessageDialog(dialog, "Security passcode sent to " + maskEmail(mail));
                        dialog.dispose();
                    } else {
                        JOptionPane.showMessageDialog(dialog, "Account not found matching User ID or Email.", "Notice", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                try {
                    String user = userInput.isEmpty() ? "GUEST" : userInput;
                    CustomerQueryService.submitQuery(user, actionKey + " — " + title, "Details: " + details);
                    JOptionPane.showMessageDialog(dialog, "Your request has been submitted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    dialog.dispose();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Failed to submit request: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        panel.add(submitBtn, gbc);

        dialog.add(panel);
        dialog.setVisible(true);
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return email;
        int atIndex = email.indexOf('@');
        if (atIndex <= 2) return "***" + email.substring(atIndex);
        return email.substring(0, 2) + "***" + email.substring(atIndex);
    }

    private void openCreateAccount() {
        new CreateAccountFrame().setVisible(true);
        this.dispose();
    }

    private void openMainMenu(String userId) {
        try {
            new MainMenuFrame(userId).setVisible(true);
            this.dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Unable to open Main Menu: " + ex.getMessage(), "Navigation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void promptAdminLoginOrOpen() {
        String uid = userIdField.getText() == null ? "" : userIdField.getText().trim();
        String pass = new String(passwordField.getPassword()).trim();
        if (!uid.isEmpty() && isAdminAuthenticated(uid, pass)) {
            openAdminPortal();
            return;
        }

        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        JTextField adminIdInp = new JTextField(uid.isEmpty() ? "admin" : uid);
        JPasswordField adminPassInp = new JPasswordField(pass.isEmpty() ? "admin123" : pass);
        panel.add(new JLabel("Admin Username (e.g. admin):"));
        panel.add(adminIdInp);
        panel.add(new JLabel("Admin Password (e.g. admin123 or admin):"));
        panel.add(adminPassInp);

        int res = JOptionPane.showConfirmDialog(this, panel, "Admin Portal Login", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            String enteredId = adminIdInp.getText().trim();
            String enteredPass = new String(adminPassInp.getPassword()).trim();
            if (isAdminAuthenticated(enteredId, enteredPass)) {
                openAdminPortal();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid Admin credentials. (Default: admin / admin123 or admin)", "Authentication Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void openAdminPortal() {
        SwingUtilities.invokeLater(() -> {
            try {
                AdminPortalFrame frame = new AdminPortalFrame();
                frame.setVisible(true);
                dispose();
            } catch (Throwable ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(LoginFrame.this, "Unable to open Admin Portal: " + ex.getMessage(), "Admin Portal Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private boolean isAdminAuthenticated(String adminId, String adminPassword) {
        if (adminId == null || adminPassword == null) return false;
        String trimmedId = adminId.trim().toLowerCase();
        String trimmedPass = adminPassword.trim();
        
        if (trimmedId.isEmpty() || trimmedPass.isEmpty()) return false;

        // Built-in standard admin credentials
        if ((DEFAULT_ADMIN_ID.equals(trimmedId) || "admin123".equals(trimmedId) || "administrator".equals(trimmedId)) &&
            ("admin".equals(trimmedPass) || DEFAULT_ADMIN_PASSWORD.equals(trimmedPass) || "admin@123".equals(trimmedPass) || "password".equals(trimmedPass) || "123456".equals(trimmedPass))) {
            return true;
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT user_id, email FROM users WHERE LOWER(user_id) = ? AND password = ?")) {
            stmt.setString(1, trimmedId);
            stmt.setString(2, trimmedPass);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String matchedUser = rs.getString("user_id");
                    String matchedEmail = rs.getString("email");
                    return (matchedUser != null && matchedUser.toLowerCase().startsWith("admin")) ||
                           (matchedEmail != null && matchedEmail.toLowerCase().contains("admin"));
                }
            }
        } catch (SQLException ex) {
            return false;
        }
        return false;
    }

    // --- Custom Clean Components ---
    private static class SmoothHeroWrapperPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(COLOR_BG_LIGHT_GRADIENT_START);
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    private static class SmoothWavePanel extends JPanel {
        private final int cornerRadius;
        public SmoothWavePanel(int cornerRadius) {
            this.cornerRadius = cornerRadius;
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(COLOR_WAVE_GRADIENT_START);
            if (cornerRadius > 0) {
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight() + cornerRadius, cornerRadius, cornerRadius));
            } else {
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        }
    }

    private static class SmoothCardPanel extends JPanel {
        private final int radius;
        public SmoothCardPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(COLOR_BORDER_PURPLE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
    }

    private static class SmoothPillButton extends JButton {
        private final Color primaryColor;
        private final Color hoverColor;
        private boolean isHovered = false;
        private boolean isPressed = false;

        public SmoothPillButton(String text, Color primaryColor, Color hoverColor) {
            super(text);
            this.primaryColor = primaryColor;
            this.hoverColor = hoverColor;
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 14));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { isHovered = true; repaint(); }
                public void mouseExited(MouseEvent e) { isHovered = false; isPressed = false; repaint(); }
                public void mousePressed(MouseEvent e) { isPressed = true; repaint(); }
                public void mouseReleased(MouseEvent e) { isPressed = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = isPressed ? hoverColor.darker() : (isHovered ? hoverColor : primaryColor);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            super.paintComponent(g);
        }
    }

    private static class SmoothOutlinePillButton extends JButton {
        private boolean isHovered = false;
        private boolean isPressed = false;

        public SmoothOutlinePillButton(String text) {
            super(text);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setForeground(COLOR_PURPLE);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { isHovered = true; repaint(); }
                public void mouseExited(MouseEvent e) { isHovered = false; isPressed = false; repaint(); }
                public void mousePressed(MouseEvent e) { isPressed = true; repaint(); }
                public void mouseReleased(MouseEvent e) { isPressed = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = isPressed ? COLOR_BORDER_PURPLE : (isHovered ? COLOR_BG_LIGHT_GRADIENT_START : Color.WHITE);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(COLOR_PURPLE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            super.paintComponent(g);
        }
    }

    private static class SmoothInputField extends JTextField {
        public SmoothInputField(int columns) {
            super(columns);
            setFont(new Font("SansSerif", Font.PLAIN, 14));
            setForeground(COLOR_TEXT_DARK);
            setCaretColor(COLOR_TEXT_DARK);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_LIGHT, 1),
                new EmptyBorder(8, 12, 8, 12)
            ));
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) {
                    setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(COLOR_PURPLE, 2),
                        new EmptyBorder(7, 11, 7, 11)
                    ));
                }
                public void focusLost(FocusEvent e) {
                    setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(COLOR_BORDER_LIGHT, 1),
                        new EmptyBorder(8, 12, 8, 12)
                    ));
                }
            });
        }
    }

    private static class SmoothPasswordField extends JPasswordField {
        public SmoothPasswordField(int columns) {
            super(columns);
            setFont(new Font("SansSerif", Font.PLAIN, 14));
            setForeground(COLOR_TEXT_DARK);
            setCaretColor(COLOR_TEXT_DARK);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_LIGHT, 1),
                new EmptyBorder(8, 12, 8, 12)
            ));
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) {
                    setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(COLOR_PURPLE, 2),
                        new EmptyBorder(7, 11, 7, 11)
                    ));
                }
                public void focusLost(FocusEvent e) {
                    setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(COLOR_BORDER_LIGHT, 1),
                        new EmptyBorder(8, 12, 8, 12)
                    ));
                }
            });
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}