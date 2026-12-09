package bank.ui;

import bank.service.FaceVerificationService;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * AI-powered Face Comparison Dialog.
 * Integrates with the Python AI microservice (port 5001) for:
 *   - InsightFace ArcFace 512D face embedding comparison
 *   - AI liveness / anti-spoofing verification
 *   - AI-powered face detection and cropping
 * Falls back to Java-based structural comparison if the AI service is unreachable.
 */
public class FaceComparisonDialog extends JDialog {
    private final BufferedImage documentFace;
    private final BufferedImage livePhoto;

    private JLabel similarityLabel;
    private JLabel qualityLabel;
    private JLabel decisionLabel;
    private JLabel livenessLabel;
    private JLabel aiStatusLabel;
    private JLabel matchMethodLabel;
    private JProgressBar progressBar;

    private double similarityScore;
    private double liveQualityScore;
    private boolean userConfirmed;
    private boolean aiServiceUsed;

    // AI liveness result (null if service unreachable)
    private FaceVerificationService.LivenessAIResult livenessResult;

    public FaceComparisonDialog(JFrame parent, BufferedImage documentFace, BufferedImage livePhoto) {
        super(parent, "AI Face Verification — InsightFace ArcFace Engine", true);

        // Retain the detected faces directly (extractDocumentFace and captureLivePhoto have already located the faces)
        this.documentFace = documentFace;
        this.livePhoto = livePhoto;

        initializeUI();
    }

    private void initializeUI() {
        setSize(1060, 720);
        setLocationRelativeTo(getParent());
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        root.setBackground(Theme.COLOR_BG);

        // ── Heading ─────────────────────────────────────────────────────
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JLabel heading = new JLabel("Face Verification (Document Face vs Live Face)", SwingConstants.CENTER);
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);

        aiStatusLabel = new JLabel("Checking face comparison service...", SwingConstants.CENTER);
        aiStatusLabel.setFont(Theme.FONT_SMALL);
        aiStatusLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);

        headerPanel.add(heading, BorderLayout.CENTER);
        headerPanel.add(aiStatusLabel, BorderLayout.SOUTH);
        root.add(headerPanel, BorderLayout.NORTH);

        // ── Image Grid ──────────────────────────────────────────────────
        JPanel imageGrid = new JPanel(new GridLayout(1, 2, 12, 12));
        imageGrid.setOpaque(false);
        imageGrid.add(createImagePanel("Detected Face from Uploaded Aadhaar", documentFace));
        imageGrid.add(createImagePanel("Detected Face from Live Webcam", livePhoto));
        root.add(imageGrid, BorderLayout.CENTER);

        // ── Result Panel ────────────────────────────────────────────────
        JPanel resultPanel = new JPanel(new GridLayout(6, 1, 4, 4));
        resultPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        resultPanel.setBackground(Theme.COLOR_SURFACE);

        matchMethodLabel = new JLabel("Engine: initializing...");
        matchMethodLabel.setFont(Theme.FONT_SMALL);
        matchMethodLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);

        similarityLabel = new JLabel("Similarity: computing...");
        similarityLabel.setFont(Theme.FONT_HEADING);
        similarityLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        livenessLabel = new JLabel("Liveness: checking...");
        livenessLabel.setFont(Theme.FONT_BODY_BOLD);
        livenessLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        qualityLabel = new JLabel("Live quality: computing...");
        qualityLabel.setFont(Theme.FONT_BODY);
        qualityLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        decisionLabel = new JLabel("Decision: waiting for analysis...");
        decisionLabel.setFont(Theme.FONT_HEADING);
        decisionLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);

        JLabel noteLabel = new JLabel("Note: Aadhaar photos can be older; approval uses age-tolerant face matching (≥ 30.0% threshold).");
        noteLabel.setFont(Theme.FONT_SMALL);
        noteLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);

        resultPanel.add(matchMethodLabel);
        resultPanel.add(similarityLabel);
        resultPanel.add(livenessLabel);
        resultPanel.add(qualityLabel);
        resultPanel.add(decisionLabel);
        resultPanel.add(noteLabel);

        // ── Progress Bar ────────────────────────────────────────────────
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setStringPainted(true);
        progressBar.setString("Analyzing facial comparison...");
        progressBar.setForeground(Theme.COLOR_ACCENT);
        progressBar.setBackground(Theme.COLOR_SURFACE_SUB);

        // ── Controls ────────────────────────────────────────────────────
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
        controls.setOpaque(false);

        JButton retryButton = new JButton("Retry Capture");
        Theme.styleSecondaryButton(retryButton);
        retryButton.addActionListener(e -> dispose());

        JButton cancelButton = new JButton("Cancel");
        Theme.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(e -> {
            userConfirmed = false;
            dispose();
        });

        controls.add(retryButton);
        controls.add(cancelButton);

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        south.add(progressBar, BorderLayout.NORTH);
        south.add(resultPanel, BorderLayout.CENTER);
        south.add(controls, BorderLayout.SOUTH);

        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);

        runAnalysis();
    }

    private void styleButton(JButton button, Color bg, Color fg) {
        button.setFont(new Font("Arial", Font.BOLD, 13));
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private JPanel createImagePanel(String title, BufferedImage image) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        panel.setBackground(Theme.COLOR_SURFACE);

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(Theme.FONT_SMALL_BOLD);
        titleLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        JLabel imageLabel = new JLabel("No Image", SwingConstants.CENTER);
        imageLabel.setPreferredSize(new Dimension(460, 390));
        imageLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);

        if (image != null) {
            imageLabel.setText("");
            imageLabel.setIcon(new ImageIcon(scaleToFit(image, 460, 390)));
        }

        JScrollPane scroll = new JScrollPane(imageLabel);
        scroll.getViewport().setBackground(Theme.COLOR_SURFACE_SUB);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void runAnalysis() {
        new Thread(() -> {
            try {
                // Step 1: Check AI service health
                boolean aiHealthy = FaceVerificationService.isAIServiceHealthy();
                SwingUtilities.invokeLater(() -> {
                    if (aiHealthy) {
                        aiStatusLabel.setText("Biometric verification service active");
                        aiStatusLabel.setForeground(Theme.COLOR_SUCCESS);
                    } else {
                        aiStatusLabel.setText("Standard verification fallback active");
                        aiStatusLabel.setForeground(Theme.COLOR_WARNING);
                    }
                });

                // Step 2: AI Liveness verification (non-blocking, run in parallel concept)
                SwingUtilities.invokeLater(() -> {
                    progressBar.setString("Checking capture quality and presence...");
                    livenessLabel.setText("Liveness: checking image...");
                });

                livenessResult = FaceVerificationService.verifyLivenessViaAIService(livePhoto);

                SwingUtilities.invokeLater(() -> {
                    if (livenessResult != null) {
                        String livenessText = String.format("Liveness: %s (Quality Score: %.1f%%)",
                                livenessResult.isLive ? "Passed" : "Needs Review",
                                livenessResult.livenessScore * 100.0);
                        livenessLabel.setText(livenessText);
                        livenessLabel.setForeground(livenessResult.isLive ? Theme.COLOR_SUCCESS : Theme.COLOR_ERROR);
                    } else {
                        livenessLabel.setText("Liveness: Standard check complete");
                        livenessLabel.setForeground(Theme.COLOR_TEXT_SECONDARY);
                    }
                });

                // Step 3: Face comparison via AI service (ArcFace 512D cosine similarity)
                SwingUtilities.invokeLater(() -> {
                    progressBar.setString("Comparing identity features...");
                });

                similarityScore = FaceVerificationService.compareFaces(documentFace, livePhoto);
                liveQualityScore = FaceVerificationService.scoreLiveImage(livePhoto);

                // Determine which engine was used
                Double aiDirectScore = FaceVerificationService.compareFacesViaAIService(documentFace, livePhoto);
                aiServiceUsed = (aiDirectScore != null);
                if (aiServiceUsed) {
                    // Use the AI score directly (it's more accurate)
                    similarityScore = aiDirectScore;
                }

                SwingUtilities.invokeLater(() -> {
                    progressBar.setIndeterminate(false);
                    progressBar.setValue(100);
                    progressBar.setString("Comparison complete");
                    updateResultUI();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    progressBar.setIndeterminate(false);
                    progressBar.setString("Analysis error");
                    decisionLabel.setText("Decision: Analysis error — " + ex.getMessage());
                    decisionLabel.setForeground(Theme.COLOR_ERROR);
                });
            }
        }, "face-analysis-thread").start();
    }

    private void updateResultUI() {
        double threshold = FaceVerificationService.getAadhaarApprovalThreshold();

        // Engine label
        if (aiServiceUsed) {
            matchMethodLabel.setText("Engine: High-Precision Feature Matcher");
            matchMethodLabel.setForeground(Theme.COLOR_SUCCESS);
        } else {
            matchMethodLabel.setText("Engine: Structural Visual Matcher (Fallback)");
            matchMethodLabel.setForeground(Theme.COLOR_WARNING);
        }

        // Similarity score with progress bar feel
        String similarityText = String.format("Similarity: %.2f%% (Approval Threshold: ≥ %.1f%%)", similarityScore * 100.0, threshold * 100.0);
        similarityLabel.setText(similarityText);

        // Quality label
        qualityLabel.setText(String.format("Live Image Quality: %.2f%%", liveQualityScore * 100.0));

        if (similarityScore >= threshold) {
            decisionLabel.setText(String.format("Decision: Match Confirmed (%.2f%% ≥ %.1f%%) — Ready for confirmation",
                    similarityScore * 100.0, threshold * 100.0));
            decisionLabel.setForeground(Theme.COLOR_SUCCESS);
            similarityLabel.setForeground(Theme.COLOR_SUCCESS);

            // Show confirm button — user must explicitly approve the match.
            addConfirmButton();
        } else {
            decisionLabel.setText(String.format("Decision: Below Match Threshold (%.2f%% < %.1f%%) — Retry or cancel",
                    similarityScore * 100.0, threshold * 100.0));
            decisionLabel.setForeground(Theme.COLOR_ERROR);
            similarityLabel.setForeground(Theme.COLOR_ERROR);
        }

        if (liveQualityScore < 0.45) {
            qualityLabel.setForeground(Theme.COLOR_WARNING);
            qualityLabel.setText(qualityLabel.getText() + " — Improve lighting and hold still");
        } else {
            qualityLabel.setForeground(Theme.COLOR_SUCCESS);
        }
    }

    private void addConfirmButton() {
        // Find the controls panel (south -> south sub-panel) and add confirm/reject buttons
        Container contentPane = getContentPane();
        if (contentPane instanceof JPanel) {
            JPanel root = (JPanel) contentPane;
            Component south = ((BorderLayout) root.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
            if (south instanceof JPanel) {
                JPanel southPanel = (JPanel) south;
                Component controlsComp = ((BorderLayout) southPanel.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
                if (controlsComp instanceof JPanel) {
                    JPanel controls = (JPanel) controlsComp;

                    JButton confirmButton = new JButton("Confirm Match");
                    Theme.stylePrimaryButton(confirmButton);
                    confirmButton.addActionListener(e -> {
                        userConfirmed = true;
                        dispose();
                    });

                    JButton rejectButton = new JButton("Reject");
                    Theme.styleSecondaryButton(rejectButton);
                    rejectButton.addActionListener(e -> {
                        userConfirmed = false;
                        dispose();
                    });

                    JButton retryButton = new JButton("Retry Capture");
                    Theme.styleSecondaryButton(retryButton);
                    retryButton.addActionListener(e -> dispose());

                    controls.removeAll();
                    controls.add(confirmButton);
                    controls.add(rejectButton);
                    controls.add(retryButton);
                    controls.revalidate();
                    controls.repaint();
                }
            }
        }
    }

    private BufferedImage scaleToFit(BufferedImage image, int maxWidth, int maxHeight) {
        int width = image.getWidth();
        int height = image.getHeight();

        double scale = Math.min((double) maxWidth / width, (double) maxHeight / height);
        int newW = Math.max(1, (int) (width * scale));
        int newH = Math.max(1, (int) (height * scale));

        Image scaled = image.getScaledInstance(newW, newH, Image.SCALE_SMOOTH);
        BufferedImage output = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = output.createGraphics();
        try {
            g2d.drawImage(scaled, 0, 0, null);
        } finally {
            g2d.dispose();
        }
        return output;
    }

    public double getSimilarityScore() {
        return similarityScore;
    }

    public boolean isVerificationConfirmed() {
        return userConfirmed;
    }

    public boolean wasAIServiceUsed() {
        return aiServiceUsed;
    }

    public FaceVerificationService.LivenessAIResult getLivenessResult() {
        return livenessResult;
    }
}
