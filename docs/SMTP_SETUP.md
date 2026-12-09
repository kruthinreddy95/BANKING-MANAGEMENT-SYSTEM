# SMTP Configuration & Email OTP Setup Guide

The Banking Management System supports **real SMTP email delivery** (via Jakarta Mail) for:
- Login OTP Verification
- Account Creation Credentials
- Transaction Alerts & Loan Notifications

---

## 📧 Quick SMTP Setup (Gmail Example)

### Step 1: Generate a Gmail App Password
1. Go to your Google Account: [https://myaccount.google.com/security](https://myaccount.google.com/security)
2. Ensure **2-Step Verification** is turned ON.
3. Search for **App passwords** in the search bar.
4. Create a new App Password (Name: `Banking System`).
5. Copy the 16-character generated password (e.g., `abcd efgh ijkl mnop`).

---

### Step 2: Set Environment Variables

Add the following environment variables in your terminal or `~/.zshrc`:

```bash
# Append to ~/.zshrc
export BANK_SMTP_HOST="smtp.gmail.com"
export BANK_SMTP_PORT="587"
export BANK_SMTP_USER="banking.sound@gmail.com"
export BANK_SMTP_PASSWORD="your-16-char-app-password"
export BANK_FROM_EMAIL="banking.sound@gmail.com"
```

Save and run:
```bash
source ~/.zshrc
```

---

### 💻 Passing SMTP Credentials via Command Line

You can also pass credentials directly when launching the application:

```bash
mvn exec:java -Dexec.mainClass="bank.ui.LoginFrame" \
  -DBANK_SMTP_USER="your-email@gmail.com" \
  -DBANK_SMTP_PASSWORD="your-app-password"
```

---

## 🔄 Dual-Mode OTP Delivery

| Mode | Behavior |
| :--- | :--- |
| **Real SMTP Mode** (Credentials Set) | Sends actual 6-digit OTP to the customer's registered email via SMTP. |
| **Testing / Fallback Mode** (No Credentials) | Generates OTP, logs it to console, and displays an informative dialog so testing is never blocked. |
