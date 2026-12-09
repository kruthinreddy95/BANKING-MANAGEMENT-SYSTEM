package bank.ui;

import bank.service.AiService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class AiAssistantDialog extends JDialog {

    private final String userId;
    private final AiService aiService;
    private JEditorPane chatPane;
    private JTextField inputField;
    private JButton sendButton;
    private JProgressBar progressBar;
    private StringBuilder chatHistoryHtml;

    public AiAssistantDialog(Frame owner, String userId) {
        super(owner, "SOUND AI Financial Assistant", false);
        this.userId = userId;
        this.aiService = new AiService();
        this.chatHistoryHtml = new StringBuilder();

        setSize(780, 620);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        initUI();
        appendWelcomeMessage();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        root.setBackground(Theme.COLOR_BG);

        // Header Panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("SOUND Financial Assistant");
        titleLabel.setFont(Theme.FONT_TITLE);
        titleLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("Intelligent banking support and account intelligence");
        subtitleLabel.setFont(Theme.FONT_SMALL);
        subtitleLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);

        JPanel headerText = new JPanel(new GridLayout(2, 1, 0, 2));
        headerText.setOpaque(false);
        headerText.add(titleLabel);
        headerText.add(subtitleLabel);

        headerPanel.add(headerText, BorderLayout.WEST);

        // Progress bar for async loading
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        progressBar.setPreferredSize(new Dimension(150, 16));
        progressBar.setForeground(Theme.COLOR_ACCENT);
        headerPanel.add(progressBar, BorderLayout.EAST);

        root.add(headerPanel, BorderLayout.NORTH);

        // Center Chat Area
        chatPane = new JEditorPane();
        chatPane.setContentType("text/html");
        chatPane.setEditable(false);
        chatPane.setMargin(new Insets(10, 10, 10, 10));
        chatPane.setBackground(Theme.COLOR_SURFACE);
        chatPane.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JScrollPane scrollPane = new JScrollPane(chatPane);
        scrollPane.getViewport().setBackground(Theme.COLOR_SURFACE);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        root.add(scrollPane, BorderLayout.CENTER);

        // Bottom Input & Suggestions Area
        JPanel bottomContainer = new JPanel(new BorderLayout(8, 8));
        bottomContainer.setOpaque(false);

        // Suggestion Chips
        JPanel chipsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chipsPanel.setOpaque(false);

        chipsPanel.add(createChipButton("Financial Health", "Provide a financial health summary of my account."));
        chipsPanel.add(createChipButton("FD vs RD Advice", "Explain Fixed Deposits vs Recurring Deposits and recommend what is best for me."));
        chipsPanel.add(createChipButton("Loan Advice", "What loan options do I have and what are the interest rates?"));
        chipsPanel.add(createChipButton("Investment Tips", "Give me investment and Demat trading recommendations."));

        bottomContainer.add(chipsPanel, BorderLayout.NORTH);

        // Text input field + Send button
        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.setOpaque(false);

        inputField = new JTextField();
        Theme.styleInputField(inputField);
        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendMessage();
                }
            }
        });

        sendButton = new JButton("Send");
        Theme.stylePrimaryButton(sendButton);
        sendButton.addActionListener(e -> sendMessage());

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        bottomContainer.add(inputPanel, BorderLayout.SOUTH);
        root.add(bottomContainer, BorderLayout.SOUTH);

        add(root);
    }

    private JButton createChipButton(String label, String prompt) {
        JButton chip = new JButton(label);
        Theme.styleSecondaryButton(chip);
        chip.addActionListener(e -> {
            inputField.setText(prompt);
            sendMessage();
        });
        return chip;
    }

    private void appendWelcomeMessage() {
        chatHistoryHtml.append("<html><head><style>")
                .append("body { font-family: sans-serif; margin: 10px; color: #111110; background-color: #FFFFFF; } ")
                .append(".bot-msg { background-color: #F4F4F2; border-radius: 6px; padding: 10px 14px; margin-bottom: 12px; border-left: 3px solid #184C78; color: #111110; } ")
                .append(".user-msg { background-color: #EEF3F8; border-radius: 6px; padding: 10px 14px; margin-bottom: 12px; border-right: 3px solid #227045; text-align: right; color: #111110; } ")
                .append(".title { font-weight: bold; color: #184C78; margin-bottom: 4px; } ")
                .append("</style></head><body>");

        chatHistoryHtml.append("<div class='bot-msg'>")
                .append("<div class='title'>SOUND Assistant</div>")
                .append("Hello! I am your 24/7 SOUND AI Smart Financial Assistant.<br>")
                .append("I can analyze your account, recommend savings & loans, or answer any banking queries. How can I help you today?")
                .append("</div>");

        updateChatPane();
    }

    private void sendMessage() {
        String userText = inputField.getText().trim();
        if (userText.isEmpty()) return;

        inputField.setText("");
        inputField.setEnabled(false);
        sendButton.setEnabled(false);
        progressBar.setVisible(true);

        // Append user message
        chatHistoryHtml.append("<div class='user-msg'>")
                .append("<div class='title' style='color: #0369a1;'>You</div>")
                .append(escapeHtml(userText))
                .append("</div>");
        updateChatPane();

        // Run AI query in background SwingWorker
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return aiService.askFinancialAssistant(userId, userText);
            }

            @Override
            protected void done() {
                try {
                    String aiResponse = get();
                    chatHistoryHtml.append("<div class='bot-msg'>")
                            .append("<div class='title'>🤖 AI Assistant</div>")
                            .append(formatMarkdownToHtml(aiResponse))
                            .append("</div>");
                } catch (Exception ex) {
                    chatHistoryHtml.append("<div class='bot-msg' style='border-left-color: #dc2626;'>")
                            .append("<div class='title' style='color: #dc2626;'>Error</div>")
                            .append("Sorry, I encountered an issue processing your request: ").append(escapeHtml(ex.getMessage()))
                            .append("</div>");
                } finally {
                    inputField.setEnabled(true);
                    sendButton.setEnabled(true);
                    progressBar.setVisible(false);
                    updateChatPane();
                    inputField.requestFocusInWindow();
                }
            }
        }.execute();
    }

    private void updateChatPane() {
        chatPane.setText(chatHistoryHtml.toString() + "</body></html>");
        chatPane.setCaretPosition(chatPane.getDocument().getLength());
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    private String formatMarkdownToHtml(String text) {
        if (text == null) return "";
        String html = escapeHtml(text);
        // Simple Markdown bold to HTML bold conversion
        html = html.replaceAll("\\*\\*(.*?)\\*\\*", "<b>$1</b>");
        html = html.replaceAll("\\*(.*?)\\*", "<i>$1</i>");
        html = html.replaceAll("• ", "<br>&bull; ");
        return html;
    }
}
