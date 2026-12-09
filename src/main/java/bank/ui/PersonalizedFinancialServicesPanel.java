package bank.ui;

import bank.service.BankingServicePortalService;
import bank.service.BankingServicePortalService.FinancialHealthProfile;
import bank.service.BankingServicePortalService.PersonalizedOffer;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Locale;

public class PersonalizedFinancialServicesPanel extends JPanel {
    public interface RdOpener {
        void openRd(double monthlyAmount, int tenureMonths);
    }

    private final String userId;
    private final Runnable onNavigateToSave;
    private final Runnable onNavigateToInvest;
    private final Runnable onNavigateToServices;
    private final RdOpener rdOpener;

    private JPanel metricsGrid;
    private JPanel offersContainer;
    private JTextArea strategyArea;

    // Goal simulator fields
    private JComboBox<String> goalCombo;
    private JTextField targetAmountField;
    private JComboBox<String> durationCombo;
    private JLabel monthlyResultLabel;

    public PersonalizedFinancialServicesPanel(String userId, Runnable onNavigateToSave, Runnable onNavigateToInvest, Runnable onNavigateToServices) {
        this(userId, onNavigateToSave, onNavigateToInvest, onNavigateToServices, null);
    }

    public PersonalizedFinancialServicesPanel(String userId, Runnable onNavigateToSave, Runnable onNavigateToInvest, Runnable onNavigateToServices, RdOpener rdOpener) {
        this.userId = userId;
        this.onNavigateToSave = onNavigateToSave;
        this.onNavigateToInvest = onNavigateToInvest;
        this.onNavigateToServices = onNavigateToServices;
        this.rdOpener = rdOpener;

        setLayout(new BorderLayout(16, 16));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildMainScrollableContent(), BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 4));
        titles.setOpaque(false);

        JLabel mainTitle = new JLabel("Personalized Financial Services & Wealth Strategy");
        mainTitle.setFont(Theme.FONT_TITLE);
        mainTitle.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subTitle = new JLabel("Custom tailored financial insights, pre-approved offers, and goal savings based on your real-time banking activity.");
        subTitle.setFont(Theme.FONT_BODY);
        subTitle.setForeground(Theme.COLOR_TEXT_SECONDARY);

        titles.add(mainTitle);
        titles.add(subTitle);
        header.add(titles, BorderLayout.WEST);

        JButton refreshBtn = new JButton("↻ Refresh Analysis");
        Theme.styleSecondaryButton(refreshBtn);
        refreshBtn.addActionListener(e -> refreshData());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        right.setOpaque(false);
        right.add(refreshBtn);
        header.add(right, BorderLayout.EAST);

        return header;
    }

    private JScrollPane buildMainScrollableContent() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);

        // 1. Metric Cards Grid
        metricsGrid = new JPanel(new GridLayout(1, 4, 14, 14));
        metricsGrid.setOpaque(false);
        metricsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        container.add(metricsGrid);
        container.add(Box.createRigidArea(new Dimension(0, 16)));

        // 2. Strategic Insights Card
        JPanel strategyCard = new JPanel(new BorderLayout(10, 10));
        Theme.styleCard(strategyCard);
        strategyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        JLabel stratTitle = new JLabel("Personalized Advisory & Wealth Insights");
        stratTitle.setFont(Theme.FONT_BODY_BOLD);
        stratTitle.setForeground(Theme.COLOR_BRAND);

        strategyArea = new JTextArea();
        strategyArea.setFont(Theme.FONT_BODY);
        strategyArea.setLineWrap(true);
        strategyArea.setWrapStyleWord(true);
        strategyArea.setEditable(false);
        strategyArea.setOpaque(false);
        strategyArea.setForeground(Theme.COLOR_TEXT_PRIMARY);

        strategyCard.add(stratTitle, BorderLayout.NORTH);
        strategyCard.add(strategyArea, BorderLayout.CENTER);
        container.add(strategyCard);
        container.add(Box.createRigidArea(new Dimension(0, 16)));

        // 3. Goal Savings Simulator
        JPanel simCard = buildGoalSimulatorCard();
        simCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        container.add(simCard);
        container.add(Box.createRigidArea(new Dimension(0, 16)));

        // 4. Pre-approved Personalized Offers Section
        JLabel offersLabel = new JLabel("Exclusive Pre-Approved Financial Services For You");
        offersLabel.setFont(Theme.FONT_HEADING);
        offersLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);
        offersLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(offersLabel);
        container.add(Box.createRigidArea(new Dimension(0, 10)));

        offersContainer = new JPanel();
        offersContainer.setLayout(new BoxLayout(offersContainer, BoxLayout.Y_AXIS));
        offersContainer.setOpaque(false);
        container.add(offersContainer);

        JScrollPane scroll = new JScrollPane(container);
        scroll.getViewport().setBackground(Theme.COLOR_BG);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel buildGoalSimulatorCard() {
        JPanel card = new JPanel(new BorderLayout(12, 12));
        Theme.styleCard(card);

        JLabel title = new JLabel("Goal-Based Savings & Recurring Deposit Simulator");
        title.setFont(Theme.FONT_BODY_BOLD);
        title.setForeground(Theme.COLOR_BRAND);
        card.add(title, BorderLayout.NORTH);

        JPanel controls = new JPanel(new GridLayout(1, 4, 12, 12));
        controls.setOpaque(false);

        // Goal selector
        JPanel gPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        gPanel.setOpaque(false);
        JLabel gLbl = new JLabel("Financial Goal");
        gLbl.setFont(Theme.FONT_SMALL_BOLD);
        gLbl.setForeground(Theme.COLOR_TEXT_SECONDARY);
        goalCombo = new JComboBox<>(new String[]{
            "Emergency Fund (6-Mo Reserve)",
            "Home Purchase Downpayment",
            "New Car Purchase",
            "Child Higher Education",
            "Annual Family Vacation"
        });
        gPanel.add(gLbl);
        gPanel.add(goalCombo);

        // Target amount
        JPanel aPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        aPanel.setOpaque(false);
        JLabel aLbl = new JLabel("Target Amount (₹)");
        aLbl.setFont(Theme.FONT_SMALL_BOLD);
        aLbl.setForeground(Theme.COLOR_TEXT_SECONDARY);
        targetAmountField = new JTextField("100000");
        aPanel.add(aLbl);
        aPanel.add(targetAmountField);

        // Duration
        JPanel dPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        dPanel.setOpaque(false);
        JLabel dLbl = new JLabel("Timeframe (Months)");
        dLbl.setFont(Theme.FONT_SMALL_BOLD);
        dLbl.setForeground(Theme.COLOR_TEXT_SECONDARY);
        durationCombo = new JComboBox<>(new String[]{"6", "12", "24", "36", "60"});
        durationCombo.setSelectedIndex(1); // 12
        dPanel.add(dLbl);
        dPanel.add(durationCombo);

        // Required Monthly Contribution
        JPanel rPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        rPanel.setOpaque(false);
        JLabel rLbl = new JLabel("Monthly Target (₹)");
        rLbl.setFont(Theme.FONT_SMALL_BOLD);
        rLbl.setForeground(Theme.COLOR_TEXT_SECONDARY);
        monthlyResultLabel = new JLabel("₹ 8,334 / mo");
        monthlyResultLabel.setFont(Theme.FONT_HEADING);
        monthlyResultLabel.setForeground(Theme.COLOR_BRAND);
        rPanel.add(rLbl);
        rPanel.add(monthlyResultLabel);

        controls.add(gPanel);
        controls.add(aPanel);
        controls.add(dPanel);
        controls.add(rPanel);

        card.add(controls, BorderLayout.CENTER);

        Runnable recompute = () -> {
            try {
                double target = Double.parseDouble(targetAmountField.getText().trim());
                int months = Integer.parseInt((String) durationCombo.getSelectedItem());
                double req = target / Math.max(1, months);
                monthlyResultLabel.setText(String.format(Locale.ROOT, "₹ %,.0f / mo", req));
            } catch (Exception ex) {
                monthlyResultLabel.setText("₹ -");
            }
        };

        targetAmountField.addActionListener(e -> recompute.run());
        durationCombo.addActionListener(e -> recompute.run());
        recompute.run();

        JPanel bottomRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomRow.setOpaque(false);

        JButton createRdBtn = new JButton("Set Up Automated Recurring Deposit →");
        Theme.stylePrimaryButton(createRdBtn);
        createRdBtn.addActionListener(e -> {
            try {
                double target = Double.parseDouble(targetAmountField.getText().trim());
                int months = Integer.parseInt((String) durationCombo.getSelectedItem());
                double req = Math.ceil(target / Math.max(1, months));
                if (rdOpener != null) {
                    rdOpener.openRd(req, months);
                } else if (onNavigateToSave != null) {
                    onNavigateToSave.run();
                }
            } catch (Exception ex) {
                if (onNavigateToSave != null) onNavigateToSave.run();
            }
        });

        bottomRow.add(createRdBtn);
        card.add(bottomRow, BorderLayout.SOUTH);

        return card;
    }

    public void refreshData() {
        FinancialHealthProfile profile = BankingServicePortalService.getFinancialHealthProfile(userId);

        // Update metrics
        metricsGrid.removeAll();
        metricsGrid.add(createMetricCard("FINANCIAL HEALTH", profile.healthScore + " / 100", profile.healthTier));
        metricsGrid.add(createMetricCard("ESTIMATED NET WORTH", String.format(Locale.ROOT, "₹ %,.2f", profile.totalNetWorth), "Liquid & Term"));
        metricsGrid.add(createMetricCard("TERM DEPOSITS (FD+RD)", String.format(Locale.ROOT, "₹ %,.2f", profile.fdHoldings + profile.rdHoldings), "Guaranteed Yield"));
        metricsGrid.add(createMetricCard("MONTHLY CAPACITY", String.format(Locale.ROOT, "₹ %,.2f", profile.monthlySavingsCapacity), "For SIP / RD"));
        metricsGrid.revalidate();
        metricsGrid.repaint();

        // Update Strategy
        StringBuilder sb = new StringBuilder();
        sb.append(profile.recommendedAction).append("\n\n");
        if (profile.financialTips != null) {
            for (String tip : profile.financialTips) {
                sb.append("• ").append(tip).append("\n");
            }
        }
        strategyArea.setText(sb.toString().trim());

        // Update Offers
        offersContainer.removeAll();
        List<PersonalizedOffer> offers = profile.personalizedOffers;
        if (offers == null || offers.isEmpty()) {
            JLabel empty = new JLabel("No personalized offers currently available for your account tier.");
            empty.setFont(Theme.FONT_BODY);
            empty.setForeground(Theme.COLOR_TEXT_SECONDARY);
            offersContainer.add(empty);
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

                JLabel badge = new JLabel(offer.badge != null ? offer.badge.toUpperCase() : "RECOMMENDED");
                badge.setFont(Theme.FONT_SMALL_BOLD);
                badge.setForeground(Theme.COLOR_BRAND);

                JLabel title = new JLabel(offer.title);
                title.setFont(Theme.FONT_HEADING);
                title.setForeground(Theme.COLOR_TEXT_PRIMARY);

                titleRow.add(badge);
                titleRow.add(new JLabel("•"));
                titleRow.add(title);

                JLabel desc = new JLabel(offer.description);
                desc.setFont(Theme.FONT_BODY);
                desc.setForeground(Theme.COLOR_TEXT_SECONDARY);

                JLabel ben = new JLabel("Benefit: " + offer.benefit);
                ben.setFont(Theme.FONT_BODY_BOLD);
                ben.setForeground(Theme.COLOR_BRAND);

                left.add(titleRow);
                left.add(desc);
                left.add(ben);

                JPanel right = new JPanel(new GridBagLayout());
                right.setOpaque(false);

                JButton btn = new JButton(offer.recommendedAction != null ? offer.recommendedAction : "Apply Now");
                Theme.stylePrimaryButton(btn);
                btn.addActionListener(e -> {
                    // Automatically trigger RD setup if the offer relates to RD / Recurring Deposit
                    if ("RD_ACCOUNT".equals(offer.targetServiceCode) || (offer.title != null && offer.title.toLowerCase().contains("recurring deposit"))) {
                        if (rdOpener != null) {
                            rdOpener.openRd(2000.0, 12);
                            return;
                        } else if (onNavigateToSave != null) {
                            onNavigateToSave.run();
                            return;
                        }
                    }

                    String details = JOptionPane.showInputDialog(
                        this,
                        "Claim Personalized Offer: " + offer.title + "\nBenefit: " + offer.benefit + "\n\nAny additional instructions:",
                        "Personalized Service Request",
                        JOptionPane.QUESTION_MESSAGE
                    );
                    if (details == null) return;
                    try {
                        String reqDetails = "Personalized Offer: " + offer.title + " | " + offer.benefit + (details.trim().isEmpty() ? "" : " | " + details.trim());
                        BankingServicePortalService.submitServiceRequest(userId, offer.targetServiceCode, reqDetails);
                        JOptionPane.showMessageDialog(this, "Your request for " + offer.title + " has been submitted successfully!");
                        if (onNavigateToServices != null) onNavigateToServices.run();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Failed to submit request: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                });
                right.add(btn);

                card.add(left, BorderLayout.CENTER);
                card.add(right, BorderLayout.EAST);

                offersContainer.add(card);
                offersContainer.add(Box.createRigidArea(new Dimension(0, 10)));
            }
        }
        offersContainer.revalidate();
        offersContainer.repaint();
    }

    private JPanel createMetricCard(String label, String value, String sub) {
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
}

