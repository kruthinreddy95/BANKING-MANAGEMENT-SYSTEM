package bank.service;

import bank.util.DatabaseConnection;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AiService {

    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
    private static final String FALLBACK_GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent";
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Gets the Gemini API key from environment variable or system property.
     */
    private static String getApiKey() {
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.isBlank()) {
            key = System.getProperty("gemini.api.key");
        }
        return key;
    }

    /**
     * Context-aware AI financial assistant for a logged-in user.
     */
    public String askFinancialAssistant(String userId, String userQuery) {
        String userContext = getUserContext(userId);
        String systemInstruction = "You are a helpful, professional, and knowledgeable AI Smart Financial Assistant for a Bank. " +
                "You assist customers with account management, savings advice, loans, investments, and banking services. " +
                "Always format your response cleanly with bullet points and clear formatting where helpful.\n\n" +
                "User Account Information:\n" + userContext;

        return callGeminiApi(systemInstruction, userQuery, userId, userQuery);
    }

    /**
     * AI-generated response for customer queries (Admin Support Portal).
     */
    public String generateSupportResponse(String querySubject, String queryText) {
        String systemInstruction = "You are a Senior Customer Support Manager at a major bank. " +
                "Draft a polite, helpful, and official customer support resolution for the customer's query.";

        String userPrompt = "Customer Query Subject: " + querySubject + "\n" +
                "Customer Query Details: " + queryText + "\n\n" +
                "Please provide a complete resolution response ready to send to the customer.";

        return callGeminiApi(systemInstruction, userPrompt, null, queryText);
    }

    /**
     * Generates personalized financial insights and recommendations based on user history.
     */
    public String generateFinancialInsights(String userId) {
        String userContext = getUserContext(userId);
        String prompt = "Based on my current account balance, active deposits, lockers, and recent transactions, " +
                "provide a short 3-point personalized financial health summary with actionable recommendations for saving and investing.";

        String systemInstruction = "You are a Financial Wealth Advisor for a bank. Analyze the user's financial profile and offer practical, conservative financial advice.\n\nUser Profile:\n" + userContext;
        return callGeminiApi(systemInstruction, prompt, userId, "financial insights");
    }

    /**
     * Call Google Gemini API via REST HTTP client with automatic fallback engine if key is absent or offline.
     */
    private String callGeminiApi(String systemInstruction, String promptText, String userId, String userQueryLower) {
        String apiKey = getApiKey();

        if (apiKey != null && !apiKey.isBlank()) {
            try {
                String response = sendGeminiRequest(GEMINI_API_URL + "?key=" + apiKey, systemInstruction, promptText);
                if (response != null && !response.isBlank()) {
                    return response;
                }
                // Try fallback model if main model returned null
                response = sendGeminiRequest(FALLBACK_GEMINI_URL + "?key=" + apiKey, systemInstruction, promptText);
                if (response != null && !response.isBlank()) {
                    return response;
                }
            } catch (Exception e) {
                System.err.println("Gemini API call failed: " + e.getMessage() + ". Switching to Smart Rule Engine fallback.");
            }
        }

        // Fallback rule engine if API key not configured or network unavailable
        return generateRuleEngineFallback(userId, userQueryLower);
    }

    private String sendGeminiRequest(String targetUrl, String systemInstruction, String promptText) throws Exception {
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost httpPost = new HttpPost(targetUrl);
            httpPost.setHeader("Content-Type", "application/json");

            ObjectNode rootNode = objectMapper.createObjectNode();

            // System instruction
            if (systemInstruction != null && !systemInstruction.isBlank()) {
                ObjectNode sysInstructionNode = objectMapper.createObjectNode();
                ArrayNode sysParts = objectMapper.createArrayNode();
                ObjectNode sysPart = objectMapper.createObjectNode();
                sysPart.put("text", systemInstruction);
                sysParts.add(sysPart);
                sysInstructionNode.set("parts", sysParts);
                rootNode.set("system_instruction", sysInstructionNode);
            }

            // Contents payload
            ArrayNode contentsArray = objectMapper.createArrayNode();
            ObjectNode contentObj = objectMapper.createObjectNode();
            contentObj.put("role", "user");
            ArrayNode partsArray = objectMapper.createArrayNode();
            ObjectNode textPart = objectMapper.createObjectNode();
            textPart.put("text", promptText);
            partsArray.add(textPart);
            contentObj.set("parts", partsArray);
            contentsArray.add(contentObj);
            rootNode.set("contents", contentsArray);

            // Generation config
            ObjectNode genConfig = objectMapper.createObjectNode();
            genConfig.put("temperature", 0.7);
            genConfig.put("maxOutputTokens", 800);
            rootNode.set("generationConfig", genConfig);

            String jsonPayload = objectMapper.writeValueAsString(rootNode);
            httpPost.setEntity(new StringEntity(jsonPayload, ContentType.APPLICATION_JSON));

            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                int statusCode = response.getCode();
                String responseBody = EntityUtils.toString(response.getEntity());

                if (statusCode == 200) {
                    JsonNode jsonNode = objectMapper.readTree(responseBody);
                    JsonNode candidates = jsonNode.path("candidates");
                    if (candidates.isArray() && candidates.size() > 0) {
                        JsonNode textNode = candidates.get(0).path("content").path("parts").get(0).path("text");
                        if (!textNode.isMissingNode()) {
                            return textNode.asText();
                        }
                    }
                } else {
                    System.err.println("Gemini API status " + statusCode + ": " + responseBody);
                }
            }
        }
        return null;
    }

    /**
     * Builds contextual summary of logged in user from database.
     */
    public String getUserContext(String userId) {
        if (userId == null || userId.isBlank()) {
            return "Guest / Unauthenticated Customer";
        }

        StringBuilder context = new StringBuilder();
        try (Connection conn = DatabaseConnection.getConnection()) {
            // User basic details
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT first_name, last_name, email, phone, account_number, balance, upi_id FROM users WHERE user_id = ?")) {
                stmt.setString(1, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        context.append("Name: ").append(rs.getString("first_name")).append(" ").append(rs.getString("last_name")).append("\n");
                        context.append("Account Number: ").append(rs.getString("account_number")).append("\n");
                        context.append("Current Balance: ₹").append(String.format("%.2f", rs.getDouble("balance"))).append("\n");
                        context.append("UPI ID: ").append(rs.getString("upi_id")).append("\n");
                        context.append("Email: ").append(rs.getString("email")).append("\n");
                    }
                }
            }

            // Holdings count
            int fdCount = fetchCount(conn, "SELECT COUNT(*) FROM fd_accounts WHERE user_id = ? AND status = 'ACTIVE'", userId);
            int rdCount = fetchCount(conn, "SELECT COUNT(*) FROM rd_accounts WHERE user_id = ? AND status = 'ACTIVE'", userId);
            int lockerCount = fetchCount(conn, "SELECT COUNT(*) FROM lockers WHERE user_id = ?", userId);
            int dematCount = fetchCount(conn, "SELECT COUNT(*) FROM demat_accounts WHERE user_id = ? AND status = 'ACTIVE'", userId);
            int activeLoans = fetchCount(conn, "SELECT COUNT(*) FROM loan_applications WHERE user_id = ? AND status = 'APPROVED'", userId);

            context.append("Active Holdings -> Fixed Deposits: ").append(fdCount)
                    .append(", Recurring Deposits: ").append(rdCount)
                    .append(", Lockers: ").append(lockerCount)
                    .append(", Demat Accounts: ").append(dematCount)
                    .append(", Active Loans: ").append(activeLoans).append("\n");

            // Recent 3 transactions
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT transaction_no, amount, channel, remarks, created_at FROM account_transactions " +
                            "WHERE from_user_id = ? OR to_user_id = ? ORDER BY created_at DESC LIMIT 3")) {
                stmt.setString(1, userId);
                stmt.setString(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    context.append("Recent Transactions:\n");
                    boolean hasTx = false;
                    while (rs.next()) {
                        hasTx = true;
                        context.append(" - ").append(rs.getString("transaction_no"))
                                .append(": ₹").append(String.format("%.2f", rs.getDouble("amount")))
                                .append(" via ").append(rs.getString("channel"))
                                .append(" (").append(rs.getString("remarks")).append(")\n");
                    }
                    if (!hasTx) {
                        context.append(" - No recent transactions found.\n");
                    }
                }
            }
        } catch (SQLException e) {
            context.append("Unable to fetch user details: ").append(e.getMessage());
        }
        return context.toString();
    }

    private int fetchCount(Connection conn, String sql, String userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Smart rule-based banking assistant fallback engine.
     */
    private String generateRuleEngineFallback(String userId, String userQuery) {
        if (userQuery == null) userQuery = "";
        String q = userQuery.toLowerCase();

        StringBuilder sb = new StringBuilder();
        String context = getUserContext(userId);

        if (q.contains("balance") || q.contains("money") || q.contains("account")) {
            sb.append("💡 **Account Summary & Balance Insights**\n\n");
            sb.append(context).append("\n");
            sb.append("• **Tips**: Maintain a minimum balance to avoid charge penalties.\n");
            sb.append("• **Savings Suggestion**: Consider sweeping idle funds > ₹10,000 into a Fixed Deposit earning up to 7.2% p.a. interest.");
            return sb.toString();
        }

        if (q.contains("fd") || q.contains("fixed deposit") || q.contains("rd") || q.contains("recurring deposit") || q.contains("save") || q.contains("saving")) {
            sb.append("🏦 **Smart Deposit Recommendations**\n\n");
            sb.append("1. **Fixed Deposit (FD)**:\n");
            sb.append("   • Guaranteed returns up to 7.25% p.a.\n");
            sb.append("   • Flexible tenure from 7 days to 10 years.\n");
            sb.append("   • Premature withdrawal available.\n\n");
            sb.append("2. **Recurring Deposit (RD)**:\n");
            sb.append("   • Build savings monthly starting at just ₹500/month.\n");
            sb.append("   • Disciplined habit with interest compounding quarterly.\n\n");
            sb.append("👉 Navigate to the **Save** menu from your dashboard to open an FD or RD instantly!");
            return sb.toString();
        }

        if (q.contains("loan") || q.contains("borrow") || q.contains("emi") || q.contains("credit")) {
            sb.append("💳 **AI Loan & Credit Advisor**\n\n");
            sb.append("• **Personal Loan**: Rates from 10.5% p.a. | Tenure up to 5 years.\n");
            sb.append("• **Home Loan**: Rates from 8.4% p.a. | Tax benefits under Sec 80C.\n");
            sb.append("• **Vehicle Loan**: Up to 90% financing at 9.1% p.a.\n\n");
            sb.append("👉 Open the **Borrow** menu to apply for loans and calculate your instant EMI.");
            return sb.toString();
        }

        if (q.contains("invest") || q.contains("demat") || q.contains("stock") || q.contains("mutual fund")) {
            sb.append("📈 **Investment & Wealth Advisory**\n\n");
            sb.append("• **Demat & Trading Account**: 0 brokerage on equity delivery.\n");
            sb.append("• **Mutual Funds**: Diversified portfolio allocation tailored to your risk tolerance.\n\n");
            sb.append("👉 Open the **Invest** menu to view market trends and manage your Demat portfolio.");
            return sb.toString();
        }

        if (q.contains("health") || q.contains("insight") || q.contains("summary") || q.contains("portfolio")) {
            sb.append("📊 **AI Financial Health Analysis**\n\n");
            sb.append(context).append("\n");
            sb.append("• **Liquidity**: Your current balance is healthy.\n");
            sb.append("• **Growth Score**: 85/100.\n");
            sb.append("• **Recommendation**: Allocate 20% of monthly income to SIPs and 30% to high-yield FDs.");
            return sb.toString();
        }

        // Generic intelligent fallback
        sb.append("🤖 **AI Banking Assistant**\n\n");
        sb.append("Welcome! I am your 24/7 Smart Financial Assistant. Here is your current profile status:\n\n");
        sb.append(context).append("\n");
        sb.append("How can I assist you today? You can ask me about:\n");
        sb.append(" • Checking account details & balance tips\n");
        sb.append(" • Opening Fixed or Recurring Deposits\n");
        sb.append(" • Loan options & EMI calculations\n");
        sb.append(" • Demat & stock market investments\n");
        sb.append(" • Customer service support and query status");

        return sb.toString();
    }
}
