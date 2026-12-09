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
        root.setBackground(Theme.COLOR_BG);

        JLabel heading = new JLabel("Webcam Capture for Verification", SwingConstants.CENTER);
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.COLOR_TEXT_PRIMARY);
        root.add(heading, BorderLayout.NORTH);

        JPanel previewPanel = new JPanel(new BorderLayout());
        previewPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.COLOR_BORDER, 1),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        previewPanel.setBackground(Theme.COLOR_SURFACE);

        previewLabel = new JLabel("Starting camera...", SwingConstants.CENTER);
        previewLabel.setPreferredSize(new Dimension(640, 420));
        previewLabel.setOpaque(true);
        previewLabel.setBackground(new Color(20, 20, 20));
        previewLabel.setForeground(Color.WHITE);
        previewPanel.add(previewLabel, BorderLayout.CENTER);

        root.add(previewPanel, BorderLayout.CENTER);

        JPanel infoPanel = new JPanel(new GridLayout(2, 1, 6, 6));
        infoPanel.setOpaque(false);
        JLabel instructions = new JLabel("Center your face in the preview frame and click Capture when ready.");
        instructions.setFont(Theme.FONT_BODY);
        instructions.setForeground(Theme.COLOR_TEXT_SECONDARY);
        statusLabel = new JLabel("Initializing camera...", SwingConstants.LEFT);
        statusLabel.setFont(Theme.FONT_BODY_BOLD);
        statusLabel.setForeground(Theme.COLOR_TEXT_PRIMARY);
        infoPanel.add(instructions);
        infoPanel.add(statusLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 10));
        actions.setOpaque(false);
        captureButton = new JButton("Capture Photo");
        captureButton.setPreferredSize(new Dimension(150, 38));
        Theme.stylePrimaryButton(captureButton);
        captureButton.addActionListener(e -> capturePhoto());

        cancelButton = new JButton("Cancel");
        cancelButton.setPreferredSize(new Dimension(120, 38));
        Theme.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(e -> cancel());

        actions.add(captureButton);
        actions.add(cancelButton);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setOpaque(false);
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
                    statusLabel.setForeground(Theme.COLOR_SUCCESS);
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
        statusLabel.setText("Warming up camera — please hold still...");
        statusLabel.setForeground(new Color(204, 120, 0));

        new Thread(() -> {
            try {
                // ── Warm-up: drain first 15 frames so macOS camera stabilises ──────────
                SwingUtilities.invokeLater(() -> statusLabel.setText("Warming up camera (please wait)..."));
                for (int w = 0; w < 15; w++) {
                    webcamSession.grabFrame();
                    Thread.sleep(80);
                }

                SwingUtilities.invokeLater(() -> statusLabel.setText("Capturing best frame — stay still..."));
                BufferedImage liveImage = captureSingleLiveFrame();

                if (liveImage == null) {
                    throw new IllegalStateException(
                        "No usable webcam frame captured. Make sure your face is visible and well-lit.");
                }

                // ── Quick brightness check — reject black frames ──────────────────────
                if (isFrameTooBlack(liveImage)) {
                    throw new IllegalStateException(
                        "Camera returned a dark/blank frame. Try again in better lighting.");
                }

                capturedImage = liveImage;
                captured = true;

                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Live image captured successfully.");
                    statusLabel.setForeground(Theme.COLOR_SUCCESS);
                    running.set(false);
                    dispose();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Capture failed — " + ex.getMessage());
                    statusLabel.setForeground(Color.RED);
                    captureButton.setEnabled(true);
                    captureInProgress.set(false);
                    JOptionPane.showMessageDialog(
                        WebcamCaptureDialog.this,
                        "Unable to capture live image:\n" + ex.getMessage()
                            + "\n\nMake sure:\n• Your face is centred & well-lit\n• Camera is not used by another app",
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

        // Try up to 20 frames with 100 ms gap — gives macOS camera time to expose properly
        for (int i = 0; i < 20; i++) {
            BufferedImage frame = webcamSession.grabFrame();
            if (frame == null) {
                try { Thread.sleep(100); } catch (InterruptedException ignored) {}
                continue;
            }

            // Skip dark/black frames from camera warm-up
            if (isFrameTooBlack(frame)) {
                try { Thread.sleep(100); } catch (InterruptedException ignored) {}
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

            // If face is directly detected, return immediately
            if (FaceVerificationService.detectFaceBounds(frame) != null) {
                System.out.println("DEBUG: Face detected in live frame at attempt " + i);
                return frame;
            }

            try { Thread.sleep(100); } catch (InterruptedException ignored) {}
        }

        return best; // Return best quality frame even if face wasn't explicitly detected
    }

    /**
     * Returns true if the frame is too dark / essentially a black frame
     * (average pixel brightness below threshold — happens during camera warm-up on macOS).
     */
    private boolean isFrameTooBlack(BufferedImage frame) {
        if (frame == null) return true;
        int w = frame.getWidth();
        int h = frame.getHeight();
        // Sample every 8th pixel for speed
        long total = 0;
        int count = 0;
        for (int y = 0; y < h; y += 8) {
            for (int x = 0; x < w; x += 8) {
                int rgb = frame.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                total += (r + g + b) / 3;
                count++;
            }
        }
        double avgBrightness = count > 0 ? (double) total / count : 0;
        System.out.println("DEBUG: Frame avg brightness = " + String.format("%.1f", avgBrightness));
        return avgBrightness < 15.0; // Threshold: near-black frames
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
