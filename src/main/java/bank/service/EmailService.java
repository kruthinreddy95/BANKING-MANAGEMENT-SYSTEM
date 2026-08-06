package bank.service;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Date;
import java.util.List;
import java.util.Properties;

public class EmailService {
    public static void sendAccountCreationEmailAsync(String toEmail, String userId, String accountNumber,
                                                    String userName, String password, String upiId) {
        new Thread(() -> {
            try {
                sendAccountCreationEmail(toEmail, userId, accountNumber, userName, password, upiId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private EmailService() {
    }

    public static String generateOtp() {
        int otp = 100000 + (int) (Math.random() * 900000);
        return String.valueOf(otp);
    }

    public static boolean isSmtpConfigured() {
        String smtpUser = getConfig("BANK_SMTP_USER", "");
        String smtpPassword = getConfig("BANK_SMTP_PASSWORD", "");
        return !smtpUser.isEmpty() && !smtpPassword.isEmpty();
    }

    public static void setSmtpCredentials(String host, String port, String user, String password, String fromEmail) {
        if (host != null) System.setProperty("BANK_SMTP_HOST", host);
        if (port != null) System.setProperty("BANK_SMTP_PORT", port);
        if (user != null) System.setProperty("BANK_SMTP_USER", user);
        if (password != null) System.setProperty("BANK_SMTP_PASSWORD", password);
        if (fromEmail != null) System.setProperty("BANK_FROM_EMAIL", fromEmail);
    }

    public static boolean sendLoginOtpEmail(String toEmail, String userId, String otp) {
        String subject = "Your Bank Login OTP";
        String body = "Dear Customer,\n\n"
            + "Your one-time password (OTP) for login is: " + otp + "\n"
            + "This OTP is valid for 5 minutes.\n\n"
            + "User ID: " + userId + "\n\n"
            + "If this was not requested by you, please ignore this email.\n\n"
            + "Regards,\n"
            + "Bank Support";

        try {
            sendEmail(toEmail, subject, body);
            System.out.println("DEBUG: OTP Email successfully sent via SMTP to: " + toEmail);
            return true; // Sent via real SMTP
        } catch (MessagingException e) {
            System.out.println("NOTICE: SMTP Email send failed or not configured (" + e.getMessage() + ").");
            System.out.println("==========================================");
            System.out.println("  GENERATED LOGIN OTP FOR " + userId + ": " + otp);
            System.out.println("==========================================");
            return false; // Real SMTP failed, logged to console
        }
    }

    public static void sendTransactionEmail(String toEmail, String subject, String body) throws MessagingException {
        sendEmail(toEmail, subject, body);
    }

    public static void sendTransactionEmailAsync(String toEmail, String subject, String body) {
        new Thread(() -> {
            try {
                sendEmail(toEmail, subject, body);
            } catch (MessagingException e) {
                e.printStackTrace();
            }
        }).start();
    }

    public static void sendLoanApprovalEmail(String toEmail, String userId, String accountNumber, String loanType,
                                             double loanAmount, int tenureMonths, double interestRate) throws MessagingException {
        String subject = "Loan Application Approved";
        String body = "Dear Customer,\n\n"
            + "Your loan application has been APPROVED!\n\n"
            + "Loan Details:\n"
            + "User ID: " + userId + "\n"
            + "Account Number: " + accountNumber + "\n"
            + "Loan Type: " + loanType + "\n"
            + "Approved Amount: " + String.format("₹ %.2f", loanAmount) + "\n"
            + "Tenure: " + tenureMonths + " months\n"
            + "Interest Rate: " + String.format("%.2f%%", interestRate) + "\n\n"
            + "The approved amount will be credited to your account shortly.\n\n"
            + "Regards,\n"
            + "Bank Support";
        sendEmail(toEmail, subject, body);
    }

    public static void sendLoanRejectionEmail(String toEmail, String userId, String accountNumber, String loanType,
                                               double loanAmount, String remarks) throws MessagingException {
        String subject = "Loan Application - Decision";
        String body = "Dear Customer,\n\n"
            + "Your loan application has been REJECTED.\n\n"
            + "Loan Details:\n"
            + "User ID: " + userId + "\n"
            + "Account Number: " + accountNumber + "\n"
            + "Loan Type: " + loanType + "\n"
            + "Applied Amount: " + String.format("₹ %.2f", loanAmount) + "\n\n"
            + "Reason/Remarks:\n" + (remarks == null ? "Please contact bank for more details." : remarks) + "\n\n"
            + "You may reapply after improving your profile. For more information, contact our customer support.\n\n"
            + "Regards,\n"
            + "Bank Support";
        sendEmail(toEmail, subject, body);
    }

    public static void sendServiceApprovalEmail(String toEmail, String userId, String accountNumber, String serviceName,
                                                String requestDetails) throws MessagingException {
        String subject = "Service Request Approved - " + serviceName;
        String body = "Dear Customer,\n\n"
            + "Your service request has been APPROVED!\n\n"
            + "Service Details:\n"
            + "User ID: " + userId + "\n"
            + "Account Number: " + accountNumber + "\n"
            + "Service: " + serviceName + "\n"
            + "Request Details: " + requestDetails + "\n\n"
            + "The service is now active on your account.\n\n"
            + "Regards,\n"
            + "Bank Support";
        sendEmail(toEmail, subject, body);
    }

    public static void sendServiceApprovalEmailAsync(String toEmail, String userId, String accountNumber, String serviceName,
                                                    String requestDetails) {
        new Thread(() -> {
            try {
                sendServiceApprovalEmail(toEmail, userId, accountNumber, serviceName, requestDetails);
            } catch (MessagingException e) {
                e.printStackTrace();
            }
        }).start();
    }

    public static void sendServiceRejectionEmail(String toEmail, String userId, String accountNumber, String serviceName,
                                                  String remarks) throws MessagingException {
        String subject = "Service Request Decision - " + serviceName;
        String body = "Dear Customer,\n\n"
            + "Your service request has been REJECTED.\n\n"
            + "Service Details:\n"
            + "User ID: " + userId + "\n"
            + "Account Number: " + accountNumber + "\n"
            + "Service: " + serviceName + "\n\n"
            + "Reason/Remarks:\n" + (remarks == null ? "Please contact bank for more details." : remarks) + "\n\n"
            + "You may reapply for this service. For more information, contact our customer support.\n\n"
            + "Regards,\n"
            + "Bank Support";
        sendEmail(toEmail, subject, body);
    }

    public static void sendAccountCreationEmail(String toEmail, String userId, String accountNumber,
                                                String userName, String password, String upiId) throws MessagingException {
        String subject = "Your Bank Account Created Successfully";
        String body = "Dear " + userName + ",\n\n"
            + "Your bank account has been created successfully!\n\n"
            + "Account Details:\n"
            + "User ID: " + userId + "\n"
            + "Account Number: " + accountNumber + "\n"
            + "UPI ID: " + (upiId == null || upiId.trim().isEmpty() ? "N/A" : upiId.trim()) + "\n\n"
            + "Login Credentials:\n"
            + "User ID: " + userId + "\n"
            + "Password: " + password + "\n\n"
            + "Please change your password on your first login.\n"
            + "Keep your credentials safe and secure.\n\n"
            + "Welcome to our bank!\n\n"
            + "Regards,\n"
            + "Bank Support";
        sendEmail(toEmail, subject, body);
    }

    private static void sendEmail(String toEmail, String subject, String body) throws MessagingException {
        String smtpHost = getConfig("BANK_SMTP_HOST", "smtp.gmail.com");
        String smtpPort = getConfig("BANK_SMTP_PORT", "587");
        String smtpUser = getConfig("BANK_SMTP_USER", "");
        String smtpPassword = getConfig("BANK_SMTP_PASSWORD", "");
        String fromEmail = getConfig("BANK_FROM_EMAIL", smtpUser);

        if (toEmail == null || toEmail.trim().isEmpty() || "N/A".equalsIgnoreCase(toEmail.trim())) {
            throw new MessagingException("Customer email is not available.");
        }
        if (smtpUser.isEmpty() || smtpPassword.isEmpty() || fromEmail.isEmpty()) {
            throw new MessagingException("SMTP configuration is missing. Set BANK_SMTP_USER/BANK_SMTP_PASSWORD/BANK_FROM_EMAIL.");
        }

        Session session = Session.getInstance(getSmtpProperties(smtpHost, smtpPort), new jakarta.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUser, smtpPassword);
            }
        });

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(fromEmail));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject(subject);
        message.setSentDate(new Date());
        message.setText(body);

        Transport.send(message);
    }

    private static Properties getSmtpProperties(String smtpHost, String smtpPort) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", smtpPort);
        return props;
    }

    private static String getConfig(String key, String fallback) {
        String value = System.getenv(key);
        if (value != null && !value.trim().isEmpty()) {
            return value.trim();
        }
        value = System.getProperty(key);
        if (value != null && !value.trim().isEmpty()) {
            return value.trim();
        }

        value = getFromZshrc(key);
        if (value != null && !value.trim().isEmpty()) {
            return value.trim();
        }

        return fallback;
    }

    private static String getFromZshrc(String key) {
        Path zshrc = Paths.get(System.getProperty("user.home"), ".zshrc");
        if (!Files.exists(zshrc)) {
            return null;
        }

        try {
            List<String> lines = Files.readAllLines(zshrc);
            for (int i = lines.size() - 1; i >= 0; i--) {
                String line = lines.get(i).trim();
                if (!line.startsWith("export ")) {
                    continue;
                }

                String expectedPrefix = "export " + key + "=";
                if (!line.startsWith(expectedPrefix)) {
                    continue;
                }

                String raw = line.substring(expectedPrefix.length()).trim();
                if ((raw.startsWith("\"") && raw.endsWith("\"")) || (raw.startsWith("'") && raw.endsWith("'"))) {
                    raw = raw.substring(1, raw.length() - 1);
                }
                return raw;
            }
        } catch (IOException ignored) {
            // Ignore file parsing failures and continue with fallback.
        }
        return null;
    }
}
