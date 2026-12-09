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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
        server.createContext("/api/customer/document/upload", corsWrapper(new CustomerDocumentUploadHandler()));
        server.createContext("/api/customer/documents", corsWrapper(new CustomerDocumentsListHandler()));
        server.createContext("/api/quick-action", corsWrapper(new QuickActionHandler()));
        server.createContext("/api/logout", corsWrapper(new LogoutHandler()));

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

    private static String normalizeAadhaar(String value) {
        if (value == null) return "";
        return value.replaceAll("\\D", "");
    }

    private static String normalizeEmailForStorage(String rawEmail) {
        if (rawEmail == null) {
            return "not available";
        }

        String normalized = rawEmail.trim();
        if (normalized.isEmpty() || "N/A".equalsIgnoreCase(normalized) || "not available".equalsIgnoreCase(normalized)) {
            return "not available";
        }

        if (normalized.contains("@") && normalized.indexOf('@') > 0 && normalized.indexOf('@') < normalized.length() - 1) {
            return normalized.toLowerCase(Locale.ROOT);
        }

        return "not available";
    }

    private static String buildUpiId(String phoneValue) {
        if (phoneValue == null) {
            return "not available";
        }

        String digits = phoneValue.replaceAll("\\D", "");
        if (digits.length() == 10) {
            return digits + "@upi";
        }

        return "not available";
    }

    private static String generateDefaultPassword(String fullName, String dob) {
        String baseName = (fullName == null ? "" : fullName.trim());
        String firstName = baseName.isEmpty() ? "USER" : baseName.split("\\s+")[0];
        String prefix = firstName.replaceAll("[^A-Za-z]", "").toUpperCase();
        if (prefix.length() > 4) prefix = prefix.substring(0, 4);
        if (prefix.length() < 4) {
            prefix = String.format("%-4s", prefix).replace(' ', 'X');
        }

        String year = "";
        Matcher m = Pattern.compile("(\\d{4})").matcher(dob == null ? "" : dob);
        if (m.find()) {
            year = m.group(1);
        }
        if (year.isEmpty()) {
            year = "2006";
        }

        return prefix + "@" + year;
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
                 PreparedStatement stmt = conn.prepareStatement(
                     "SELECT user_id, email, otp_bypass, otp_login_disabled, is_restricted FROM users WHERE (LOWER(user_id) = LOWER(?) OR LOWER(email) = LOWER(?)) AND password = ?")) {
                stmt.setString(1, userId.trim());
                stmt.setString(2, userId.trim());
                stmt.setString(3, password);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    String resolvedUserId = rs.getString("user_id");
                    boolean isRestricted = rs.getBoolean("is_restricted");
                    if (isRestricted) {
                        sendJsonResponse(exchange, 403, errorJson("Access Restricted: Your account has been temporarily restricted by bank administration. Please contact support."));
                        return;
                    }
                    String email = rs.getString("email");
                    boolean userOtpBypass = rs.getBoolean("otp_bypass");
                    boolean otpLoginDisabled = rs.getBoolean("otp_login_disabled");
                    boolean globalBypass = isGlobalOtpBypass();

                    if (otpLoginDisabled || userOtpBypass || globalBypass) {
                        String clientIp = exchange.getRemoteAddress() != null ? exchange.getRemoteAddress().getAddress().getHostAddress() : "127.0.0.1";
                        recordCustomerSession(resolvedUserId, "LOGIN", clientIp);
                        ObjectNode res = mapper.createObjectNode();
                        res.put("success", true);
                        res.put("isAdmin", false);
                        res.put("userId", resolvedUserId);
                        res.put("otpRequired", false);
                        sendJsonResponse(exchange, 200, res);
                    } else {
                        String otp = EmailService.generateOtp();
                        activeOtps.put(resolvedUserId, otp);
                        final String userEmail = email;
                        final String uId = resolvedUserId;
                        final String otpVal = otp;
                        new Thread(() -> EmailService.sendLoginOtpEmail(userEmail, uId, otpVal)).start();

                        ObjectNode res = mapper.createObjectNode();
                        res.put("success", true);
                        res.put("otpRequired", true);
                        res.put("userId", resolvedUserId);
                        res.put("message", "A secure passcode has been dispatched.");
                        sendJsonResponse(exchange, 200, res);
                    }
                } else {
                    sendJsonResponse(exchange, 401, errorJson("Invalid User ID / Email or Password."));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Server error: " + e.getMessage()));
            }
        }
    }

    private static void recordCustomerSession(String userId, String action, String ip) {
        if ("admin".equalsIgnoreCase(userId)) return;
        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean isLogin = "LOGIN".equalsIgnoreCase(action);
            String updSql = isLogin
                ? "UPDATE users SET is_online = TRUE, last_login_time = CURRENT_TIMESTAMP WHERE user_id = ?"
                : "UPDATE users SET is_online = FALSE, last_logout_time = CURRENT_TIMESTAMP WHERE user_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(updSql)) {
                stmt.setString(1, userId);
                stmt.executeUpdate();
            }

            String userName = userId;
            try (PreparedStatement uStmt = conn.prepareStatement("SELECT first_name, last_name FROM users WHERE user_id = ?")) {
                uStmt.setString(1, userId);
                try (ResultSet rs = uStmt.executeQuery()) {
                    if (rs.next()) {
                        String fn = rs.getString("first_name");
                        String ln = rs.getString("last_name");
                        userName = ((fn != null ? fn : "") + " " + (ln != null ? ln : "")).trim();
                        if (userName.isEmpty()) userName = userId;
                    }
                }
            }

            try (PreparedStatement logStmt = conn.prepareStatement(
                "INSERT INTO customer_login_logs (user_id, user_name, action, ip_address, status) VALUES (?, ?, ?, ?, 'SUCCESS')")) {
                logStmt.setString(1, userId);
                logStmt.setString(2, userName);
                logStmt.setString(3, action);
                logStmt.setString(4, ip != null ? ip : "127.0.0.1");
                logStmt.executeUpdate();
            }
        } catch (Exception e) {
            System.err.println("Notice: Failed to record customer session log: " + e.getMessage());
        }
    }

    private static class LogoutHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            if (userId != null && !userId.trim().isEmpty()) {
                String ip = exchange.getRemoteAddress() != null ? exchange.getRemoteAddress().getAddress().getHostAddress() : "127.0.0.1";
                recordCustomerSession(userId.trim(), "LOGOUT", ip);
            }
            ObjectNode res = mapper.createObjectNode();
            res.put("success", true);
            res.put("message", "User session logged out successfully.");
            sendJsonResponse(exchange, 200, res);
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

            if (name == null || aadhaar == null) {
                sendJsonResponse(exchange, 400, errorJson("Missing required account registration fields."));
                return;
            }

            String normalizedAadhaar = normalizeAadhaar(aadhaar);
            if (normalizedAadhaar.length() != 12) {
                sendJsonResponse(exchange, 400, errorJson("Aadhaar number must contain 12 digits."));
                return;
            }

            userId = normalizedAadhaar;
            if (password == null || password.trim().isEmpty()) {
                password = generateDefaultPassword(name, dob);
            }

            String accountNumber = "1000" + String.format("%06d", new Random().nextInt(1000000));
            String debitCardNumber = "4532" + String.format("%04d%04d%04d", new Random().nextInt(10000), new Random().nextInt(10000), new Random().nextInt(10000));
            String cvv = String.format("%03d", new Random().nextInt(1000));
            String cardExpiry = String.format("%02d/%02d", new Random().nextInt(12) + 1, (Calendar.getInstance().get(Calendar.YEAR) % 100) + 5);
            String phoneVal = (phone != null && phone.matches("\\d{10}")) ? phone : "N/A";
            String upiId = buildUpiId(phoneVal);
            String normalizedEmail = normalizeEmailForStorage(email);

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

                if (!"not available".equalsIgnoreCase(normalizedEmail)) {
                    emailCheckStmt.setString(1, normalizedEmail);
                    if (emailCheckStmt.executeQuery().next()) {
                        sendJsonResponse(exchange, 400, errorJson("Email address is already registered."));
                        return;
                    }
                }

                stmt.setString(1, userId);
                stmt.setString(2, password);
                stmt.setString(3, firstName);
                stmt.setString(4, lastName);
                stmt.setString(5, normalizedAadhaar);
                stmt.setString(6, normalizedEmail);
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
                final String userEmail = "not available".equalsIgnoreCase(normalizedEmail) ? null : normalizedEmail;
                final String uId = userId;
                final String accNo = accountNumber;
                final String uName = name;
                final String uPass = password;
                final String uUpi = upiId;
                if (userEmail != null && userEmail.contains("@")) {
                    new Thread(() -> EmailService.sendAccountCreationEmailAsync(userEmail, uId, accNo, uName, uPass, uUpi)).start();
                }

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
                String clientIp = exchange.getRemoteAddress() != null ? exchange.getRemoteAddress().getAddress().getHostAddress() : "127.0.0.1";
                recordCustomerSession(userId, "LOGIN", clientIp);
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
                     PreparedStatement stmt = conn.prepareStatement("SELECT email, otp_login_disabled FROM users WHERE user_id = ?")) {
                    stmt.setString(1, targetUserId);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        targetEmail = rs.getString("email");
                        if (rs.getBoolean("otp_login_disabled")) {
                            sendJsonResponse(exchange, 403, errorJson("OTP login is disabled for this account by bank administration."));
                            return;
                        }
                    }
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Database error: " + e.getMessage()));
                    return;
                }
            }

            if ((targetEmail == null || targetEmail.trim().isEmpty()) && emailInput != null && !emailInput.trim().isEmpty()) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("SELECT user_id, email, otp_login_disabled FROM users WHERE email = ? OR user_id = ?")) {
                    stmt.setString(1, emailInput.trim());
                    stmt.setString(2, emailInput.trim());
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        targetUserId = rs.getString("user_id");
                        targetEmail = rs.getString("email");
                        if (rs.getBoolean("otp_login_disabled")) {
                            sendJsonResponse(exchange, 403, errorJson("OTP login is disabled for this account by bank administration."));
                            return;
                        }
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
                // Pre-authorization Fraud Detection check
                bank.service.FraudDetectionService.FraudAssessment fa =
                    bank.service.FraudDetectionService.evaluateTransaction(userId, amount, recipient, channel);
                if (!fa.allowed) {
                    sendJsonResponse(exchange, 403, errorJson("Transaction Declined by Fraud Detection Engine: " + fa.riskReason));
                    return;
                }

                String ref = channel.toUpperCase(Locale.ROOT) + "-ONLINE-" + System.currentTimeMillis();
                String txnNo = executeRobustTransfer(userId, recipient, amount, channel, ref, remarks);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("transactionNo", txnNo);
                res.put("message", "Payment of ₹" + String.format("%.2f", amount) + " completed successfully!");
                res.put("riskLevel", fa.riskLevel.name());
                res.put("riskScore", fa.riskScore);
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class SaveHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                String userId = getQueryParam(query, "userId");
                if (userId == null) {
                    sendJsonResponse(exchange, 400, errorJson("Missing userId parameter"));
                    return;
                }
                try {
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);

                    // 1. Fixed Deposits
                    ArrayNode fdArray = mapper.createArrayNode();
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement(
                             "SELECT fd_id, deposit_amount, interest_rate, tenure_months, maturity_amount, status, created_at FROM fd_accounts WHERE user_id = ? ORDER BY created_at DESC")) {
                        stmt.setString(1, userId);
                        ResultSet rs = stmt.executeQuery();
                        while (rs.next()) {
                            ObjectNode f = mapper.createObjectNode();
                            f.put("id", rs.getInt("fd_id"));
                            f.put("amount", rs.getDouble("deposit_amount"));
                            f.put("rate", rs.getDouble("interest_rate"));
                            f.put("tenureMonths", rs.getInt("tenure_months"));
                            f.put("maturityAmount", rs.getDouble("maturity_amount"));
                            f.put("status", rs.getString("status"));
                            f.put("createdAt", rs.getString("created_at"));
                            fdArray.add(f);
                        }
                    }
                    res.set("fds", fdArray);

                    // 2. Recurring Deposits
                    ArrayNode rdArray = mapper.createArrayNode();
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement(
                             "SELECT rd_id, monthly_deposit, interest_rate, tenure_months, estimated_maturity, status, opened_at FROM rd_accounts WHERE user_id = ? ORDER BY opened_at DESC")) {
                        stmt.setString(1, userId);
                        ResultSet rs = stmt.executeQuery();
                        while (rs.next()) {
                            ObjectNode r = mapper.createObjectNode();
                            r.put("id", rs.getInt("rd_id"));
                            r.put("monthlyDeposit", rs.getDouble("monthly_deposit"));
                            r.put("rate", rs.getDouble("interest_rate"));
                            r.put("tenureMonths", rs.getInt("tenure_months"));
                            r.put("estimatedMaturity", rs.getDouble("estimated_maturity"));
                            r.put("status", rs.getString("status"));
                            r.put("openedAt", rs.getString("opened_at"));
                            rdArray.add(r);
                        }
                    }
                    res.set("rds", rdArray);

                    // 3. Safety Locker
                    try {
                        LockerService.LockerInfo locker = LockerService.getLocker(userId);
                        if (locker != null) {
                            ObjectNode l = mapper.createObjectNode();
                            l.put("lockerId", locker.lockerId);
                            l.put("lockerNumber", locker.lockerNumber);
                            l.put("lockerType", locker.lockerType);
                            l.put("annualFee", locker.annualFee);
                            l.put("status", locker.status);
                            res.set("locker", l);
                        } else {
                            res.set("locker", null);
                        }
                    } catch (Exception ignored) {
                        res.set("locker", null);
                    }

                    sendJsonResponse(exchange, 200, res);
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Error retrieving savings: " + e.getMessage()));
                }
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("GET or POST required"));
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
                        try (PreparedStatement check = conn.prepareStatement("SELECT balance, account_number FROM users WHERE user_id = ? FOR UPDATE")) {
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
                        res.put("message", "Fixed Deposit of ₹" + String.format("%.2f", amount) + " opened successfully!");
                        sendJsonResponse(exchange, 200, res);
                    }
                } else if ("OPEN_RD".equalsIgnoreCase(action)) {
                    String amtStr = body.get("monthlyDeposit") != null ? body.get("monthlyDeposit") : body.get("amount");
                    double monthlyDeposit = Double.parseDouble(amtStr);
                    int tenureMonths = Integer.parseInt(body.get("tenureMonths"));
                    double rate = 6.8;
                    double totalDeposit = monthlyDeposit * tenureMonths;
                    double estimatedMaturity = totalDeposit + (totalDeposit * (rate / 100.0) * (tenureMonths / 24.0));

                    try (Connection conn = DatabaseConnection.getConnection()) {
                        conn.setAutoCommit(false);
                        try (PreparedStatement check = conn.prepareStatement("SELECT balance FROM users WHERE user_id = ? FOR UPDATE")) {
                            check.setString(1, userId);
                            ResultSet rs = check.executeQuery();
                            if (!rs.next() || rs.getDouble("balance") < monthlyDeposit) {
                                conn.rollback();
                                sendJsonResponse(exchange, 400, errorJson("Insufficient balance for initial RD monthly deposit."));
                                return;
                            }
                        }
                        try (PreparedStatement ded = conn.prepareStatement("UPDATE users SET balance = balance - ? WHERE user_id = ?")) {
                            ded.setDouble(1, monthlyDeposit);
                            ded.setString(2, userId);
                            ded.executeUpdate();
                        }
                        try (PreparedStatement ins = conn.prepareStatement(
                            "INSERT INTO rd_accounts (user_id, monthly_deposit, tenure_months, interest_rate, estimated_maturity, status, opened_at) VALUES (?, ?, ?, ?, ?, 'ACTIVE', NOW())")) {
                            ins.setString(1, userId);
                            ins.setDouble(2, monthlyDeposit);
                            ins.setInt(3, tenureMonths);
                            ins.setDouble(4, rate);
                            ins.setDouble(5, estimatedMaturity);
                            ins.executeUpdate();
                        }
                        conn.commit();
                        ObjectNode res = mapper.createObjectNode();
                        res.put("success", true);
                        res.put("message", "Recurring Deposit (₹" + String.format("%.2f", monthlyDeposit) + "/mo for " + tenureMonths + " mos) registered successfully!");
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
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                String userId = getQueryParam(query, "userId");
                if (userId == null) {
                    sendJsonResponse(exchange, 400, errorJson("Missing userId parameter"));
                    return;
                }
                try {
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);

                    // Demat details
                    try {
                        DematTradingService.DematAccountInfo demat = DematTradingService.getActiveDematAccount(userId);
                        if (demat != null) {
                            ObjectNode d = mapper.createObjectNode();
                            d.put("dematId", demat.dematId);
                            d.put("accountNumber", demat.accountNumber);
                            d.put("dpId", demat.dpId);
                            d.put("boId", demat.boId);
                            d.put("brokerName", demat.brokerName);
                            d.put("openedAt", demat.openedAt == null ? "" : demat.openedAt.toString());
                            d.put("status", demat.status);
                            res.set("demat", d);
                            res.put("hasDemat", true);
                        } else {
                            res.set("demat", null);
                            res.put("hasDemat", false);
                        }
                    } catch (Exception e) {
                        res.set("demat", null);
                        res.put("hasDemat", false);
                    }

                    // Stock quotes
                    ArrayNode quotesArr = mapper.createArrayNode();
                    List<StockMarketService.StockQuote> quotes = StockMarketService.getAllQuotes();
                    for (StockMarketService.StockQuote q : quotes) {
                        ObjectNode o = mapper.createObjectNode();
                        o.put("symbol", q.symbol);
                        o.put("company", q.company);
                        o.put("price", q.marketPrice);
                        quotesArr.add(o);
                    }
                    res.set("quotes", quotesArr);

                    // Trade History
                    ArrayNode tradesArr = mapper.createArrayNode();
                    try {
                        List<DematTradingService.DematTrade> trades = DematTradingService.getTradeHistory(userId);
                        for (DematTradingService.DematTrade t : trades) {
                            ObjectNode to = mapper.createObjectNode();
                            to.put("tradeId", t.tradeId);
                            to.put("tradeType", t.tradeType);
                            to.put("symbol", t.symbol);
                            to.put("quantity", t.quantity);
                            to.put("price", t.price);
                            to.put("totalAmount", t.totalAmount);
                            to.put("status", t.status);
                            to.put("createdAt", t.createdAt == null ? "" : t.createdAt.toString());
                            tradesArr.add(to);
                        }
                    } catch (Exception ignored) {}
                    res.set("trades", tradesArr);

                    sendJsonResponse(exchange, 200, res);
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Error loading investment data: " + e.getMessage()));
                }
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("GET or POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String action = body.get("action"); // ACTIVATE_DEMAT, TRADE, SIP

            try {
                if ("ACTIVATE_DEMAT".equalsIgnoreCase(action)) {
                    String nominee = body.getOrDefault("nominee", "Self");
                    String exp = body.getOrDefault("experienceYears", "1");
                    String details = "nominee=" + nominee + ";experienceYears=" + exp + ";source=WebPortal";
                    BankingServicePortalService.submitServiceRequest(userId, "DEMAT_ACCOUNT", details);
                    
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Demat Account activation request submitted successfully. It will be verified and activated instantly!");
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
                } else if ("SIP".equalsIgnoreCase(action)) {
                    String fundName = body.getOrDefault("fundName", "SOUND Bluechip Nifty Index Fund");
                    String monthlyAmtStr = body.getOrDefault("monthlyAmount", "2000");
                    String details = "fund=" + fundName + ";monthlyAmount=" + monthlyAmtStr + ";source=WebPortal";
                    BankingServicePortalService.submitServiceRequest(userId, "MUTUAL_FUND_SIP", details);
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Mutual Fund SIP of ₹" + monthlyAmtStr + "/mo in '" + fundName + "' started successfully!");
                    sendJsonResponse(exchange, 200, res);
                } else {
                    sendJsonResponse(exchange, 400, errorJson("Unknown invest action: " + action));
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class BorrowHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                String userId = getQueryParam(query, "userId");
                if (userId == null) {
                    sendJsonResponse(exchange, 400, errorJson("Missing userId parameter"));
                    return;
                }
                try {
                    List<LoanService.LoanApplication> list = LoanService.getLoanHistoryForUser(userId);
                    ArrayNode arr = mapper.createArrayNode();
                    for (LoanService.LoanApplication l : list) {
                        ObjectNode node = mapper.createObjectNode();
                        node.put("loanId", l.loanId);
                        node.put("loanType", l.loanType);
                        node.put("amount", l.loanAmount);
                        node.put("tenureMonths", l.tenureMonths);
                        node.put("interestRate", l.interestRate);
                        node.put("purpose", l.purpose);
                        node.put("documentName", l.loanDocumentName == null ? "" : l.loanDocumentName);
                        node.put("status", l.status);
                        node.put("adminRemarks", l.adminRemarks == null ? "" : l.adminRemarks);
                        node.put("requestedAt", l.requestedAt == null ? "" : l.requestedAt.toString());
                        node.put("processedAt", l.processedAt == null ? "" : l.processedAt.toString());
                        arr.add(node);
                    }
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.set("loans", arr);
                    sendJsonResponse(exchange, 200, res);
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Error retrieving loans: " + e.getMessage()));
                }
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("GET or POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String loanType = body.get("loanType");
            String amtStr = body.get("amount");
            String tenureStr = body.get("tenureMonths");
            String purpose = body.getOrDefault("purpose", "Personal/Business financing");
            String fileName = body.getOrDefault("fileName", "loan_application_doc.pdf");
            String base64Data = body.get("fileBase64");

            if (userId == null || loanType == null || amtStr == null || tenureStr == null) {
                sendJsonResponse(exchange, 400, errorJson("Missing required loan parameters."));
                return;
            }

            double amount;
            int tenure;
            try {
                amount = Double.parseDouble(amtStr);
                tenure = Integer.parseInt(tenureStr);
            } catch (NumberFormatException nfe) {
                sendJsonResponse(exchange, 400, errorJson("Invalid numeric amount or tenure."));
                return;
            }

            try {
                byte[] docBytes = null;
                if (base64Data != null && !base64Data.trim().isEmpty()) {
                    if (base64Data.contains(",")) {
                        base64Data = base64Data.substring(base64Data.indexOf(",") + 1);
                    }
                    docBytes = Base64.getDecoder().decode(base64Data.trim());
                } else {
                    docBytes = ("Standard loan declaration document for " + userId).getBytes(StandardCharsets.UTF_8);
                }

                LoanService.submitLoanApplicationWithDoc(userId, loanType, amount, tenure, purpose, fileName, docBytes);
                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("message", "Loan Application for ₹" + String.format("%.2f", amount) + " submitted with document '" + fileName + "' successfully.");
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, errorJson(e.getMessage()));
            }
        }
    }

    private static class ServicesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                String userId = getQueryParam(query, "userId");
                try {
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);

                    // 1. Catalog
                    ArrayNode catalogArr = mapper.createArrayNode();
                    List<BankingServicePortalService.ServiceDefinition> cat = BankingServicePortalService.getServiceCatalog();
                    for (BankingServicePortalService.ServiceDefinition s : cat) {
                        ObjectNode item = mapper.createObjectNode();
                        item.put("code", s.code);
                        item.put("name", s.name);
                        item.put("description", s.description);
                        catalogArr.add(item);
                    }
                    res.set("catalog", catalogArr);

                    // 2. User's submitted requests
                    if (userId != null) {
                        ArrayNode reqArr = mapper.createArrayNode();
                        List<BankingServicePortalService.ServiceRequest> reqs = BankingServicePortalService.getRequestsByUser(userId);
                        for (BankingServicePortalService.ServiceRequest r : reqs) {
                            ObjectNode ro = mapper.createObjectNode();
                            ro.put("requestId", r.requestId);
                            ro.put("serviceCode", r.serviceCode);
                            ro.put("serviceName", r.serviceName);
                            ro.put("requestDetails", r.requestDetails);
                            ro.put("status", r.status);
                            ro.put("adminRemarks", r.adminRemarks == null ? "" : r.adminRemarks);
                            ro.put("requestedAt", r.requestedAt == null ? "" : r.requestedAt.toString());
                            ro.put("processedAt", r.processedAt == null ? "" : r.processedAt.toString());
                            reqArr.add(ro);
                        }
                        res.set("requests", reqArr);

                        // 3. User's active services
                        ArrayNode activeArr = mapper.createArrayNode();
                        List<BankingServicePortalService.ActiveService> acts = BankingServicePortalService.getActiveServicesForUser(userId);
                        for (BankingServicePortalService.ActiveService a : acts) {
                            ObjectNode ao = mapper.createObjectNode();
                            ao.put("serviceCode", a.serviceCode);
                            ao.put("serviceName", a.serviceName);
                            ao.put("metadata", a.metadata == null ? "" : a.metadata);
                            ao.put("activatedAt", a.activatedAt == null ? "" : a.activatedAt.toString());
                            ao.put("status", a.status);
                            activeArr.add(ao);
                        }
                        res.set("activeServices", activeArr);

                        // 4. Personalized offers / recommendations
                        ArrayNode offersArr = mapper.createArrayNode();
                        List<BankingServicePortalService.PersonalizedOffer> offers = BankingServicePortalService.getPersonalizedOffersForUser(userId);
                        for (BankingServicePortalService.PersonalizedOffer o : offers) {
                            ObjectNode oo = mapper.createObjectNode();
                            oo.put("id", o.id);
                            oo.put("title", o.title);
                            oo.put("badge", o.badge);
                            oo.put("description", o.description);
                            oo.put("benefit", o.benefit);
                            oo.put("recommendedAction", o.recommendedAction);
                            oo.put("targetServiceCode", o.targetServiceCode);
                            oo.put("eligible", o.eligible);
                            offersArr.add(oo);
                        }
                        res.set("personalizedOffers", offersArr);

                        // 5. Financial Health Profile & Wealth Planner
                        BankingServicePortalService.FinancialHealthProfile hp = BankingServicePortalService.getFinancialHealthProfile(userId);
                        ObjectNode healthObj = mapper.createObjectNode();
                        healthObj.put("savingsBalance", hp.savingsBalance);
                        healthObj.put("fdHoldings", hp.fdHoldings);
                        healthObj.put("rdHoldings", hp.rdHoldings);
                        healthObj.put("activeLoanDebt", hp.activeLoanDebt);
                        healthObj.put("totalNetWorth", hp.totalNetWorth);
                        healthObj.put("healthScore", hp.healthScore);
                        healthObj.put("healthTier", hp.healthTier);
                        healthObj.put("recommendedAction", hp.recommendedAction);
                        healthObj.put("monthlySavingsCapacity", hp.monthlySavingsCapacity);
                        healthObj.put("emergencyFundTarget", hp.emergencyFundTarget);
                        healthObj.put("emergencyFundGap", hp.emergencyFundGap);

                        ArrayNode tipsArr = mapper.createArrayNode();
                        for (String tip : hp.financialTips) {
                            tipsArr.add(tip);
                        }
                        healthObj.set("financialTips", tipsArr);
                        res.set("financialHealth", healthObj);
                    }

                    sendJsonResponse(exchange, 200, res);
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Error retrieving services: " + e.getMessage()));
                }
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("GET or POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String serviceName = body.getOrDefault("serviceCode", body.get("serviceName"));
            String details = body.getOrDefault("details", body.getOrDefault("requestDetails", "Online service request via Web Portal"));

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
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                String userId = getQueryParam(query, "userId");
                if (userId == null) {
                    sendJsonResponse(exchange, 400, errorJson("Missing userId parameter"));
                    return;
                }
                try {
                    List<CustomerQueryService.CustomerQuery> queries = CustomerQueryService.getQueriesByUser(userId);
                    ArrayNode arr = mapper.createArrayNode();
                    for (CustomerQueryService.CustomerQuery q : queries) {
                        ObjectNode o = mapper.createObjectNode();
                        o.put("queryId", q.queryId);
                        o.put("subject", q.subject);
                        o.put("queryText", q.queryText);
                        o.put("status", q.status);
                        o.put("resolutionText", q.resolutionText == null ? "" : q.resolutionText);
                        o.put("requestedAt", q.requestedAt == null ? "" : q.requestedAt.toString());
                        o.put("resolvedAt", q.resolvedAt == null ? "" : q.resolvedAt.toString());
                        arr.add(o);
                    }
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.set("queries", arr);
                    sendJsonResponse(exchange, 200, res);
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, errorJson("Error retrieving queries: " + e.getMessage()));
                }
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("GET or POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String subject = body.get("subject");
            String category = body.getOrDefault("category", "General");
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
                try (PreparedStatement stmt = conn.prepareStatement("SELECT user_id, first_name, last_name, email, phone, account_number, balance, aadhaar_number, otp_bypass, otp_login_disabled, locker_access_disabled, is_online, last_login_time, last_logout_time, is_restricted, account_status FROM users")) {
                    ResultSet rs = stmt.executeQuery();
                    while (rs.next()) {
                        ObjectNode u = mapper.createObjectNode();
                        u.put("userId", rs.getString("user_id"));
                        u.put("name", (rs.getString("first_name") != null ? rs.getString("first_name") : "") + " " + (rs.getString("last_name") != null ? rs.getString("last_name") : ""));
                        u.put("email", rs.getString("email"));
                        u.put("phone", rs.getString("phone"));
                        u.put("accountNumber", rs.getString("account_number"));
                        u.put("balance", rs.getDouble("balance"));
                        u.put("aadhaar", rs.getString("aadhaar_number"));
                        u.put("otpBypass", rs.getBoolean("otp_bypass"));
                        u.put("otpLoginDisabled", rs.getBoolean("otp_login_disabled"));
                        u.put("lockerAccessDisabled", rs.getBoolean("locker_access_disabled"));
                        u.put("isOnline", rs.getBoolean("is_online"));
                        u.put("isRestricted", rs.getBoolean("is_restricted"));
                        u.put("accountStatus", rs.getString("account_status") != null ? rs.getString("account_status") : (rs.getBoolean("is_restricted") ? "RESTRICTED" : "ACTIVE"));
                        u.put("lastLogin", rs.getTimestamp("last_login_time") != null ? rs.getTimestamp("last_login_time").toString() : "");
                        u.put("lastLogout", rs.getTimestamp("last_logout_time") != null ? rs.getTimestamp("last_logout_time").toString() : "");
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
                    ln.put("loanDocumentId", l.loanDocumentId != null ? l.loanDocumentId : 0);
                    ln.put("loanDocumentName", l.loanDocumentName != null ? l.loanDocumentName : "");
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

                // Customer Login/Logout Activity Logs
                ArrayNode loginLogs = mapper.createArrayNode();
                try (PreparedStatement logStmt = conn.prepareStatement(
                    "SELECT log_id, user_id, user_name, action, ip_address, status, timestamp FROM customer_login_logs ORDER BY timestamp DESC LIMIT 100")) {
                    ResultSet logRs = logStmt.executeQuery();
                    while (logRs.next()) {
                        ObjectNode l = mapper.createObjectNode();
                        l.put("logId", logRs.getInt("log_id"));
                        l.put("userId", logRs.getString("user_id"));
                        l.put("userName", logRs.getString("user_name"));
                        l.put("action", logRs.getString("action"));
                        l.put("ipAddress", logRs.getString("ip_address"));
                        l.put("status", logRs.getString("status"));
                        l.put("timestamp", logRs.getTimestamp("timestamp") != null ? logRs.getTimestamp("timestamp").toString() : "");
                        loginLogs.add(l);
                    }
                }

                // Real-time Fraud Alerts
                ArrayNode fraudAlerts = mapper.createArrayNode();
                List<bank.service.FraudDetectionService.FraudAlertRecord> faList =
                    bank.service.FraudDetectionService.getSystemFraudAlerts();
                for (bank.service.FraudDetectionService.FraudAlertRecord fa : faList) {
                    ObjectNode fo = mapper.createObjectNode();
                    fo.put("alertId", fa.alertId);
                    fo.put("userId", fa.userId);
                    fo.put("accountNumber", fa.accountNumber);
                    fo.put("type", fa.type);
                    fo.put("severity", fa.severity);
                    fo.put("description", fa.description);
                    fo.put("status", fa.status);
                    fo.put("timestamp", fa.timestamp);
                    fraudAlerts.add(fo);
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
                res.set("loginLogs", loginLogs);
                res.set("fraudAlerts", fraudAlerts);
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
                } else if ("DISABLE_USER_OTP_LOGIN".equalsIgnoreCase(action) || "ENABLE_USER_OTP_LOGIN".equalsIgnoreCase(action)) {
                    String targetUser = body.get("userId");
                    boolean disable = "DISABLE_USER_OTP_LOGIN".equalsIgnoreCase(action);
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement("UPDATE users SET otp_login_disabled = ? WHERE user_id = ?")) {
                        stmt.setBoolean(1, disable);
                        stmt.setString(2, targetUser);
                        stmt.executeUpdate();
                    }
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("otpLoginDisabled", disable);
                    res.put("message", disable ? "OTP login disabled for user: " + targetUser : "OTP login enabled for user: " + targetUser);
                    sendJsonResponse(exchange, 200, res);
                } else if ("DISABLE_USER_LOCKER_ACCESS".equalsIgnoreCase(action) || "ENABLE_USER_LOCKER_ACCESS".equalsIgnoreCase(action)) {
                    String targetUser = body.get("userId");
                    boolean disable = "DISABLE_USER_LOCKER_ACCESS".equalsIgnoreCase(action);
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement("UPDATE users SET locker_access_disabled = ? WHERE user_id = ?")) {
                        stmt.setBoolean(1, disable);
                        stmt.setString(2, targetUser);
                        stmt.executeUpdate();
                    }
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("lockerAccessDisabled", disable);
                    res.put("message", disable ? "Locker access disabled for user: " + targetUser : "Locker access restored for user: " + targetUser);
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
                } else if ("REQUEST_MORE_LOAN_INFO".equalsIgnoreCase(action)) {
                    int loanId = Integer.parseInt(body.get("loanId"));
                    String note = body.getOrDefault("remarks", "Bank requires additional supporting documents before final review.");
                    LoanService.requestMoreDocumentsForLoan(loanId, "admin", note);
                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Loan #" + loanId + " moved to additional document review.");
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
                } else if ("CREATE_CUSTOMER".equalsIgnoreCase(action)) {
                    String targetUser = body.get("userId");
                    String password = body.get("password");
                    String firstName = body.getOrDefault("firstName", "Customer");
                    String lastName = body.getOrDefault("lastName", "");
                    String email = body.get("email");
                    String phone = body.get("phone");
                    String aadhaar = body.get("aadhaar");
                    double initialBalance = 0.0;
                    try {
                        if (body.get("initialBalance") != null && !body.get("initialBalance").trim().isEmpty()) {
                            initialBalance = Double.parseDouble(body.get("initialBalance").trim());
                        }
                    } catch (Exception ignored) {}

                    if (targetUser == null || targetUser.trim().isEmpty() || password == null || password.trim().isEmpty()) {
                        sendJsonResponse(exchange, 400, errorJson("User ID and Password are required."));
                        return;
                    }

                    String normalizedEmail = normalizeEmailForStorage(email);
                    String normalizedPhone = (phone != null && phone.matches("\\d{10}")) ? phone : "N/A";
                    long randAcc = (long)(Math.random() * 900000000000L) + 100000000000L;
                    String accountNumber = String.valueOf(randAcc);
                    String debitCard = "4532" + ((long)(Math.random() * 900000000000L) + 100000000000L);
                    String cvv = String.format("%03d", (int)(Math.random() * 900 + 100));
                    String upiId = buildUpiId(normalizedPhone);

                    String docBase64 = body.get("documentBase64");
                    String docFileName = body.getOrDefault("documentFileName", "admin_verified_id.pdf");

                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement existingEmailStmt = conn.prepareStatement("SELECT user_id FROM users WHERE email = ?");
                         PreparedStatement stmt = conn.prepareStatement(
                             "INSERT INTO users (user_id, password, first_name, last_name, email, phone, aadhaar_number, account_number, balance, debit_card, card_expiry, cvv, upi_id, otp_bypass, is_online, is_restricted, account_status) " +
                             "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '12/32', ?, ?, FALSE, FALSE, FALSE, 'ACTIVE')")) {
                        if (!"not available".equalsIgnoreCase(normalizedEmail)) {
                            existingEmailStmt.setString(1, normalizedEmail);
                            if (existingEmailStmt.executeQuery().next()) {
                                sendJsonResponse(exchange, 400, errorJson("Email address is already registered."));
                                return;
                            }
                        }

                        stmt.setString(1, targetUser);
                        stmt.setString(2, password);
                        stmt.setString(3, firstName);
                        stmt.setString(4, lastName);
                        stmt.setString(5, normalizedEmail);
                        stmt.setString(6, normalizedPhone);
                        stmt.setString(7, aadhaar != null ? aadhaar.trim() : "");
                        stmt.setString(8, accountNumber);
                        stmt.setDouble(9, 0.0);
                        stmt.setString(10, debitCard);
                        stmt.setString(11, cvv);
                        stmt.setString(12, upiId);
                        stmt.executeUpdate();
                    }

                    // Save customer document if provided, or store bypassed document record
                    try {
                        byte[] docBytes = null;
                        if (docBase64 != null && !docBase64.trim().isEmpty()) {
                            if (docBase64.contains(",")) docBase64 = docBase64.substring(docBase64.indexOf(",") + 1);
                            docBytes = Base64.getDecoder().decode(docBase64.trim());
                        } else {
                            docBytes = ("Admin Verified Account Authorization Document for " + targetUser).getBytes(StandardCharsets.UTF_8);
                            docFileName = "admin_bypassed_kyc.txt";
                        }
                        DocumentService.DocumentInfo docInfo = DocumentService.saveDocumentBytes(targetUser, "IDENTITY_PROOF", docFileName, docBytes, null);
                        DocumentService.attachDocumentToUser(docInfo.documentId, targetUser, accountNumber);
                    } catch (Exception docEx) {
                        System.err.println("Notice: Could not attach admin customer document: " + docEx.getMessage());
                    }

                    if (!"not available".equalsIgnoreCase(normalizedEmail) && normalizedEmail.contains("@")) {
                        EmailService.sendAccountCreationEmailAsync(normalizedEmail, targetUser, accountNumber, firstName + " " + lastName, password, upiId);
                    }

                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Customer account " + accountNumber + " created successfully for " + targetUser + "!");
                    res.put("accountNumber", accountNumber);
                    sendJsonResponse(exchange, 200, res);
                } else if ("ADD_MONEY".equalsIgnoreCase(action)) {
                    String targetUser = body.get("userId");
                    String amtStr = body.get("amount");
                    String remarks = body.getOrDefault("remarks", "Admin Deposit Credit");

                    if (targetUser == null || targetUser.trim().isEmpty() || amtStr == null) {
                        sendJsonResponse(exchange, 400, errorJson("Valid User ID and amount are required."));
                        return;
                    }

                    double amount;
                    try {
                        amount = Double.parseDouble(amtStr);
                    } catch (NumberFormatException nfe) {
                        sendJsonResponse(exchange, 400, errorJson("Invalid amount format."));
                        return;
                    }

                    if (amount <= 0) {
                        sendJsonResponse(exchange, 400, errorJson("Deposit amount must be greater than zero."));
                        return;
                    }

                    String accountNumber = null;
                    String email = null;
                    double currentBal = 0.0;
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement("SELECT email, account_number, balance FROM users WHERE user_id = ?")) {
                        stmt.setString(1, targetUser);
                        try (ResultSet rs = stmt.executeQuery()) {
                            if (rs.next()) {
                                email = rs.getString("email");
                                accountNumber = rs.getString("account_number");
                                currentBal = rs.getDouble("balance");
                            } else {
                                sendJsonResponse(exchange, 404, errorJson("Customer user not found: " + targetUser));
                                return;
                            }
                        }
                    }

                    double newBalance = currentBal + amount;
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement upd = conn.prepareStatement("UPDATE users SET balance = ? WHERE user_id = ?")) {
                        upd.setDouble(1, newBalance);
                        upd.setString(2, targetUser);
                        upd.executeUpdate();
                    }

                    String txnNo = "TXN" + System.currentTimeMillis() + (int)(Math.random() * 900 + 100);
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement txnStmt = conn.prepareStatement(
                             "INSERT INTO account_transactions (transaction_no, from_user_id, from_account_number, to_user_id, to_account_number, channel, amount, remarks, status) " +
                             "VALUES (?, 'ADMIN', 'BANK_TREASURY', ?, ?, 'ADMIN_CREDIT', ?, ?, 'SUCCESS')")) {
                        txnStmt.setString(1, txnNo);
                        txnStmt.setString(2, targetUser);
                        txnStmt.setString(3, accountNumber != null ? accountNumber : "N/A");
                        txnStmt.setDouble(4, amount);
                        txnStmt.setString(5, remarks);
                        txnStmt.executeUpdate();
                    }

                    if (email != null && !email.trim().isEmpty() && email.contains("@")) {
                        EmailService.sendCreditAlertWithTxnEmailAsync(email.trim(), targetUser, accountNumber != null ? accountNumber : targetUser, amount, newBalance, txnNo, "ADMIN_CREDIT", remarks);
                    }

                    ObjectNode res = mapper.createObjectNode();
                    res.put("success", true);
                    res.put("message", "Credited ₹" + String.format("%.2f", amount) + " to account " + accountNumber + " (Txn ID: " + txnNo + ")");
                    res.put("transactionNo", txnNo);
                    res.put("newBalance", newBalance);
                    sendJsonResponse(exchange, 200, res);
                } else if ("RESTRICT_USER".equalsIgnoreCase(action) || "UNRESTRICT_USER".equalsIgnoreCase(action)) {
                    String targetUser = body.get("userId");
                    boolean shouldRestrict = "RESTRICT_USER".equalsIgnoreCase(action) || "true".equalsIgnoreCase(body.get("restricted"));
                    if (targetUser == null || targetUser.trim().isEmpty()) {
                        sendJsonResponse(exchange, 400, errorJson("Target userId is required."));
                        return;
                    }

                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement stmt = conn.prepareStatement(
                             "UPDATE users SET is_restricted = ?, account_status = ? WHERE user_id = ?")) {
                        stmt.setBoolean(1, shouldRestrict);
                        stmt.setString(2, shouldRestrict ? "RESTRICTED" : "ACTIVE");
                        stmt.setString(3, targetUser);
                        int updated = stmt.executeUpdate();
                        if (updated > 0) {
                            ObjectNode res = mapper.createObjectNode();
                            res.put("success", true);
                            res.put("isRestricted", shouldRestrict);
                            res.put("message", shouldRestrict
                                ? "Customer " + targetUser + " access has been RESTRICTED. Account frozen."
                                : "Customer " + targetUser + " access has been RESTORED (Active).");
                            sendJsonResponse(exchange, 200, res);
                        } else {
                            sendJsonResponse(exchange, 404, errorJson("User not found: " + targetUser));
                        }
                    }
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

    private static class CustomerDocumentUploadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 400, errorJson("POST required"));
                return;
            }
            Map<String, String> body = parseJsonBody(exchange);
            String userId = body.get("userId");
            String docType = body.getOrDefault("documentType", "GENERAL_VERIFICATION");
            String fileName = body.getOrDefault("fileName", "document.pdf");
            String fileBase64 = body.get("fileBase64");

            if (userId == null || userId.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, errorJson("User ID is required."));
                return;
            }
            if (fileBase64 == null || fileBase64.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, errorJson("File content is required."));
                return;
            }

            try {
                if (fileBase64.contains(",")) {
                    fileBase64 = fileBase64.substring(fileBase64.indexOf(",") + 1);
                }
                byte[] bytes = Base64.getDecoder().decode(fileBase64.trim());

                // Detect mime type
                String mimeType = "application/pdf";
                String lowerName = fileName.toLowerCase();
                if (lowerName.endsWith(".png")) mimeType = "image/png";
                else if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) mimeType = "image/jpeg";
                else if (lowerName.endsWith(".txt")) mimeType = "text/plain";

                DocumentService.DocumentInfo docInfo = DocumentService.saveDocumentBytes(userId, docType, fileName, bytes, mimeType);

                // Fetch customer's account number to attach
                String accountNumber = null;
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("SELECT account_number FROM users WHERE user_id = ?")) {
                    stmt.setString(1, userId);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        accountNumber = rs.getString("account_number");
                    }
                }

                if (accountNumber != null) {
                    DocumentService.attachDocumentToUser(docInfo.documentId, userId, accountNumber);
                }

                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.put("message", "Document '" + fileName + "' uploaded successfully!");
                res.put("documentId", docInfo.documentId);
                res.put("fileName", docInfo.fileName);
                res.put("mimeType", docInfo.mimeType);
                res.put("fileSize", docInfo.fileSize);
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Failed to upload document: " + e.getMessage()));
            }
        }
    }

    private static class CustomerDocumentsListHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String userId = getQueryParam(query, "userId");

            if (userId == null || userId.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, errorJson("Missing userId query parameter"));
                return;
            }

            try {
                List<DocumentService.DocumentInfo> docList = DocumentService.getUserDocuments(userId);
                ArrayNode array = mapper.createArrayNode();
                for (DocumentService.DocumentInfo doc : docList) {
                    ObjectNode item = mapper.createObjectNode();
                    item.put("documentId", doc.documentId);
                    item.put("fileName", doc.fileName);
                    item.put("mimeType", doc.mimeType);
                    item.put("fileSize", doc.fileSize);
                    item.put("uploadedAt", doc.uploadedAt != null ? doc.uploadedAt.toString() : "");
                    array.add(item);
                }

                ObjectNode res = mapper.createObjectNode();
                res.put("success", true);
                res.set("documents", array);
                sendJsonResponse(exchange, 200, res);
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, errorJson("Failed to fetch documents: " + e.getMessage()));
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
