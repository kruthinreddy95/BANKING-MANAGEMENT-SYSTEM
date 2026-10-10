package bank.web;

import bank.service.*;
import bank.util.DatabaseConnection;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.apache.tika.Tika;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class WebServer {
    private static final int PORT = 8080;
    private static final ObjectMapper mapper = new ObjectMapper();
    static {
        try {
            mapper.getFactory().setStreamReadConstraints(
                com.fasterxml.jackson.core.StreamReadConstraints.builder()
                    .maxStringLength(100_000_000)
                    .build()
            );
        } catch (Throwable ignored) {}
    }
    private static final Map<String, String> activeOtps = new HashMap<>();

    public static void main(String[] args) {
        try {
            startServer();
        } catch (IOException e) {
            System.err.println("Failed to start SOUND Web Server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void startServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        
        // Static assets handler
        server.createContext("/", new StaticFileHandler());

        // API handlers wrapped with global CORS support
        server.createContext("/api/login", corsWrapper(new LoginHandler()));
        server.createContext("/api/register", corsWrapper(new RegisterHandler()));
        server.createContext("/api/ocr/parse", corsWrapper(new OcrParseHandler()));
        server.createContext("/api/otp/verify", corsWrapper(new OtpVerifyHandler()));
        server.createContext("/api/otp/send", corsWrapper(new OtpSendHandler()));
        server.createContext("/api/password/reset", corsWrapper(new PasswordResetHandler()));
        server.createContext("/api/dashboard", corsWrapper(new DashboardHandler()));
        server.createContext("/api/pay", corsWrapper(new PayHandler()));
        server.createContext("/api/save", corsWrapper(new SaveHandler()));
        server.createContext("/api/invest", corsWrapper(new InvestHandler()));
        server.createContext("/api/borrow", corsWrapper(new BorrowHandler()));
        server.createContext("/api/services", corsWrapper(new ServicesHandler()));
        server.createContext("/api/support", corsWrapper(new SupportHandler()));
        server.createContext("/api/ai", corsWrapper(new AiHandler()));
        server.createContext("/api/admin", corsWrapper(new AdminHandler()));
        server.createContext("/api/admin/action", corsWrapper(new AdminActionHandler()));
        server.createContext("/api/admin/document/download", corsWrapper(new DocumentDownloadHandler()));
        server.createContext("/api/quick-action", corsWrapper(new QuickActionHandler()));

        // Dedicated OCR Microservice proxy: /ocr-api/* → http://localhost:5002/*
        server.createContext("/ocr-api", corsWrapper(new OcrProxyHandler()));

        server.setExecutor(null); // default executor
        server.start();
        System.out.println("=================================================");
        System.out.println("  SOUND — Intelligent Banking Web Server Started");
        System.out.println("  Access Online Banking Website & Mobile App at:");
        System.out.println("  ==> http://localhost:" + PORT);
        System.out.println("=================================================");
    }

    private static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.equals("/index.html")) {
                path = "/web/index.html";
            } else {
                path = "/web" + path;
            }

            InputStream is = WebServer.class.getResourceAsStream(path);
            if (is == null) {
                String error = "404 Not Found";
                exchange.sendResponseHeaders(404, error.length());
                OutputStream os = exchange.getResponseBody();
                os.write(error.getBytes());
                os.close();
                return;
            }

            byte[] content = is.readAllBytes();
            String contentType = "text/html";
            if (path.endsWith(".css")) contentType = "text/css";
            else if (path.endsWith(".js")) contentType = "application/javascript";
            else if (path.endsWith(".json")) contentType = "application/json";
            else if (path.endsWith(".png")) contentType = "image/png";
            else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) contentType = "image/jpeg";
            else if (path.endsWith(".svg")) contentType = "image/svg+xml";
            else if (path.endsWith(".webp")) contentType = "image/webp";

            // Service worker must not be cached
            if (path.endsWith("sw.js")) {
                exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
                exchange.getResponseHeaders().set("Service-Worker-Allowed", "/");
            }

            exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
            exchange.sendResponseHeaders(200, content.length);
            OutputStream os = exchange.getResponseBody();
            os.write(content);
            os.close();
        }
    }

    /**
     * Reverse-proxy handler: forwards any /ocr-api/* request to the
     * dedicated OCR Microservice running on http://localhost:5002.
     * Strips the /ocr-api prefix before forwarding.
     */
    private static class OcrProxyHandler implements HttpHandler {
        private static final String OCR_SERVICE_BASE = "http://localhost:5002";

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            // Strip /ocr-api prefix  →  /api/ocr/parse
            String targetPath = path.startsWith("/ocr-api") ? path.substring("/ocr-api".length()) : path;
            String query = exchange.getRequestURI().getRawQuery();
            String targetUrl = OCR_SERVICE_BASE + targetPath + (query != null ? "?" + query : "");

            try {
                java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                byte[] requestBody = exchange.getRequestBody().readAllBytes();

                java.net.http.HttpRequest.Builder reqBuilder = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(targetUrl))
                    .timeout(java.time.Duration.ofSeconds(30));

                // Forward Content-Type header
                String ct = exchange.getRequestHeaders().getFirst("Content-Type");
                if (ct != null) reqBuilder.header("Content-Type", ct);

                String method = exchange.getRequestMethod().toUpperCase();
                switch (method) {
                    case "POST" -> reqBuilder.POST(java.net.http.HttpRequest.BodyPublishers.ofByteArray(requestBody));
                    case "PUT"  -> reqBuilder.PUT(java.net.http.HttpRequest.BodyPublishers.ofByteArray(requestBody));
                    default     -> reqBuilder.GET();
                }

                java.net.http.HttpResponse<byte[]> resp = client.send(
                    reqBuilder.build(), java.net.http.HttpResponse.BodyHandlers.ofByteArray());

                String respCt = resp.headers().firstValue("Content-Type").orElse("application/json");
                byte[] body = resp.body();
                exchange.getResponseHeaders().set("Content-Type", respCt);
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(resp.statusCode(), body.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(body); }

            } catch (Exception e) {
                // OCR service not running — return a graceful JSON error
                byte[] err = ("{\"success\":false,\"error\":\"OCR Microservice unavailable: " + e.getMessage() + "\"}").getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(503, err.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(err); }
            }
        }
    }

    private static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String password = body.get("password");

            if (userId == null || password == null) {
                sendJsonResponse(exchange, 400, errorJson("Missing credentials"));
                return;
            }

            // Check admin
            if ("admin".equalsIgnoreCase(userId) && ("admin123".equals(password) || "admin".equals(password))) {
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("isAdmin", true);
                res.put("userId", "admin");
                sendJsonResponse(exchange, 200, res);
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("SELECT email, otp_bypass FROM users WHERE user_id = ? AND password = ?")) {
                stmt.setString(1, userId);
                stmt.setString(2, password);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    String email = rs.getString("email");
                    boolean userOtpBypass = rs.getBoolean("otp_bypass");
                    boolean globalBypass = isGlobalOtpBypass();

                    if (userOtpBypass || globalBypass) {
                        ObjectNode res = mapper.createObjectNode();
                        res.put("success", true);
                        res.put("isAdmin", false);
                        res.put("userId", userId);
                        res.put("otpRequired", false);
                        sendJsonResponse(exchange, 200, res);
                    } else {
                        String otp = EmailService.generateOtp();
                        activeOtps.put(userId, otp);
                        final String userEmail = email;
                        final String uId = userId;
                        final String otpVal = otp;
                        new Thread(() -> EmailService.sendLoginOtpEmail(userEmail, uId, otpVal)).start();

                        ObjectNode res = mapper.createObjectNode();
                        res.put("success", true);
                        res.put("otpRequired", true);
                        res.put("userId", userId);
                        res.put("message", "A secure passcode has been dispatched.");
                        sendJsonResponse(exchange, 200, res);
                    }
                } else {
                    sendJsonResponse(exchange, 401, errorJson("Invalid User ID or Password."));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Server error: " + e.getMessage()));
            }
        }
    }

    private static class OcrParseHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String fileName = body.getOrDefault("fileName", "document.pdf");
            String base64Data = body.get("fileBase64");

            if (base64Data == null || base64Data.isEmpty()) {
                sendJsonResponse(exchange, 400, errorJson("No document content provided."));
                return;
            }

            File tempFile = null;
            try {
                if (base64Data.contains(",")) {
                    base64Data = base64Data.substring(base64Data.indexOf(",") + 1);
                }
                byte[] bytes = Base64.getDecoder().decode(base64Data);
                String ext = ".pdf";
                if (fileName != null && fileName.contains(".")) {
                    ext = fileName.substring(fileName.lastIndexOf("."));
                }
                tempFile = File.createTempFile("aadhaar_upload_", ext);
                Files.write(tempFile.toPath(), bytes);

                Tika tika = new Tika();
                String extractedText = "";
                try {
                    extractedText = tika.parseToString(tempFile);
                } catch (Exception te) {
                    // Tika failed on image, fallback to AI OCR
                }

                AadhaarParserService.AadhaarData aadhaarData = null;
                if (extractedText != null && !extractedText.trim().isEmpty()) {
                    try {
                        aadhaarData = AadhaarParserService.parseAadhaarText(extractedText);
                    } catch (Exception ignored) {}
                }

                // If Tika did not extract name or aadhaar (e.g. image document), forward to AI microservice EasyOCR
                if (aadhaarData == null || ((aadhaarData.name == null || aadhaarData.name.isEmpty()) && (aadhaarData.aadhaarNumber == null || aadhaarData.aadhaarNumber.isEmpty()))) {
                    try {
                        java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                        String payload = mapper.writeValueAsString(body);
                        java.net.http.HttpRequest aiReq = java.net.http.HttpRequest.newBuilder()
                            .uri(java.net.URI.create("http://localhost:5002/api/ocr/parse"))
                            .header("Content-Type", "application/json")
                            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(payload))
                            .timeout(java.time.Duration.ofSeconds(10))
                            .build();
                        java.net.http.HttpResponse<String> aiResp = client.send(aiReq, java.net.http.HttpResponse.BodyHandlers.ofString());
                        if (aiResp.statusCode() == 200) {
                            sendJsonResponse(exchange, 200, mapper.readTree(aiResp.body()));
                            return;
                        }
                    } catch (Exception aiEx) {
                        // AI service not reachable, continue with Tika result or filename
                    }
                }

                if (aadhaarData == null) {
                    aadhaarData = new AadhaarParserService.AadhaarData();
                }

                // If name still empty, deduce from filename (e.g. sahana Aadhaar.jpeg)
                if ((aadhaarData.name == null || aadhaarData.name.isEmpty()) && fileName != null) {
                    String clean = fileName.replaceAll("(?i)(aadhaar|card|id|document|\\.jpeg|\\.jpg|\\.png|\\.pdf|_|-|\\d+)", " ").trim();
                    if (!clean.isEmpty()) {
                        aadhaarData.name = Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
                    }
                }

                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("extractedText", extractedText != null ? extractedText : "");
                res.put("aadhaarNumber", aadhaarData.aadhaarNumber != null ? aadhaarData.aadhaarNumber : "");
                res.put("name", aadhaarData.name != null ? aadhaarData.name : "");
                res.put("dob", aadhaarData.dob != null ? aadhaarData.dob : "");
                res.put("gender", aadhaarData.gender != null ? aadhaarData.gender : "Male");
                res.put("address", aadhaarData.address != null ? aadhaarData.address : "");
                res.put("pincode", aadhaarData.pincode != null ? aadhaarData.pincode : "");

                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("OCR Document Parsing Error: " + e.getMessage()));
            } finally {
                if (tempFile != null && tempFile.exists()) {
                    tempFile.deleteOnExit();
                }
            }
        }
    }

    private static class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String password = body.get("password");
            String name = body.get("name");
            String aadhaar = body.get("aadhaarNumber");
            String email = body.get("email");
            String phone = body.get("phone");
            String dob = body.get("dob");
            String gender = body.get("gender");
            String address = body.get("address");
            String pincode = body.get("pincode");

            String documentFileName = body.get("documentFileName");
            String documentBase64 = body.get("documentBase64");

            if (userId == null || password == null || name == null || email == null || aadhaar == null) {
                sendJsonResponse(exchange, 400, errorJson("Missing required account registration fields."));
                return;
            }

            String accountNumber = "1000" + String.format("%06d", new Random().nextInt(1000000));
            String debitCardNumber = "4532" + String.format("%04d%04d%04d", new Random().nextInt(10000), new Random().nextInt(10000), new Random().nextInt(10000));
            String cvv = String.format("%03d", new Random().nextInt(1000));
            String cardExpiry = String.format("%02d/%02d", new Random().nextInt(12) + 1, (Calendar.getInstance().get(Calendar.YEAR) % 100) + 5);
            String phoneVal = (phone != null && phone.matches("\\d{10}")) ? phone : "N/A";
            String upiId = phoneVal.equals("N/A") ? "N/A" : phoneVal + "@sound";

            String[] nameParts = name.trim().split("\\s+", 2);
            String firstName = nameParts[0];
            String lastName = nameParts.length > 1 ? nameParts[1] : "";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement aadhaarCheckStmt = conn.prepareStatement("SELECT user_id FROM users WHERE aadhaar_number = ?");
                 PreparedStatement emailCheckStmt = conn.prepareStatement("SELECT user_id FROM users WHERE email = ?");
                 PreparedStatement userCheckStmt = conn.prepareStatement("SELECT user_id FROM users WHERE user_id = ?");
                 PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO users (user_id, password, first_name, last_name, aadhaar_number, email, phone, date_of_birth, gender, address, pincode, account_number, balance, debit_card, card_expiry, cvv, upi_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {

                userCheckStmt.setString(1, userId);
                if (userCheckStmt.executeQuery().next()) {
                    sendJsonResponse(exchange, 400, errorJson("User ID '" + userId + "' is already taken."));
                    return;
                }

                aadhaarCheckStmt.setString(1, aadhaar);
                if (aadhaarCheckStmt.executeQuery().next()) {
                    sendJsonResponse(exchange, 400, errorJson("An account already exists for Aadhaar number " + aadhaar));
                    return;
                }

                emailCheckStmt.setString(1, email);
                if (emailCheckStmt.executeQuery().next()) {
                    sendJsonResponse(exchange, 400, errorJson("Email address is already registered."));
                    return;
                }

                stmt.setString(1, userId);
                stmt.setString(2, password);
                stmt.setString(3, firstName);
                stmt.setString(4, lastName);
                stmt.setString(5, aadhaar);
                stmt.setString(6, email);
                stmt.setString(7, phoneVal);
                stmt.setString(8, dob == null || dob.isEmpty() ? null : dob);
                stmt.setString(9, gender == null ? "Other" : gender);
                stmt.setString(10, address == null ? "" : address);
                stmt.setString(11, pincode == null ? "" : pincode);
                stmt.setString(12, accountNumber);
                stmt.setDouble(13, 0.0);
                stmt.setString(14, debitCardNumber);
                stmt.setString(15, cardExpiry);
                stmt.setString(16, cvv);
                stmt.setString(17, upiId);
                stmt.executeUpdate();

                // Handle Aadhaar Document Storage
                if (documentBase64 != null && !documentBase64.isEmpty()) {
                    try {
                        String cleanBase64 = documentBase64.contains(",") ? documentBase64.substring(documentBase64.indexOf(",") + 1) : documentBase64;
                        byte[] bytes = Base64.getDecoder().decode(cleanBase64);
                        File docFile = File.createTempFile("aadhaar_", "_" + (documentFileName != null ? documentFileName : "aadhaar.pdf"));
                        Files.write(docFile.toPath(), bytes);

                        DocumentService.DocumentInfo docInfo = DocumentService.saveDocument(userId, "AADHAAR", docFile);
                        DocumentService.attachDocumentToUser(docInfo.documentId, userId, accountNumber);
                        docFile.deleteOnExit();
                    } catch (Exception docEx) {
                        System.err.println("Warning: Document save failed for user " + userId + ": " + docEx.getMessage());
                    }
                }

                // Send email notification
                final String userEmail = email;
                final String uId = userId;
                final String accNo = accountNumber;
                final String uName = name;
                final String uPass = password;
                final String uUpi = upiId;
                new Thread(() -> EmailService.sendAccountCreationEmailAsync(userEmail, uId, accNo, uName, uPass, uUpi)).start();

                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("accountNumber", accountNumber);
                res.put("userId", userId);
                res.put("message", "Account created successfully! Account No: " + accountNumber);
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Account registration failed: " + e.getMessage()));
            }
        }
    }

    private static class OtpVerifyHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String otp = body.get("otp");

            String expectedOtp = activeOtps.get(userId);
            if (expectedOtp != null && expectedOtp.equals(otp)) {
                activeOtps.remove(userId);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("userId", userId);
                sendJsonResponse(exchange, 200, res);
            } else {
                sendJsonResponse(exchange, 400, errorJson("Invalid or expired passcode OTP."));
            }
        }
    }

    private static class OtpSendHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String emailInput = body.get("email");

            String targetUserId = null;
            String targetEmail = null;

            if (userId != null && !userId.trim().isEmpty()) {
                targetUserId = userId.trim();
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("SELECT email FROM users WHERE user_id = ?")) {
                    stmt.setString(1, targetUserId);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        targetEmail = rs.getString("email");
                    }
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Database error: " + e.getMessage()));
                    return;
                }
            }

            if ((targetEmail == null || targetEmail.trim().isEmpty()) && emailInput != null && !emailInput.trim().isEmpty()) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("SELECT user_id, email FROM users WHERE email = ? OR user_id = ?")) {
                    stmt.setString(1, emailInput.trim());
                    stmt.setString(2, emailInput.trim());
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        targetUserId = rs.getString("user_id");
                        targetEmail = rs.getString("email");
                    }
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Database error: " + e.getMessage()));
                    return;
                }
            }

            if (targetUserId == null || targetEmail == null || targetEmail.trim().isEmpty()) {
                sendJsonResponse(exchange, 404, errorJson("User ID or registered email not found."));
                return;
            }

            String otp = EmailService.generateOtp();
            activeOtps.put(targetUserId, otp);

            final String mailTo = targetEmail;
            final String uid = targetUserId;
            final String otpCode = otp;
            new Thread(() -> EmailService.sendLoginOtpEmail(mailTo, uid, otpCode)).start();

            ObjectNode res = mapper.createObjectNode();
            res.put("success", true);
            res.put("userId", targetUserId);
            res.put("message", "Passcode sent successfully to " + maskEmail(targetEmail) + ".");
            sendJsonResponse(exchange, 200, res);
        }
    }

    private static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return email != null ? email : "";
        int atIndex = email.indexOf('@');
        if (atIndex <= 2) {
            return "***" + email.substring(atIndex);
        }
        return email.substring(0, 2) + "***" + email.substring(atIndex);
    }

    private static class PasswordResetHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userIdInput = body.get("userId");
            String otp = body.get("otp");
            String newPassword = body.get("newPassword");

            if (userIdInput == null || otp == null || newPassword == null ||
                userIdInput.trim().isEmpty() || otp.trim().isEmpty() || newPassword.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, errorJson("Missing User ID, OTP, or New Password."));
                return;
            }

            String userId = userIdInput.trim();
            String expectedOtp = activeOtps.get(userId);
            String targetEmail = null;

            if (expectedOtp == null) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("SELECT user_id, email FROM users WHERE email = ? OR user_id = ?")) {
                    stmt.setString(1, userId);
                    stmt.setString(2, userId);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        userId = rs.getString("user_id");
                        targetEmail = rs.getString("email");
                        expectedOtp = activeOtps.get(userId);
                    }
                } catch (Exception ignored) {}
            }

            if (expectedOtp == null || !expectedOtp.equals(otp.trim())) {
                sendJsonResponse(exchange, 400, errorJson("Invalid or expired OTP passcode. Please request a new OTP."));
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("UPDATE users SET password = ? WHERE user_id = ?")) {
                stmt.setString(1, newPassword.trim());
                stmt.setString(2, userId);
                int updated = stmt.executeUpdate();

                if (updated > 0) {
                    activeOtps.remove(userId);
                    
                    if (targetEmail != null && !targetEmail.isEmpty()) {
                        final String mailTo = targetEmail;
                        final String uid = userId;
                        new Thread(() -> EmailService.sendTransactionEmailAsync(mailTo, "SOUND Net-Banking — Password Changed Successfully",
                            "Dear Customer,\n\nYour SOUND Net-Banking account password for User ID (" + uid + ") has been updated successfully.\n\nIf you did not perform this change, please contact SOUND Bank Security immediately.\n\nRegards,\nSOUND Net-Banking Security Team")).start();
                    }

                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Password changed successfully! You can now log in.");
                    sendJsonResponse(exchange, 200, res);
                } else {
                    sendJsonResponse(exchange, 404, errorJson("User ID not found."));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Password update error: " + e.getMessage()));
            }
        }
    }

    private static class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String userId = getQueryParam(query, "userId");

            if (userId == null) {
                sendJsonResponse(exchange, 400, errorJson("Missing userId parameter"));
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                     "SELECT first_name, last_name, email, phone, account_number, balance, debit_card, upi_id FROM users WHERE user_id = ?")) {
                stmt.setString(1, userId);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("userId", userId);
                    res.put("name", rs.getString("first_name") + " " + rs.getString("last_name"));
                    res.put("email", rs.getString("email"));
                    res.put("phone", rs.getString("phone"));
                    res.put("accountNumber", rs.getString("account_number"));
                    res.put("balance", rs.getDouble("balance"));
                    res.put("debitCard", rs.getString("debit_card"));
                    res.put("upiId", rs.getString("upi_id"));

                    // Recent transactions
                    ArrayNode txns = mapper.createArrayNode();
                    List<TransactionService.TransactionRecord> list = TransactionService.getUserTransactions(userId);
                    for (TransactionService.TransactionRecord tr : list) {
                        ObjectNode t = mapper.createObjectNode();
                        t.put("transactionNo", tr.transactionNo);
                        t.put("fromAccount", tr.fromAccountNumber);
                        t.put("toAccount", tr.toAccountNumber);
                        t.put("channel", tr.channel);
                        t.put("amount", tr.amount);
                        t.put("remarks", tr.remarks);
                        t.put("status", tr.status);
                        t.put("createdAt", tr.createdAt == null ? "" : tr.createdAt.toString());
                        txns.add(t);
                    }
                    res.set("transactions", txns);

                    sendJsonResponse(exchange, 200, res);
                } else {
                    sendJsonResponse(exchange, 404, errorJson("User account not found"));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Error: " + e.getMessage()));
            }
        }
    }

    private static class PayHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            if (userId == null || userId.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, errorJson("Session expired or sender User ID missing. Please log in again."));
                return;
            }
            String recipient = body.get("recipient");
            if (recipient == null || recipient.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, errorJson("Recipient account, UPI ID, or phone is required."));
                return;
            }
            String channel = body.get("channel"); // UPI, ACCOUNT, CARD
            if (channel == null || channel.trim().isEmpty()) channel = "TRANSFER";
            String remarks = body.get("remarks");
            double amount;

            try {
                amount = Double.parseDouble(body.get("amount"));
                if (amount <= 0) {
                    sendJsonResponse(exchange, 400, errorJson("Amount must be greater than zero."));
                    return;
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson("Invalid amount specified."));
                return;
            }

            try {
                String ref = channel.toUpperCase(Locale.ROOT) + "-ONLINE-" + System.currentTimeMillis();
                String txnNo = executeRobustTransfer(userId, recipient, amount, channel, ref, remarks);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("transactionNo", txnNo);
                res.put("message", "Payment of ₹" + String.format("%.2f", amount) + " completed successfully!");
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class SaveHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String action = body.get("action"); // OPEN_FD, OPEN_RD, LOCKER

            try {
                if ("OPEN_FD".equalsIgnoreCase(action)) {
                    double amount = Double.parseDouble(body.get("amount"));
                    int tenureMonths = Integer.parseInt(body.get("tenureMonths"));
                    double rate = 7.2;
                    double maturityAmount = amount + (amount * (rate / 100) * (tenureMonths / 12.0));

                    try (Connection conn = DatabaseConnection.getConnection()) {
                        conn.setAutoCommit(false);
                        try (PreparedStatement check = conn.prepareStatement("SELECT balance FROM users WHERE user_id = ? FOR UPDATE")) {
                            check.setString(1, userId);
                            ResultSet rs = check.executeQuery();
                            if (!rs.next() || rs.getDouble("balance") < amount) {
                                conn.rollback();
                                sendJsonResponse(exchange, 400, errorJson("Insufficient balance for FD."));
                                return;
                            }
                        }
                        try (PreparedStatement ded = conn.prepareStatement("UPDATE users SET balance = balance - ? WHERE user_id = ?")) {
                            ded.setDouble(1, amount);
                            ded.setString(2, userId);
                            ded.executeUpdate();
                        }
                        try (PreparedStatement ins = conn.prepareStatement(
                            "INSERT INTO fd_accounts (user_id, deposit_amount, interest_rate, tenure_months, maturity_amount, status, created_at) VALUES (?, ?, ?, ?, ?, 'ACTIVE', NOW())")) {
                            ins.setString(1, userId);
                            ins.setDouble(2, amount);
                            ins.setDouble(3, rate);
                            ins.setInt(4, tenureMonths);
                            ins.setDouble(5, maturityAmount);
                            ins.executeUpdate();
                        }
                        conn.commit();
                        ObjectNode res = mapper.createObjectNode();
                        res.put("success", true);
                        res.put("message", "Fixed Deposit of ₹" + amount + " created successfully!");
                        sendJsonResponse(exchange, 200, res);
                    }
                } else if ("LOCKER".equalsIgnoreCase(action)) {
                    String size = body.get("size");
                    LockerService.LockerInfo locker = LockerService.openLocker(userId, size);
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Locker #" + locker.lockerNumber + " (" + locker.lockerType + ") allocated!");
                    sendJsonResponse(exchange, 200, res);
                } else {
                    sendJsonResponse(exchange, 400, errorJson("Unknown save action"));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Save error: " + e.getMessage()));
            }
        }
    }

    private static class InvestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String action = body.get("action"); // ACTIVATE_DEMAT, TRADE

            try {
                if ("ACTIVATE_DEMAT".equalsIgnoreCase(action)) {
                    DematTradingService.DematAccountInfo acc = DematTradingService.getActiveDematAccount(userId);
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Demat Account active for " + userId + "!");
                    sendJsonResponse(exchange, 200, res);
                } else if ("TRADE".equalsIgnoreCase(action)) {
                    String symbol = body.get("symbol");
                    String type = body.get("type"); // BUY / SELL
                    int qty = Integer.parseInt(body.get("quantity"));
                    double price = Double.parseDouble(body.get("price"));
                    DematTradingService.TradeResult tr = DematTradingService.placeTrade(userId, type, symbol, qty, price);
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Trade #" + tr.tradeId + " executed! Txn: " + tr.transactionNo + " (Total: ₹" + String.format("%.2f", tr.totalAmount) + ")");
                    sendJsonResponse(exchange, 200, res);
                } else {
                    sendJsonResponse(exchange, 400, errorJson("Unknown invest action"));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class BorrowHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String loanType = body.get("loanType");
            double amount = Double.parseDouble(body.get("amount"));
            int tenure = Integer.parseInt(body.get("tenureMonths"));
            String purpose = body.get("purpose");

            try {
                LoanService.submitLoanApplication(userId, loanType, amount, tenure, purpose, null);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("message", "Loan Application for ₹" + amount + " submitted for instant review.");
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class ServicesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String serviceName = body.get("serviceName");
            String details = body.get("details");

            try {
                BankingServicePortalService.submitServiceRequest(userId, serviceName, details);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("message", "Service request for '" + serviceName + "' submitted successfully.");
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class SupportHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String subject = body.get("subject");
            String category = body.get("category");
            String message = body.get("message");

            try {
                CustomerQueryService.submitQuery(userId, subject, category + ": " + message);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("message", "Support Ticket for '" + subject + "' submitted successfully.");
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class AiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String query = body.get("query");

            try {
                AiService aiService = new AiService();
                String answer = aiService.askFinancialAssistant(userId, query);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("answer", answer);
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson(e.getMessage()));
            }
        }
    }

    private static class AdminHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try (Connection conn = DatabaseConnection.getConnection()) {
                // Users list
                ArrayNode users = mapper.createArrayNode();
                try (PreparedStatement stmt = conn.prepareStatement("SELECT user_id, first_name, last_name, email, phone, account_number, balance, aadhaar_number, otp_bypass FROM users")) {
                    ResultSet rs = stmt.executeQuery();
                    while (rs.next()) {
                        ObjectNode u = mapper.createObjectNode();
                        u.put("userId", rs.getString("user_id"));
                        u.put("name", rs.getString("first_name") + " " + rs.getString("last_name"));
                        u.put("email", rs.getString("email"));
                        u.put("phone", rs.getString("phone"));
                        u.put("accountNumber", rs.getString("account_number"));
                        u.put("balance", rs.getDouble("balance"));
                        u.put("aadhaar", rs.getString("aadhaar_number"));
                        u.put("otpBypass", rs.getBoolean("otp_bypass"));
                        users.add(u);
                    }
                }

                // Documents list for admin
                ArrayNode documents = mapper.createArrayNode();
                List<DocumentService.AdminDocumentInfo> docList = DocumentService.getAllDocumentsForAdmin();
                for (DocumentService.AdminDocumentInfo d : docList) {
                    ObjectNode doc = mapper.createObjectNode();
                    doc.put("documentId", d.documentId);
                    doc.put("userId", d.userId);
                    doc.put("accountNumber", d.accountNumber);
                    doc.put("userName", d.userName);
                    doc.put("fileName", d.fileName);
                    doc.put("mimeType", d.mimeType);
                    doc.put("fileSize", d.fileSize);
                    doc.put("uploadedAt", d.uploadedAt != null ? d.uploadedAt.toString() : "");
                    documents.add(doc);
                }

                // Loans list
                ArrayNode loans = mapper.createArrayNode();
                List<LoanService.LoanApplication> loanList = LoanService.getAllLoanApplications();
                for (LoanService.LoanApplication l : loanList) {
                    ObjectNode ln = mapper.createObjectNode();
                    ln.put("loanId", l.loanId);
                    ln.put("userId", l.userId);
                    ln.put("loanType", l.loanType);
                    ln.put("amount", l.loanAmount);
                    ln.put("tenure", l.tenureMonths);
                    ln.put("status", l.status);
                    ln.put("purpose", l.purpose);
                    loans.add(ln);
                }

                // Services list
                ArrayNode services = mapper.createArrayNode();
                List<BankingServicePortalService.ServiceRequest> reqList = BankingServicePortalService.getAllRequests();
                for (BankingServicePortalService.ServiceRequest req : reqList) {
                    ObjectNode s = mapper.createObjectNode();
                    s.put("requestId", req.requestId);
                    s.put("userId", req.userId);
                    s.put("serviceName", req.serviceName);
                    s.put("details", req.requestDetails);
                    s.put("status", req.status);
                    services.add(s);
                }

                // Support queries list
                ArrayNode queries = mapper.createArrayNode();
                List<CustomerQueryService.CustomerQuery> qList = CustomerQueryService.getAllQueries();
                for (CustomerQueryService.CustomerQuery q : qList) {
                    ObjectNode qn = mapper.createObjectNode();
                    qn.put("queryId", q.queryId);
                    qn.put("userId", q.userId);
                    qn.put("subject", q.subject);
                    qn.put("queryText", q.queryText);
                    qn.put("status", q.status);
                    qn.put("resolutionText", q.resolutionText);
                    queries.add(qn);
                }

                // Transactions list
                ArrayNode transactions = mapper.createArrayNode();
                List<TransactionService.TransactionRecord> txnList = TransactionService.getAllTransactions();
                for (TransactionService.TransactionRecord t : txnList) {
                    ObjectNode tn = mapper.createObjectNode();
                    tn.put("transactionId", t.transactionId);
                    tn.put("transactionNo", t.transactionNo);
                    tn.put("fromUserId", t.fromUserId);
                    tn.put("fromAccountNumber", t.fromAccountNumber);
                    tn.put("toUserId", t.toUserId);
                    tn.put("toAccountNumber", t.toAccountNumber);
                    tn.put("channel", t.channel);
                    tn.put("referenceValue", t.referenceValue);
                    tn.put("amount", t.amount);
                    tn.put("remarks", t.remarks);
                    tn.put("status", t.status);
                    tn.put("createdAt", t.createdAt != null ? t.createdAt.toString() : "");
                    transactions.add(tn);
                }

                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("globalOtpBypass", isGlobalOtpBypass());
                res.set("users", users);
                res.set("documents", documents);
                res.set("loans", loans);
                res.set("services", services);
                res.set("queries", queries);
                res.set("transactions", transactions);
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson(e.getMessage()));
            }
        }
    }

    private static class DocumentDownloadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String docIdStr = getQueryParam(query, "documentId");
            if (docIdStr == null) {
                sendJsonResponse(exchange, 400, errorJson("Missing documentId"));
                return;
            }

            try {
                int docId = Integer.parseInt(docIdStr);
                byte[] content = DocumentService.getDocumentContent(docId);
                DocumentService.DocumentInfo info = DocumentService.getDocumentInfo(docId);

                if (content == null || info == null) {
                    sendJsonResponse(exchange, 404, errorJson("Document file not found"));
                    return;
                }

                String mime = info.mimeType != null ? info.mimeType : "application/octet-stream";
                exchange.getResponseHeaders().set("Content-Type", mime);
                exchange.getResponseHeaders().set("Content-Disposition", "inline; filename=\"" + info.fileName + "\"");
                exchange.sendResponseHeaders(200, content.length);
                OutputStream os = exchange.getResponseBody();
                os.write(content);
                os.close();
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Failed to download document: " + e.getMessage()));
            }
        }
    }

    private static class AdminActionHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String action = body.get("action");

            try {
                if ("TOGGLE_USER_OTP_BYPASS".equalsIgnoreCase(action)) {
                    String targetUser = body.get("userId");
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement("UPDATE users SET otp_bypass = NOT otp_bypass WHERE user_id = ?")) {
                        stmt.setString(1, targetUser);
                        stmt.executeUpdate();
                    }
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Toggled OTP Bypass for user: " + targetUser);
                    sendJsonResponse(exchange, 200, res);
                } else if ("TOGGLE_GLOBAL_OTP_BYPASS".equalsIgnoreCase(action)) {
                    boolean current = isGlobalOtpBypass();
                    setGlobalOtpBypass(!current);
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("globalBypass", !current);
                    res.put("message", "Global OTP Bypass set to " + (!current ? "ON" : "OFF"));
                    sendJsonResponse(exchange, 200, res);
                } else if ("APPROVE_LOAN".equalsIgnoreCase(action)) {
                    int loanId = Integer.parseInt(body.get("loanId"));
                    LoanService.approveLoan(loanId, "admin", "Approved via Online Web Portal");
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Loan #" + loanId + " approved!");
                    sendJsonResponse(exchange, 200, res);
                } else if ("REJECT_LOAN".equalsIgnoreCase(action)) {
                    int loanId = Integer.parseInt(body.get("loanId"));
                    LoanService.rejectLoan(loanId, "admin", "Rejected via Online Web Portal");
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Loan #" + loanId + " rejected.");
                    sendJsonResponse(exchange, 200, res);
                } else if ("APPROVE_SERVICE".equalsIgnoreCase(action)) {
                    int reqId = Integer.parseInt(body.get("requestId"));
                    BankingServicePortalService.approveRequest(reqId, "admin", "Approved via Online Web Portal");
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Service request #" + reqId + " approved!");
                    sendJsonResponse(exchange, 200, res);
                } else if ("REJECT_SERVICE".equalsIgnoreCase(action)) {
                    int reqId = Integer.parseInt(body.get("requestId"));
                    BankingServicePortalService.rejectRequest(reqId, "admin", "Rejected via Online Web Portal");
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Service request #" + reqId + " rejected.");
                    sendJsonResponse(exchange, 200, res);
                } else if ("RESOLVE_QUERY".equalsIgnoreCase(action)) {
                    int qId = Integer.parseInt(body.get("queryId"));
                    String note = body.getOrDefault("resolution", "Resolved by Admin via Web Portal");
                    CustomerQueryService.resolveQuery(qId, "admin", note);
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Support Query #" + qId + " resolved!");
                    sendJsonResponse(exchange, 200, res);
                } else if ("UPDATE_USER_BALANCE".equalsIgnoreCase(action)) {
                    String targetUser = body.get("userId");
                    double newBalance = Double.parseDouble(body.get("newBalance"));
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement("UPDATE users SET balance = ? WHERE user_id = ?")) {
                        stmt.setDouble(1, newBalance);
                        stmt.setString(2, targetUser);
                        stmt.executeUpdate();
                    }
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Updated balance for " + targetUser + " to ₹" + newBalance);
                    sendJsonResponse(exchange, 200, res);
                } else {
                    sendJsonResponse(exchange, 400, errorJson("Unknown admin action"));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Admin action error: " + e.getMessage()));
            }
        }
    }

    private static class QuickActionHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String action = body.get("action");
            String emailOrUser = body.get("emailOrUser");
            String details = body.get("details");

            try {
                if ("FORGOT_USERNAME".equalsIgnoreCase(action)) {
                    if (emailOrUser == null || emailOrUser.isEmpty()) {
                        sendJsonResponse(exchange, 400, errorJson("Please provide your registered email address."));
                        return;
                    }
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement("SELECT user_id FROM users WHERE email = ?")) {
                        stmt.setString(1, emailOrUser);
                        ResultSet rs = stmt.executeQuery();
                        if (rs.next()) {
                            String foundId = rs.getString("user_id");
                            new Thread(() -> EmailService.sendTransactionEmailAsync(emailOrUser, "SOUND Net-Banking — Your User ID Recovery", 
                                "Dear Customer,\n\nYour registered SOUND Net-Banking User ID is: " + foundId + "\n\nRegards,\nSOUND Net-Banking Security Team")).start();
                            ObjectNode res = mapper.createObjectNode();
                            res.put("success", true);
                            res.put("message", "Your User ID has been dispatched to " + emailOrUser);
                            sendJsonResponse(exchange, 200, res);
                        } else {
                            sendJsonResponse(exchange, 404, errorJson("No account found matching email: " + emailOrUser));
                        }
                    }
                } else if ("FORGOT_PASSWORD".equalsIgnoreCase(action)) {
                    if (emailOrUser == null || emailOrUser.isEmpty()) {
                        sendJsonResponse(exchange, 400, errorJson("Please provide your registered User ID or Email."));
                        return;
                    }
                    CustomerQueryService.submitQuery("SYSTEM", "Password Reset Request", "User ID/Email: " + emailOrUser + " | Note: " + (details != null ? details : "Password reset requested via Web"));
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Password recovery instructions logged and sent to your registered email.");
                    sendJsonResponse(exchange, 200, res);
                } else if ("LOCK_USER".equalsIgnoreCase(action)) {
                    if (emailOrUser == null || emailOrUser.isEmpty()) {
                        sendJsonResponse(exchange, 400, errorJson("Please provide your User ID to lock account."));
                        return;
                    }
                    CustomerQueryService.submitQuery(emailOrUser, "URGENT — Account Lock Request", "User requested emergency account lock via Net-Banking portal. Reason: " + (details != null ? details : "Security precaution"));
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Emergency Account Lock request submitted! High priority ticket raised for Admin review.");
                    sendJsonResponse(exchange, 200, res);
                } else {
                    // Phishing / Unauthorized / Cyber Fraud report
                    String user = (emailOrUser != null && !emailOrUser.isEmpty()) ? emailOrUser : "GUEST";
                    CustomerQueryService.submitQuery(user, "SECURITY ALERT — " + (action != null ? action : "Report"), "Details: " + (details != null ? details : "No details provided"));
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Security incident report logged successfully. Our Cyber Incident Cell is investigating.");
                    sendJsonResponse(exchange, 200, res);
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Action failed: " + e.getMessage()));
            }
        }
    }

    private static boolean isGlobalOtpBypass() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT setting_value FROM system_settings WHERE setting_key = 'GLOBAL_OTP_BYPASS'")) {
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return "TRUE".equalsIgnoreCase(rs.getString("setting_value"));
            }
        } catch (SQLException ignored) {}
        return false;
    }

    private static void setGlobalOtpBypass(boolean enabled) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("MERGE INTO system_settings (setting_key, setting_value) KEY(setting_key) VALUES ('GLOBAL_OTP_BYPASS', ?)")) {
            stmt.setString(1, enabled ? "TRUE" : "FALSE");
            stmt.executeUpdate();
        } catch (SQLException ignored) {}
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> parseJsonBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        String bodyStr = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        if (bodyStr.isEmpty()) return Collections.emptyMap();
        try {
            return mapper.readValue(bodyStr, Map.class);
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    private static String getQueryParam(String query, String param) {
        if (query == null) return null;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2 && kv[0].equalsIgnoreCase(param)) {
                return kv[1];
            }
        }
        return null;
    }

    private static ObjectNode errorJson(String message) {
        ObjectNode res = mapper.createObjectNode();
        res.put("success", false);
        res.put("error", message);
        return res;
    }

    private static HttpHandler corsWrapper(HttpHandler handler) {
        return exchange -> {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            handler.handle(exchange);
        };
    }

    private static String executeRobustTransfer(String fromUserId, String recipientInput, double amount,
                                                String channel, String ref, String remarks) throws Exception {
        if (fromUserId == null || fromUserId.trim().isEmpty()) {
            throw new IllegalArgumentException("User session invalid. Please log in.");
        }
        if (recipientInput == null || recipientInput.trim().isEmpty()) {
            throw new IllegalArgumentException("Recipient account, UPI ID, or phone is required.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Transfer amount must be greater than zero.");
        }

        String recipient = recipientInput.trim();
        String normalizedChannel = (channel == null || channel.trim().isEmpty()) ? "TRANSFER" : channel.trim().toUpperCase(Locale.ROOT);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Fetch sender info
                String senderAccount = null;
                double senderBalance = 0;
                String senderEmail = null;
                try (PreparedStatement sStmt = conn.prepareStatement(
                        "SELECT account_number, balance, email FROM users WHERE user_id = ? FOR UPDATE")) {
                    sStmt.setString(1, fromUserId);
                    try (ResultSet rs = sStmt.executeQuery()) {
                        if (rs.next()) {
                            senderAccount = rs.getString("account_number");
                            senderBalance = rs.getDouble("balance");
                            senderEmail = rs.getString("email");
                        }
                    }
                }

                if (senderAccount == null) {
                    throw new IllegalStateException("Sender account not found.");
                }

                if (senderBalance < amount) {
                    throw new IllegalStateException("Insufficient balance. Available: ₹" + String.format("%.2f", senderBalance));
                }

                // 2. Resolve recipient: check if recipient is an internal user
                String receiverUserId = null;
                String receiverAccount = null;
                String receiverEmail = null;
                double receiverBalance = 0;

                try (PreparedStatement rStmt = conn.prepareStatement(
                        "SELECT user_id, account_number, balance, email FROM users WHERE account_number = ? OR LOWER(upi_id) = ? OR phone = ? OR user_id = ? OR debit_card = ? FOR UPDATE")) {
                    rStmt.setString(1, recipient);
                    rStmt.setString(2, recipient.toLowerCase(Locale.ROOT));
                    rStmt.setString(3, recipient);
                    rStmt.setString(4, recipient);
                    rStmt.setString(5, recipient);
                    try (ResultSet rs = rStmt.executeQuery()) {
                        if (rs.next()) {
                            receiverUserId = rs.getString("user_id");
                            receiverAccount = rs.getString("account_number");
                            receiverBalance = rs.getDouble("balance");
                            receiverEmail = rs.getString("email");
                        }
                    }
                }

                if (receiverUserId != null && fromUserId.equalsIgnoreCase(receiverUserId)) {
                    throw new IllegalStateException("Self-transfer to the same account is not permitted.");
                }

                // 3. Deduct from sender
                try (PreparedStatement debit = conn.prepareStatement(
                        "UPDATE users SET balance = balance - ? WHERE user_id = ?")) {
                    debit.setDouble(1, amount);
                    debit.setString(2, fromUserId);
                    debit.executeUpdate();
                }

                // 4. If internal recipient, credit recipient
                if (receiverUserId != null) {
                    try (PreparedStatement credit = conn.prepareStatement(
                            "UPDATE users SET balance = balance + ? WHERE user_id = ?")) {
                        credit.setDouble(1, amount);
                        credit.setString(2, receiverUserId);
                        credit.executeUpdate();
                    }
                }

                // 5. Generate transaction ID and insert record
                String txnNo = "TXN" + System.currentTimeMillis() + (1000 + new java.util.Random().nextInt(9000));
                String targetAccount = receiverAccount != null ? receiverAccount : recipient;
                try (PreparedStatement txn = conn.prepareStatement(
                        "INSERT INTO account_transactions (transaction_no, from_user_id, from_account_number, to_user_id, to_account_number, channel, reference_value, amount, remarks, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'SUCCESS')")) {
                    txn.setString(1, txnNo);
                    txn.setString(2, fromUserId);
                    txn.setString(3, senderAccount);
                    txn.setString(4, receiverUserId != null ? receiverUserId : "EXT_USER");
                    txn.setString(5, targetAccount);
                    txn.setString(6, normalizedChannel);
                    txn.setString(7, ref);
                    txn.setDouble(8, amount);
                    txn.setString(9, (remarks == null || remarks.trim().isEmpty()) ? "Funds Transfer" : remarks.trim());
                    txn.executeUpdate();
                }

                conn.commit();

                // 6. Send async alerts
                double senderNewBal = senderBalance - amount;
                double receiverNewBal = receiverBalance + amount;
                String debitRemarks = "Transfer to " + targetAccount + (remarks == null || remarks.trim().isEmpty() ? "" : (" (" + remarks.trim() + ")"));
                if (senderEmail != null && !senderEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(senderEmail.trim())) {
                    bank.service.EmailService.sendDebitAlertEmailAsync(
                        senderEmail.trim(), fromUserId, senderAccount, amount, senderNewBal, normalizedChannel, debitRemarks
                    );
                }
                if (receiverEmail != null && !receiverEmail.trim().isEmpty() && !"N/A".equalsIgnoreCase(receiverEmail.trim())) {
                    String creditRemarks = "Transfer from " + senderAccount + (remarks == null || remarks.trim().isEmpty() ? "" : (" (" + remarks.trim() + ")"));
                    bank.service.EmailService.sendCreditAlertEmailAsync(
                        receiverEmail.trim(), receiverUserId, receiverAccount, amount, receiverNewBal, normalizedChannel, creditRemarks
                    );
                }

                return txnNo;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, com.fasterxml.jackson.databind.JsonNode json) throws IOException {
        byte[] bytes = mapper.writeValueAsBytes(json);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }
}
