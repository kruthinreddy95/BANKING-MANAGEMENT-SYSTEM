package bank.service;

import com.github.sarxos.webcam.Webcam;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.Rect;
import org.bytedeco.opencv.opencv_core.RectVector;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_objdetect.CascadeClassifier;

import javax.imageio.ImageIO;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ColorConvertOp;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static org.bytedeco.opencv.global.opencv_core.CV_8UC1;
import static org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2GRAY;
import static org.bytedeco.opencv.global.opencv_imgproc.cvtColor;
import static org.bytedeco.opencv.global.opencv_imgproc.equalizeHist;

public class FaceVerificationService {

    public static final double AADHAAR_APPROVAL_THRESHOLD = 0.62;

    private static final int DEFAULT_CAM_WIDTH = 640;
    private static final int DEFAULT_CAM_HEIGHT = 480;
    private static final int MODEL_SIZE = 192;

    private static volatile String cascadeFilePath;

    public static BufferedImage extractDocumentFace(File documentFile) throws IOException {
        if (documentFile == null || !documentFile.exists()) {
            throw new IllegalArgumentException("Document file not found.");
        }

        String lower = documentFile.getName().toLowerCase(Locale.ROOT);

        // For PDFs (like Aadhaar), try each page at multiple DPIs for best face detection.
        if (lower.endsWith(".pdf")) {
            try (PDDocument pdfDoc = PDDocument.load(documentFile)) {
                PDFRenderer renderer = new PDFRenderer(pdfDoc);
                int numPages = pdfDoc.getNumberOfPages();
                int[] dpis = {300, 220, 150};

                for (int page = 0; page < numPages; page++) {
                    for (int dpi : dpis) {
                        try {
                            BufferedImage rendered = renderer.renderImageWithDPI(page, dpi);
                            System.out.println("DEBUG: Trying face detection on page " + (page + 1) + " at " + dpi + " DPI (" + rendered.getWidth() + "x" + rendered.getHeight() + ")");
                            BufferedImage detected = detectAndCropFace(rendered);
                            if (detected != null) {
                                System.out.println("DEBUG: Face detected on page " + (page + 1) + " at " + dpi + " DPI!");
                                return detected;
                            }
                        } catch (Exception e) {
                            System.out.println("DEBUG: Failed to render page " + (page + 1) + " at " + dpi + " DPI: " + e.getMessage());
                        }
                    }
                }

                // Fallback: crop likely portrait region from first page at 300 DPI.
                System.out.println("DEBUG: Face detector failed on all pages. Using Aadhaar layout fallback crop.");
                BufferedImage fallback = renderer.renderImageWithDPI(0, 300);
                return cropLikelyAadhaarPortrait(fallback);
            }
        }

        // For image files (JPG, PNG, etc.)
        BufferedImage source = ImageIO.read(documentFile);
        if (source == null) {
            throw new IOException("Unsupported document format for face extraction.");
        }

        BufferedImage detected = detectAndCropFace(source);
        if (detected != null) {
            return detected;
        }

        // Fallback for Aadhaar-like layouts if detector misses the face.
        return cropLikelyAadhaarPortrait(source);
    }

    public static BufferedImage captureLivePhoto() {
        try (WebcamSession session = openWebcamSession()) {
            return captureBestLivePhoto(session, 12, 80L);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to capture webcam photo. Check camera permissions and close other camera apps.", ex);
        }
    }

    public static void ensureCameraAccess() {
        BufferedImage frame = captureLivePhoto();
        if (frame == null) {
            throw new IllegalStateException("Camera opened but no frame was captured.");
        }
    }

    public static WebcamSession openWebcamSession() {
        return new WebcamSession(DEFAULT_CAM_WIDTH, DEFAULT_CAM_HEIGHT);
    }

    public static BufferedImage captureBestLivePhoto(WebcamSession session, int sampleFrames, long delayMs) {
        if (session == null) {
            throw new IllegalArgumentException("Webcam session is required.");
        }

        BufferedImage best = null;
        double bestScore = -1.0;

        int attempts = Math.max(1, sampleFrames);
        for (int i = 0; i < attempts; i++) {
            BufferedImage frame = session.grabFrame();
            if (frame == null) {
                continue;
            }

            double quality = scoreLiveImage(frame);
            if (quality > bestScore) {
                bestScore = quality;
                best = frame;
            }

            if (delayMs > 0 && i < attempts - 1) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        if (best == null) {
            throw new IllegalStateException("Could not capture usable webcam image.");
        }
        return best;
    }

    public static double compareFaces(BufferedImage documentFace, BufferedImage livePhoto) {
        if (documentFace == null || livePhoto == null) {
            throw new IllegalArgumentException("Both document and live images are required.");
        }

        BufferedImage docFace = zoomDocumentFace(documentFace);
        BufferedImage liveFace = zoomLiveFace(livePhoto);

        BufferedImage docGray = preprocess(docFace, MODEL_SIZE, MODEL_SIZE);
        BufferedImage liveGray = preprocess(liveFace, MODEL_SIZE, MODEL_SIZE);

        double structureScore = normalizedCrossCorrelation(docGray, liveGray);
        double edgeScore = edgeSimilarity(docGray, liveGray);
        double histogramScore = histogramIntersectionScore(docGray, liveGray);
        double regionScore = regionBasedStructuralScore(docGray, liveGray, 4, 4);

        // Blend with significant weight on regional grid comparison to catch local
        // facial feature mismatches (eyes, nose, mouth) that global metrics miss.
        double fused = (0.30 * structureScore) + (0.20 * edgeScore)
                     + (0.15 * histogramScore) + (0.35 * regionScore);

        double docQuality = scoreImageQuality(docFace);
        double liveQuality = scoreLiveImage(livePhoto);

        // Only compensate for old photos when ALL metrics show strong alignment.
        double oldPhotoCompensation = 0.0;
        if (structureScore >= 0.72 && edgeScore >= 0.65 && regionScore >= 0.65 && histogramScore < 0.55) {
            oldPhotoCompensation = 0.03;
        }

        // Quality guardrail.
        double qualityPenalty = 0.08 * (1.0 - clamp01(Math.min(docQuality, liveQuality)));

        // Apply a penalty when regional and global scores disagree significantly,
        // which is a strong signal that the faces are different people.
        double disagreementPenalty = 0.0;
        if (Math.abs(structureScore - regionScore) > 0.15) {
            disagreementPenalty = 0.05;
        }

        return clamp01(fused + oldPhotoCompensation - qualityPenalty - disagreementPenalty);
    }

    public static LivenessResult verifyLivenessByPosition(
            BufferedImage centerFrame,
            BufferedImage rightFrame,
            BufferedImage leftFrame) {
        if (centerFrame == null || rightFrame == null || leftFrame == null) {
            return LivenessResult.fail("Missing challenge frames.");
        }

        java.awt.Rectangle center = detectFaceBounds(centerFrame);
        java.awt.Rectangle right = detectFaceBounds(rightFrame);
        java.awt.Rectangle left = detectFaceBounds(leftFrame);

        if (center == null || right == null || left == null) {
            return LivenessResult.fail("Face not detected in one of challenge steps.");
        }

        double centerX = center.getCenterX();
        double rightX = right.getCenterX();
        double leftX = left.getCenterX();

        double frameWidth = Math.max(1.0, centerFrame.getWidth());
        double shiftRight = (rightX - centerX) / frameWidth;
        double shiftLeft = (leftX - centerX) / frameWidth;

        boolean movedRight = Math.abs(shiftRight) >= 0.10;
        boolean movedLeft = Math.abs(shiftLeft) >= 0.10;
        boolean oppositeDirection = (shiftRight * shiftLeft) < -0.005;

        double centerArea = Math.max(1.0, center.getWidth() * center.getHeight());
        double rightAreaRatio = (right.getWidth() * right.getHeight()) / centerArea;
        double leftAreaRatio = (left.getWidth() * left.getHeight()) / centerArea;
        boolean stableScale = rightAreaRatio >= 0.65 && rightAreaRatio <= 1.45
                && leftAreaRatio >= 0.65 && leftAreaRatio <= 1.45;

        double quality = scoreLiveImage(centerFrame);
        boolean qualityOk = quality >= 0.55;

        if (!movedRight || !movedLeft || !oppositeDirection) {
            return LivenessResult.fail("Please move face to right and left sides clearly during challenge.");
        }
        if (!stableScale) {
            return LivenessResult.fail("Keep a stable distance from camera during challenge.");
        }
        if (!qualityOk) {
            return LivenessResult.fail("Improve lighting and hold camera steady.");
        }

        return LivenessResult.pass();
    }

    public static double scoreLiveImage(BufferedImage livePhoto) {
        if (livePhoto == null) {
            return 0.0;
        }

        BufferedImage face = zoomLiveFace(livePhoto);
        BufferedImage work = preprocess(face, 160, 160);

        double sharpness = computeSharpnessScore(work);
        double brightness = computeBrightnessScore(work);
        double contrast = computeContrastScore(work);
        double facePresenceBonus = detectAndCropFace(livePhoto) != null ? 1.0 : 0.65;

        return clamp01((0.42 * sharpness) + (0.23 * brightness) + (0.22 * contrast) + (0.13 * facePresenceBonus));
    }

    public static double getAadhaarApprovalThreshold() {
        return AADHAAR_APPROVAL_THRESHOLD;
    }

    public static BufferedImage zoomDocumentFace(BufferedImage source) {
        if (source == null) {
            return null;
        }
        BufferedImage detected = detectAndCropFace(source);
        return detected != null ? detected : cropLikelyAadhaarPortrait(source);
    }

    public static BufferedImage zoomLiveFace(BufferedImage source) {
        if (source == null) {
            return null;
        }
        BufferedImage detected = detectAndCropFace(source);
        return detected != null ? detected : centerPortraitCrop(source);
    }

    public static BufferedImage cropFaceRegionForDisplay(BufferedImage source) {
        return zoomDocumentFace(source);
    }

    public static BufferedImage detectAndCropFace(BufferedImage image) {
        if (image == null) {
            return null;
        }

        String cascadePath = getCascadeFilePath();
        if (cascadePath == null) {
            return null;
        }

        Mat color = null;
        Mat gray = null;
        RectVector faces = null;

        try (CascadeClassifier classifier = new CascadeClassifier(cascadePath)) {
            if (classifier.empty()) {
                return null;
            }

            color = bufferedImageToMat(image);
            gray = new Mat(color.rows(), color.cols(), CV_8UC1);
            cvtColor(color, gray, COLOR_BGR2GRAY);
            equalizeHist(gray, gray);

            faces = new RectVector();
            classifier.detectMultiScale(gray, faces, 1.08, 3, 0, new Size(30, 30), new Size());

            if (faces.size() == 0) {
                return null;
            }

            Rect largest = faces.get(0);
            long maxArea = (long) largest.width() * largest.height();

            for (long i = 1; i < faces.size(); i++) {
                Rect r = faces.get(i);
                long area = (long) r.width() * r.height();
                if (area > maxArea) {
                    largest = r;
                    maxArea = area;
                }
            }

            int pad = Math.max(8, (int) (largest.width() * 0.14));
            int x = Math.max(0, largest.x() - pad);
            int y = Math.max(0, largest.y() - pad);
            int w = Math.min(image.getWidth() - x, largest.width() + (2 * pad));
            int h = Math.min(image.getHeight() - y, largest.height() + (2 * pad));

            return image.getSubimage(x, y, w, h);
        } catch (Exception ignored) {
            return null;
        } finally {
            if (color != null) {
                color.release();
            }
            if (gray != null) {
                gray.release();
            }
            if (faces != null) {
                faces.close();
            }
        }
    }

    public static java.awt.Rectangle detectFaceBounds(BufferedImage image) {
        if (image == null) {
            return null;
        }

        String cascadePath = getCascadeFilePath();
        if (cascadePath == null) {
            return null;
        }

        Mat color = null;
        Mat gray = null;
        RectVector faces = null;

        try (CascadeClassifier classifier = new CascadeClassifier(cascadePath)) {
            if (classifier.empty()) {
                return null;
            }

            color = bufferedImageToMat(image);
            gray = new Mat(color.rows(), color.cols(), CV_8UC1);
            cvtColor(color, gray, COLOR_BGR2GRAY);
            equalizeHist(gray, gray);

            faces = new RectVector();
            classifier.detectMultiScale(gray, faces, 1.08, 3, 0, new Size(30, 30), new Size());
            if (faces.size() == 0) {
                return null;
            }

            Rect largest = faces.get(0);
            long maxArea = (long) largest.width() * largest.height();
            for (long i = 1; i < faces.size(); i++) {
                Rect r = faces.get(i);
                long area = (long) r.width() * r.height();
                if (area > maxArea) {
                    largest = r;
                    maxArea = area;
                }
            }

            return new java.awt.Rectangle(largest.x(), largest.y(), largest.width(), largest.height());
        } catch (Exception ignored) {
            return null;
        } finally {
            if (color != null) {
                color.release();
            }
            if (gray != null) {
                gray.release();
            }
            if (faces != null) {
                faces.close();
            }
        }
    }

    private static BufferedImage readDocumentImage(File documentFile) throws IOException {
        String lower = documentFile.getName().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) {
            return renderPdfFirstPage(documentFile);
        }
        return ImageIO.read(documentFile);
    }

    private static BufferedImage renderPdfFirstPage(File pdfFile) throws IOException {
        try (PDDocument document = PDDocument.load(pdfFile)) {
            if (document.getNumberOfPages() == 0) {
                throw new IOException("PDF has no pages.");
            }
            PDFRenderer renderer = new PDFRenderer(document);
            return renderer.renderImageWithDPI(0, 220);
        }
    }

    private static BufferedImage cropLikelyAadhaarPortrait(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();

        int x = (int) (w * 0.04);
        int y = (int) (h * 0.40);
        int cw = (int) (w * 0.34);
        int ch = (int) (h * 0.45);

        x = Math.max(0, Math.min(x, w - 1));
        y = Math.max(0, Math.min(y, h - 1));
        cw = Math.max(40, Math.min(cw, w - x));
        ch = Math.max(50, Math.min(ch, h - y));

        return source.getSubimage(x, y, cw, ch);
    }

    private static BufferedImage centerPortraitCrop(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();

        int cw = Math.max(80, (int) (w * 0.56));
        int ch = Math.max(100, (int) (h * 0.76));
        int x = Math.max(0, (w - cw) / 2);
        int y = Math.max(0, (h - ch) / 2);

        if (x + cw > w) {
            cw = w - x;
        }
        if (y + ch > h) {
            ch = h - y;
        }
        return source.getSubimage(x, y, cw, ch);
    }

    private static BufferedImage preprocess(BufferedImage image, int width, int height) {
        Image scaled = image.getScaledInstance(width, height, Image.SCALE_SMOOTH);
        BufferedImage gray = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        gray.getGraphics().drawImage(scaled, 0, 0, null);

        ColorConvertOp op = new ColorConvertOp(ColorSpace.getInstance(ColorSpace.CS_GRAY), null);
        op.filter(gray, gray);
        return gray;
    }

    private static double normalizedCrossCorrelation(BufferedImage a, BufferedImage b) {
        int width = a.getWidth();
        int height = a.getHeight();
        int count = width * height;
        if (count == 0) {
            return 0.0;
        }

        double meanA = 0.0;
        double meanB = 0.0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                meanA += a.getRaster().getSample(x, y, 0);
                meanB += b.getRaster().getSample(x, y, 0);
            }
        }

        meanA /= count;
        meanB /= count;

        double num = 0.0;
        double denA = 0.0;
        double denB = 0.0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double da = a.getRaster().getSample(x, y, 0) - meanA;
                double db = b.getRaster().getSample(x, y, 0) - meanB;
                num += da * db;
                denA += da * da;
                denB += db * db;
            }
        }

        if (denA <= 1e-9 || denB <= 1e-9) {
            return 0.0;
        }

        double corr = num / (Math.sqrt(denA) * Math.sqrt(denB));
        return clamp01((corr + 1.0) / 2.0);
    }

    private static double histogramIntersectionScore(BufferedImage a, BufferedImage b) {
        int[] ha = new int[256];
        int[] hb = new int[256];

        int width = a.getWidth();
        int height = a.getHeight();
        int total = width * height;
        if (total == 0) {
            return 0.0;
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                ha[a.getRaster().getSample(x, y, 0)]++;
                hb[b.getRaster().getSample(x, y, 0)]++;
            }
        }

        long intersection = 0;
        for (int i = 0; i < 256; i++) {
            intersection += Math.min(ha[i], hb[i]);
        }
        return clamp01((double) intersection / total);
    }

    private static double edgeSimilarity(BufferedImage a, BufferedImage b) {
        int width = a.getWidth();
        int height = a.getHeight();

        double sumDiff = 0.0;
        int count = 0;

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int ea = gradientMag(a, x, y);
                int eb = gradientMag(b, x, y);
                sumDiff += Math.abs(ea - eb);
                count++;
            }
        }

        if (count == 0) {
            return 0.0;
        }

        double avgDiff = sumDiff / count;
        return clamp01(1.0 - (avgDiff / 255.0));
    }

    /**
     * Divides both face images into a grid and computes NCC per cell.
     * Returns the average of per-cell scores. This catches cases where
     * overall pixel stats look similar but local facial features differ.
     */
    private static double regionBasedStructuralScore(BufferedImage a, BufferedImage b, int rows, int cols) {
        int width = a.getWidth();
        int height = a.getHeight();
        int cellW = width / cols;
        int cellH = height / rows;

        if (cellW < 8 || cellH < 8) {
            // Images too small for grid analysis — fall back to global NCC.
            return normalizedCrossCorrelation(a, b);
        }

        double totalScore = 0.0;
        int cellCount = 0;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int x = col * cellW;
                int y = row * cellH;
                int w = Math.min(cellW, width - x);
                int h = Math.min(cellH, height - y);

                if (w < 4 || h < 4) {
                    continue;
                }

                BufferedImage cellA = a.getSubimage(x, y, w, h);
                BufferedImage cellB = b.getSubimage(x, y, w, h);

                double cellNCC = normalizedCrossCorrelation(cellA, cellB);
                totalScore += cellNCC;
                cellCount++;
            }
        }

        if (cellCount == 0) {
            return 0.0;
        }
        return totalScore / cellCount;
    }

    private static int gradientMag(BufferedImage img, int x, int y) {
        int gx = img.getRaster().getSample(x + 1, y, 0) - img.getRaster().getSample(x - 1, y, 0);
        int gy = img.getRaster().getSample(x, y + 1, 0) - img.getRaster().getSample(x, y - 1, 0);
        int mag = (int) Math.sqrt((gx * gx) + (gy * gy));
        return Math.min(255, Math.max(0, mag));
    }

    private static double scoreImageQuality(BufferedImage image) {
        BufferedImage work = preprocess(image, 160, 160);
        double sharpness = computeSharpnessScore(work);
        double brightness = computeBrightnessScore(work);
        double contrast = computeContrastScore(work);
        return clamp01((0.45 * sharpness) + (0.30 * brightness) + (0.25 * contrast));
    }

    private static double computeSharpnessScore(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();

        long total = 0;
        int count = 0;

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int c = image.getRaster().getSample(x, y, 0);
                int l = image.getRaster().getSample(x - 1, y, 0);
                int r = image.getRaster().getSample(x + 1, y, 0);
                int u = image.getRaster().getSample(x, y - 1, 0);
                int d = image.getRaster().getSample(x, y + 1, 0);
                int lap = Math.abs((4 * c) - l - r - u - d);
                total += lap;
                count++;
            }
        }

        if (count == 0) {
            return 0.0;
        }
        return clamp01(((double) total / count) / 80.0);
    }

    private static double computeBrightnessScore(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int count = width * height;
        if (count == 0) {
            return 0.0;
        }

        long sum = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sum += image.getRaster().getSample(x, y, 0);
            }
        }

        double mean = (double) sum / count;
        double target = 130.0;
        return clamp01(1.0 - (Math.abs(mean - target) / target));
    }

    private static double computeContrastScore(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int count = width * height;
        if (count == 0) {
            return 0.0;
        }

        double sum = 0.0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sum += image.getRaster().getSample(x, y, 0);
            }
        }

        double mean = sum / count;

        double variance = 0.0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double v = image.getRaster().getSample(x, y, 0) - mean;
                variance += v * v;
            }
        }

        variance /= count;
        return clamp01(Math.sqrt(variance) / 64.0);
    }

    private static double clamp01(double value) {
        if (value < 0.0) {
            return 0.0;
        }
        if (value > 1.0) {
            return 1.0;
        }
        return value;
    }

    private static Mat bufferedImageToMat(BufferedImage image) {
        Mat mat = new Mat(image.getHeight(), image.getWidth(), org.bytedeco.opencv.global.opencv_core.CV_8UC3);
        byte[] data = new byte[image.getWidth() * image.getHeight() * 3];
        int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());

        for (int i = 0; i < pixels.length; i++) {
            data[i * 3 + 2] = (byte) ((pixels[i] >> 16) & 0xFF);
            data[i * 3 + 1] = (byte) ((pixels[i] >> 8) & 0xFF);
            data[i * 3] = (byte) (pixels[i] & 0xFF);
        }

        mat.data().put(data);
        return mat;
    }

    private static String getCascadeFilePath() {
        if (cascadeFilePath != null) {
            return cascadeFilePath;
        }

        synchronized (FaceVerificationService.class) {
            if (cascadeFilePath != null) {
                return cascadeFilePath;
            }

            // 1. Try extracting from bundled classpath resource (most reliable).
            try {
                java.io.InputStream is = FaceVerificationService.class.getResourceAsStream("/haarcascade_frontalface_default.xml");
                if (is != null) {
                    File tempFile = File.createTempFile("haarcascade_frontalface_", ".xml");
                    tempFile.deleteOnExit();
                    try (java.io.OutputStream os = new java.io.FileOutputStream(tempFile)) {
                        byte[] buf = new byte[8192];
                        int len;
                        while ((len = is.read(buf)) != -1) {
                            os.write(buf, 0, len);
                        }
                    }
                    is.close();
                    cascadeFilePath = tempFile.getAbsolutePath();
                    System.out.println("DEBUG: Loaded Haar cascade from bundled resource -> " + cascadeFilePath);
                    return cascadeFilePath;
                }
            } catch (IOException ignored) {
                // Fall through to system paths.
            }

            // 2. Try well-known system paths.
            List<Path> candidates = new ArrayList<>();
            candidates.add(Paths.get("/opt/homebrew/opt/opencv/share/opencv4/haarcascades/haarcascade_frontalface_default.xml"));
            candidates.add(Paths.get("/usr/local/share/opencv4/haarcascades/haarcascade_frontalface_default.xml"));
            candidates.add(Paths.get("/usr/share/opencv4/haarcascades/haarcascade_frontalface_default.xml"));

            // 3. Try project-local resources directory.
            try {
                String userDir = System.getProperty("user.dir");
                if (userDir != null) {
                    Path projectResource = Paths.get(userDir, "src", "main", "resources", "haarcascade_frontalface_default.xml");
                    candidates.add(0, projectResource);
                }
            } catch (Exception ignored) {
                // Ignore.
            }

            Path userCache = Paths.get(System.getProperty("user.home"), ".javacpp", "cache");
            if (Files.exists(userCache)) {
                try (Stream<Path> stream = Files.walk(userCache, 8)) {
                    stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().equals("haarcascade_frontalface_default.xml"))
                        .findFirst()
                        .ifPresent(candidates::add);
                } catch (IOException ignored) {
                    // Ignore and continue with known paths.
                }
            }

            for (Path p : candidates) {
                if (p != null && Files.exists(p)) {
                    cascadeFilePath = p.toAbsolutePath().toString();
                    System.out.println("DEBUG: Found Haar cascade at -> " + cascadeFilePath);
                    return cascadeFilePath;
                }
            }

            System.out.println("WARNING: Haar cascade XML not found. Face detection will be unavailable.");
            return null;
        }
    }

    private static Dimension choosePreferredViewSize(Dimension[] viewSizes) {
        if (viewSizes == null || viewSizes.length == 0) {
            return null;
        }

        Dimension best = viewSizes[0];
        long bestScore = Long.MAX_VALUE;

        for (Dimension size : viewSizes) {
            if (size == null) {
                continue;
            }
            long score = Math.abs(size.width - DEFAULT_CAM_WIDTH) + Math.abs(size.height - DEFAULT_CAM_HEIGHT);
            if (score < bestScore) {
                bestScore = score;
                best = size;
            }
        }
        return best;
    }

    public static final class WebcamSession implements AutoCloseable {
        private OpenCVFrameGrabber grabber;
        private Java2DFrameConverter converter;
        private Webcam fallbackWebcam;
        private boolean usingFallback;
        private boolean started;

        private WebcamSession(int width, int height) {
            try {
                this.grabber = new OpenCVFrameGrabber(0);
                this.grabber.setImageWidth(width);
                this.grabber.setImageHeight(height);
                this.converter = new Java2DFrameConverter();
                this.grabber.start();

                // Warm-up frames improve capture reliability.
                for (int i = 0; i < 6; i++) {
                    this.grabber.grab();
                }
                this.started = true;
            } catch (Exception primaryError) {
                this.usingFallback = true;
                try {
                    List<Webcam> cams = Webcam.getWebcams();
                    if (cams == null || cams.isEmpty()) {
                        throw new IllegalStateException("No webcam device found.", primaryError);
                    }
                    fallbackWebcam = cams.get(0);
                    Dimension preferred = choosePreferredViewSize(fallbackWebcam.getViewSizes());
                    if (preferred != null) {
                        fallbackWebcam.setViewSize(preferred);
                    }
                    fallbackWebcam.open(true);
                    this.started = true;
                } catch (Exception fallbackError) {
                    throw new IllegalStateException("Unable to initialize webcam stream.", fallbackError);
                }
            }
        }

        public synchronized BufferedImage grabFrame() {
            if (!started) {
                throw new IllegalStateException("Webcam session is not active.");
            }

            try {
                if (!usingFallback) {
                    Frame frame = grabber.grab();
                    if (frame == null) {
                        return null;
                    }
                    return converter.convert(frame);
                }
                return fallbackWebcam.getImage();
            } catch (FrameGrabber.Exception ex) {
                throw new IllegalStateException("Failed to read webcam frame.", ex);
            }
        }

        @Override
        public synchronized void close() {
            if (!started) {
                return;
            }

            started = false;
            if (!usingFallback) {
                try {
                    if (grabber != null) {
                        grabber.stop();
                        grabber.close();
                    }
                } catch (Exception ignored) {
                    // Ignore close errors.
                }
                if (converter != null) {
                    converter.close();
                }
            } else if (fallbackWebcam != null) {
                try {
                    fallbackWebcam.close();
                } catch (Exception ignored) {
                    // Ignore close errors.
                }
            }
        }
    }

    public static final class LivenessResult {
        public final boolean passed;
        public final String message;

        private LivenessResult(boolean passed, String message) {
            this.passed = passed;
            this.message = message;
        }

        public static LivenessResult pass() {
            return new LivenessResult(true, "Liveness challenge passed.");
        }

        public static LivenessResult fail(String message) {
            return new LivenessResult(false, message == null ? "Liveness challenge failed." : message);
        }
    }
}
