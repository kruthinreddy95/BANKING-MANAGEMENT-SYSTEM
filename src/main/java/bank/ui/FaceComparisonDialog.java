package bank.ui;

import bank.service.FaceVerificationService;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public class FaceComparisonDialog extends JDialog {
    private final BufferedImage documentFace;
    private final BufferedImage livePhoto;

    private JLabel similarityLabel;
    private JLabel qualityLabel;
    private JLabel decisionLabel;

    private double similarityScore;
    private double liveQualityScore;
    private boolean userConfirmed;

    public FaceComparisonDialog(JFrame parent, BufferedImage documentFace, BufferedImage livePhoto) {
        super(parent, "AI Face Comparison", true);
        this.documentFace = FaceVerificationService.zoomDocumentFace(documentFace);
        this.livePhoto = FaceVerificationService.zoomLiveFace(livePhoto);
        initializeUI();
    }

    private void initializeUI() {
        setSize(980, 620);
        setLocationRelativeTo(getParent());
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel heading = new JLabel("AI Face Verification (Document Face vs Live Face)", SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 18));
        root.add(heading, BorderLayout.NORTH);

        JPanel imageGrid = new JPanel(new GridLayout(1, 2, 12, 12));
        imageGrid.add(createImagePanel("Detected Face from Uploaded Aadhaar", documentFace));
        imageGrid.add(createImagePanel("Detected Face from Live Webcam", livePhoto));
        root.add(imageGrid, BorderLayout.CENTER);

        JPanel resultPanel = new JPanel(new GridLayout(4, 1, 6, 6));
        resultPanel.setBorder(BorderFactory.createTitledBorder("AI Result"));

        similarityLabel = new JLabel("Similarity: computing...");
        similarityLabel.setFont(new Font("Arial", Font.BOLD, 14));

        qualityLabel = new JLabel("Live quality: computing...");
        qualityLabel.setFont(new Font("Arial", Font.PLAIN, 13));

        decisionLabel = new JLabel("Decision: waiting for analysis...");
        decisionLabel.setFont(new Font("Arial", Font.BOLD, 13));

        JLabel noteLabel = new JLabel("Note: Aadhaar photos can be older; approval uses age-tolerant face matching.");
        noteLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        resultPanel.add(similarityLabel);
        resultPanel.add(qualityLabel);
        resultPanel.add(decisionLabel);
        resultPanel.add(noteLabel);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));

        JButton retryButton = new JButton("Retry Capture");
        retryButton.addActionListener(e -> dispose());

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> {
            userConfirmed = false;
            dispose();
        });

        controls.add(retryButton);
        controls.add(cancelButton);

        JPanel south = new JPanel(new BorderLayout());
        south.add(resultPanel, BorderLayout.CENTER);
        south.add(controls, BorderLayout.SOUTH);

        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);

        runAnalysis();
    }

    private JPanel createImagePanel(String title, BufferedImage image) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));

        JLabel imageLabel = new JLabel("No Image", SwingConstants.CENTER);
        imageLabel.setPreferredSize(new Dimension(430, 390));

        if (image != null) {
            imageLabel.setText("");
            imageLabel.setIcon(new ImageIcon(scaleToFit(image, 430, 390)));
        }

        panel.add(new JScrollPane(imageLabel), BorderLayout.CENTER);
        return panel;
    }

    private void runAnalysis() {
        new Thread(() -> {
            try {
                similarityScore = FaceVerificationService.compareFaces(documentFace, livePhoto);
                liveQualityScore = FaceVerificationService.scoreLiveImage(livePhoto);
                SwingUtilities.invokeLater(this::updateResultUI);
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    decisionLabel.setText("Decision: analysis error - " + ex.getMessage());
                    decisionLabel.setForeground(Color.RED);
                });
            }
        }, "face-analysis-thread").start();
    }

    private void updateResultUI() {
        double threshold = FaceVerificationService.getAadhaarApprovalThreshold();

        similarityLabel.setText(String.format("Similarity: %.2f%%", similarityScore * 100.0));
        qualityLabel.setText(String.format("Live quality: %.2f%%", liveQualityScore * 100.0));

        if (similarityScore >= threshold) {
            decisionLabel.setText(String.format("Decision: MATCH (>= %.0f%% threshold) — Please confirm", threshold * 100.0));
            decisionLabel.setForeground(new Color(0, 130, 0));
            similarityLabel.setForeground(new Color(0, 130, 0));

            // Show confirm button — user must explicitly approve the match.
            addConfirmButton();
        } else {
            decisionLabel.setText(String.format("Decision: NO MATCH (< %.0f%% threshold) — Retry or cancel", threshold * 100.0));
            decisionLabel.setForeground(Color.RED);
            similarityLabel.setForeground(Color.RED);
        }

        if (liveQualityScore < 0.45) {
            qualityLabel.setForeground(new Color(200, 80, 0));
            qualityLabel.setText(qualityLabel.getText() + " - Improve lighting and hold still");
        } else {
            qualityLabel.setForeground(new Color(0, 130, 0));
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

                    JButton confirmButton = new JButton("✓ Confirm — Same Person");
                    confirmButton.setFont(new Font("Arial", Font.BOLD, 13));
                    confirmButton.setForeground(new Color(0, 130, 0));
                    confirmButton.addActionListener(e -> {
                        userConfirmed = true;
                        dispose();
                    });

                    JButton rejectButton = new JButton("✗ Reject — Different Person");
                    rejectButton.setFont(new Font("Arial", Font.BOLD, 13));
                    rejectButton.setForeground(Color.RED);
                    rejectButton.addActionListener(e -> {
                        userConfirmed = false;
                        dispose();
                    });

                    controls.removeAll();
                    controls.add(confirmButton);
                    controls.add(rejectButton);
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
}
