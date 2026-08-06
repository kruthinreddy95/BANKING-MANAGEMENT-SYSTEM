package bank.ui;

import bank.service.FaceVerificationService;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicBoolean;

public class WebcamCaptureDialog extends JDialog {
    private JLabel previewLabel;
    private JLabel statusLabel;
    private JButton captureButton;
    private JButton cancelButton;

    private BufferedImage capturedImage;
    private boolean captured;

    private FaceVerificationService.WebcamSession webcamSession;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean captureInProgress = new AtomicBoolean(false);

    public WebcamCaptureDialog(JFrame parent) {
        super(parent, "Live Webcam Capture", true);
        initializeUI();
    }

    private void initializeUI() {
        setSize(760, 620);
        setLocationRelativeTo(getParent());
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel heading = new JLabel("Live Face Capture for Aadhaar Verification", SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 17));
        root.add(heading, BorderLayout.NORTH);

        JPanel previewPanel = new JPanel(new BorderLayout());
        previewPanel.setBorder(BorderFactory.createTitledBorder(new LineBorder(Color.GRAY, 1), "Camera Preview"));

        previewLabel = new JLabel("Starting camera...", SwingConstants.CENTER);
        previewLabel.setPreferredSize(new Dimension(640, 420));
        previewLabel.setOpaque(true);
        previewLabel.setBackground(Color.BLACK);
        previewLabel.setForeground(Color.WHITE);
        previewPanel.add(previewLabel, BorderLayout.CENTER);

        root.add(previewPanel, BorderLayout.CENTER);

        JPanel infoPanel = new JPanel(new GridLayout(2, 1, 6, 6));
        JLabel instructions = new JLabel("Center your face and click Capture once when ready.");
        instructions.setFont(new Font("Arial", Font.PLAIN, 12));
        statusLabel = new JLabel("Initializing webcam...", SwingConstants.LEFT);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 12));
        statusLabel.setForeground(new Color(0, 102, 204));
        infoPanel.add(instructions);
        infoPanel.add(statusLabel);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 10));
        captureButton = new JButton("Capture");
        captureButton.setPreferredSize(new Dimension(140, 38));
        captureButton.setFont(new Font("Arial", Font.BOLD, 14));
        captureButton.addActionListener(e -> capturePhoto());

        cancelButton = new JButton("Cancel");
        cancelButton.setPreferredSize(new Dimension(120, 38));
        cancelButton.addActionListener(e -> cancel());

        actions.add(captureButton);
        actions.add(cancelButton);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.add(infoPanel, BorderLayout.CENTER);
        southPanel.add(actions, BorderLayout.SOUTH);
        root.add(southPanel, BorderLayout.SOUTH);

        setContentPane(root);
        startPreviewLoop();
    }

    private void startPreviewLoop() {
        running.set(true);

        Thread previewThread = new Thread(() -> {
            try {
                webcamSession = FaceVerificationService.openWebcamSession();
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Camera ready. Align your face and click Capture.");
                    statusLabel.setForeground(new Color(0, 130, 0));
                });

                while (running.get()) {
                    BufferedImage frame = webcamSession.grabFrame();
                    if (frame != null) {
                        BufferedImage scaled = scaleImage(frame, 640, 420);
                        SwingUtilities.invokeLater(() -> {
                            previewLabel.setText("");
                            previewLabel.setIcon(new ImageIcon(scaled));
                        });
                    }
                    Thread.sleep(70);
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Webcam error: " + ex.getMessage());
                    statusLabel.setForeground(Color.RED);
                    captureButton.setEnabled(false);
                });
            } finally {
                closeSession();
            }
        }, "webcam-preview-thread");

        previewThread.setDaemon(true);
        previewThread.start();
    }

    private void capturePhoto() {
        if (captureInProgress.getAndSet(true)) {
            return;
        }

        captureButton.setEnabled(false);
        statusLabel.setText("Capturing a single live image...");
        statusLabel.setForeground(new Color(204, 120, 0));

        new Thread(() -> {
            try {
                BufferedImage liveImage = captureSingleLiveFrame();
                if (liveImage == null) {
                    throw new IllegalStateException("No usable webcam frame was captured.");
                }

                capturedImage = liveImage;
                captured = true;

                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Live image captured.");
                    statusLabel.setForeground(new Color(0, 130, 0));
                    running.set(false);
                    dispose();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Capture failed. Please retry.");
                    statusLabel.setForeground(Color.RED);
                    captureButton.setEnabled(true);
                    captureInProgress.set(false);
                    JOptionPane.showMessageDialog(
                        WebcamCaptureDialog.this,
                        "Unable to capture live image: " + ex.getMessage(),
                        "Capture Error",
                        JOptionPane.ERROR_MESSAGE
                    );
                });
            }
        }, "webcam-capture-thread").start();
    }

    private BufferedImage captureSingleLiveFrame() {
        BufferedImage best = null;
        double bestScore = -1.0;

        for (int i = 0; i < 6; i++) {
            BufferedImage frame = webcamSession.grabFrame();
            if (frame == null) {
                continue;
            }

            BufferedImage scaled = scaleImage(frame, 640, 420);
            SwingUtilities.invokeLater(() -> {
                previewLabel.setText("");
                previewLabel.setIcon(new ImageIcon(scaled));
            });

            double score = FaceVerificationService.scoreLiveImage(frame);
            if (score > bestScore) {
                bestScore = score;
                best = frame;
            }

            if (FaceVerificationService.detectFaceBounds(frame) != null) {
                return frame;
            }
        }

        return best;
    }

    private void cancel() {
        captured = false;
        capturedImage = null;
        running.set(false);
        dispose();
    }

    @Override
    public void dispose() {
        running.set(false);
        closeSession();
        super.dispose();
    }

    private void closeSession() {
        if (webcamSession != null) {
            try {
                webcamSession.close();
            } catch (Exception ignored) {
                // Ignore close errors.
            }
            webcamSession = null;
        }
    }

    private BufferedImage scaleImage(BufferedImage image, int maxWidth, int maxHeight) {
        int origWidth = image.getWidth();
        int origHeight = image.getHeight();

        double scale = Math.min((double) maxWidth / origWidth, (double) maxHeight / origHeight);
        int newWidth = Math.max(1, (int) (origWidth * scale));
        int newHeight = Math.max(1, (int) (origHeight * scale));

        Image scaled = image.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH);
        BufferedImage result = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = result.createGraphics();
        try {
            g2d.drawImage(scaled, 0, 0, null);
        } finally {
            g2d.dispose();
        }
        return result;
    }

    public BufferedImage getCapturedImage() {
        return capturedImage;
    }

    public boolean isCaptured() {
        return captured;
    }
}
