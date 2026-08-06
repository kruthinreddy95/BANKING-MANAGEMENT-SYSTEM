# Banking Management System - Implementation Guide

## Overview
This guide provides detailed implementation documentation for the Banking Management System, covering module-by-module functionality, configuration, and extension points.

---

## Module 1: Authentication & Session Management

### Files
- `LoginFrame.java` - Login UI with async OTP
- `EmailService.java` - OTP generation and delivery
- `CreateAccountFrame.java` - New account creation

### Implementation Details

#### Async OTP Verification (Non-Blocking)
```
LoginFrame.handleLogin()
    ↓
SwingWorker.doInBackground()
    ├─ validateCredentials() - Thread pool
    ├─ generateOTP() - Random 6-digit
    └─ EmailService.sendOTP() - Async email
    ↓
SwingWorker.done()
    ├─ Get results without blocking UI
    ├─ Show progress dialog during wait
    └─ Navigate to dashboard on success
```

**Key Code Pattern:**
```java
new SwingWorker<LoginOutcome, Void>() {
    protected LoginOutcome doInBackground() {
        // Long-running operations
        User user = authenticate(email, password);
        String otp = generateOTP();
        emailService.sendOTP(user.getEmail(), otp);
        return new LoginOutcome(SUCCESS, user, otp);
    }
    protected void done() {
        // Update UI thread safely
        LoginOutcome outcome = get();
        if (outcome.isSuccess()) navigate();
    }
}.execute();
```

### Configuration
- Max login attempts: 3
- OTP validity: 5 minutes
- Password policy: Min 8 chars, alphanumeric + special
- Session timeout: 30 minutes idle

---

## Module 2: Transaction Management

### Files
- `TransactionService.java` - Core transaction logic
- `Transaction.java` - Entity model

### Audit Trail Requirements

Every transaction MUST record:
1. **Transaction ID** - Unique identifier
2. **User ID** - Who performed operation
3. **Type** - DEPOSIT, WITHDRAWAL, FD_OPEN, LOCKER_OPEN, etc.
4. **Amount** - Monetary value
5. **Balance After** - Post-transaction balance
6. **Timestamp** - Exact time (not just date)
7. **Description** - Human-readable explanation

### Transaction Types Supported
```
DEPOSIT                     // Money in
WITHDRAWAL                  // Money out
FD_OPEN                     // Fixed Deposit opened
FD_MATURE                   // FD maturity credit
RD_MONTHLY                  // Monthly RD debit
RD_MATURE                   // RD maturity credit
LOCKER_OPEN                 // Locker fee
LOCKER_UPGRADE              // Fee difference on upgrade
LOCKER_DOWNGRADE            // Fee refund on downgrade
DEMAT_OPENING               // Demat account fee
TRADE_BUY                   // Stock purchase
TRADE_SELL                  // Stock sale
LOAN_DISBURSEMENT           // Loan amount credited
LOAN_EMI                    // Monthly EMI debit
SERVICE_ACTIVATION          // Generic service fee
```

### Implementation Rules

**Rule 1: Immediate Recording**
```java
transactionService.recordTransaction(
    userId,
    TransactionType.DEPOSIT,
    amount,
    "Salary deposit"
);
// Record BEFORE UI confirmation
```

**Rule 2: Balance Consistency**
```java
int balanceBefore = user.getBalance();
performDebit(user, amount);
int balanceAfter = user.getBalance();
assertEquals(balanceBefore - amount, balanceAfter);
transactionService.record(..., balanceAfter);
```

**Rule 3: Timestamp Precision**
```java
// Use system time, not database server time
new Timestamp(System.currentTimeMillis())
```

### Querying Transactions
```java
// All transactions for user (ordered by date)
List<Transaction> history = transactionRepository
    .findByUserId(userId)
    .orderByCreatedAtDesc();

// Transactions in date range
List<Transaction> monthly = transactionRepository
    .findByUserIdAndCreatedAtBetween(
        userId, 
        startDate, 
        endDate
    );

// Sum all deposits
BigDecimal totalIn = transactionRepository
    .sumByUserIdAndType(userId, DEPOSIT);
```

---

## Module 3: Service Portal & Activation

### Files
- `BankingServicePortalService.java` - Service management
- `BankingServicesFrame.java` - Service browser UI

### Available Services

| Service | Fee | Status Field |
|---------|-----|--------------|
| LOCKER_FACILITY | Type-based | active_services |
| DEMAT_ACCOUNT | 100 (one-time) | active_services |
| LOAN_FACILITY | Based on amount | active_services |
| GOLD_INVESTMENT | 250 | active_services |
| INSURANCE | 500 | active_services |

### Service Activation Workflow

```
BankingServicesFrame (Browse catalog)
    ↓
User clicks "Apply"
    ↓
ServiceDialog (Confirm fee)
    ↓
BankingServicePortalService.activateService()
    ├─ Check if already active
    ├─ Debit service fee
    ├─ Record transaction
    ├─ Insert into active_services
    └─ Set status = ACTIVE
    ↓
UI shows success message
    ↓
Service now available in menu
```

### Service Status Checks

**In TransactionService:**
```java
boolean isActive = isServiceActive(userId, SERVICE_NAME);
if (isActive) {
    // Service operations
} else {
    throw new ServiceNotActivatedException();
}
```

**In UI (BankingServicesFrame):**
```java
// Refresh service catalog with status
List<Service> services = portalService.getAllServices();
for (Service s : services) {
    boolean active = portalService.isServiceActive(userId, s.getName());
    s.setStatusBadge(active ? "ACTIVE" : "INACTIVE");
    renderWithStatusColor(s);  // Green for ACTIVE, Red for INACTIVE
}
```

---

## Module 4: Locker Management

### Files
- `LockerService.java` - Locker operations
- `SaveMenuFrame.java` - UI for locker dialogs

### Critical: One-Locker-Per-User Constraint

**Database Level (ABSOLUTE ENFORCEMENT):**
```sql
ALTER TABLE lockers ADD CONSTRAINT unique_user_locker
    UNIQUE(user_id);
```

**Application Level (ERROR MESSAGE):**
```java
public void openLocker(Integer userId, String lockerType) 
    throws IllegalStateException {
    
    if (lockerRepository.existsByUserId(userId)) {
        throw new IllegalStateException(
            "User already has one active locker. " +
            "Please upgrade/downgrade existing locker " +
            "or close it before opening a new one."
        );
    }
    
    // Proceed with opening
}
```

**UI Level (PREVENTION):**
```java
if (userHasLocker(userId)) {
    openButton.setEnabled(false);
    openButton.setToolTip("You already have one locker");
    showManageDialog();  // Redirect to upgrade/downgrade
}
```

### Locker Tiers & Fees

| Type | Annual Fee | Features |
|------|-----------|----------|
| SMALL | Rs 1,500 | 2 ft³ capacity |
| MEDIUM | Rs 3,000 | 5 ft³ capacity |
| LARGE | Rs 5,000 | 10 ft³ capacity |

### Upgrade/Downgrade Logic

**Upgrade (SMALL → MEDIUM):**
```
Old fee: Rs 1,500
New fee: Rs 3,000
Difference: Rs 1,500 (additional charge)
→ Debit Rs 1,500 from account
```

**Downgrade (LARGE → SMALL):**
```
Old fee: Rs 5,000
New fee: Rs 1,500
Difference: Rs 3,500 (refund)
→ Credit Rs 3,500 to account
```

**Implementation:**
```java
public void changeLockerType(Integer userId, String newType) {
    Locker locker = getExistingLocker(userId);
    BigDecimal oldFee = getAnnualFee(locker.getLockerType());
    BigDecimal newFee = getAnnualFee(newType);
    BigDecimal differenceFee = newFee.subtract(oldFee);
    
    locker.setLockerType(newType);
    locker.setAnnualFee(newFee);
    
    if (differenceFee.signum() > 0) {
        // Upgrade: charge additional
        performDebit(userId, differenceFee);
    } else {
        // Downgrade: refund difference
        performCredit(userId, differenceFee.abs());
    }
    
    transactionService.recordTransaction(userId,
        "LOCKER_UPGRADE",
        differenceFee,
        "Changed from " + locker.getLockerType() + 
        " to " + newType);
}
```

---

## Module 5: Investment Services

### 5.1 Fixed Deposits (FD)

**Process:**
1. User enters principal amount
2. Select tenure (1-5 years)
3. System calculates maturity amount
4. Debit principal from account
5. Record transaction
6. Store FD details
7. Schedule maturity credit

**Interest Calculation:**
```
Maturity = Principal × (1 + Rate/100)^Years
Standard Rate: 7% p.a.
```

### 5.2 Recurring Deposits (RD)

**Process:**
1. Monthly contribution amount
2. Total tenure (months)
3. Generate RD schedule
4. Debit first month
5. Record transaction
6. Schedule future debits

### 5.3 Demat Trading

**Files:**
- `DematTradingService.java`
- `StockMarketService.java`
- `InvestMenuFrame.java`

#### Market Data
```java
// 50+ stocks with real quotes
Stock RELIANCE = new Stock("RELIANCE", "Reliance Industries", 2500.50);
Stock INFY = new Stock("INFY", "Infosys", 1450.25);
Stock TCS = new Stock("TCS", "Tata Consultancy", 3300.00);
// ... more 47 stocks
```

#### Trade Execution
```java
// BUY operation
tradeService.buyStock(userId, "INFY", 10, 1450.25);
// Debits: 10 × 1450.25 = Rs 14,502.50
// Records: Trade transaction
// Updates: user portfolio

// SELL operation
tradeService.sellStock(userId, "INFY", 5, 1500.00);
// Credits: 5 × 1500 = Rs 7,500
// Records: Trade transaction
// Updates: user portfolio
```

#### Portfolio Tracking
```sql
CREATE TABLE portfolio (
    id INT PRIMARY KEY,
    user_id INT,
    symbol VARCHAR(20),
    quantity INT,
    avg_buy_price DECIMAL(10,2),
    current_value DECIMAL(15,2),
    FOREIGN KEY (user_id) REFERENCES users(id),
    UNIQUE(user_id, symbol)
);
```

---

## Module 6: Loan Management

### Files
- `LoanService.java` - Loan operations
- `BorrowMenuFrame.java` - Loan UI

### Loan Types
- Personal Loan: 10% interest
- Business Loan: 12% interest  
- Home Loan: 8% interest

### Loan Workflow
```
User applies → Review → Approve → Disburse → Track EMI
```

### EMI Calculation
```
EMI = [P × r × (1 + r)^n] / [(1 + r)^n - 1]
where:
P = Principal
r = Monthly rate (annual rate / 12 / 100)
n = Number of months
```

---

## Module 7: UI Framework & Patterns

### Card-Based Design

All main screens use consistent card layout:

```
┌─────────────────────────────────────┐
│  CARD TITLE                         │
├─────────────────────────────────────┤
│                                     │
│  Content Area                       │
│  (Labels, Buttons, Tables)          │
│                                     │
│  [Action Button] [Cancel]           │
└─────────────────────────────────────┘
```

**Styling:**
- Background: White (#FFFFFF)
- Border: Purple 2px (#7B2CBF)
- Padding: 15px
- Font: System default, 12pt
- Button: Blue (#0066FF) on hover

### Navigation Pattern

```
MainMenuFrame (Dashboard)
    ├─ [Pay] → PayMenuFrame
    ├─ [Save] → SaveMenuFrame
    ├─ [Invest] → InvestMenuFrame
    ├─ [Borrow] → BorrowMenuFrame
    ├─ [Profile] → ProfileFrame
    └─ [Logout] → LoginFrame
```

### Dialog Pattern for Confirmations

```java
ServiceDialog dialog = new ServiceDialog(parentFrame);
dialog.setServiceDetails(serviceName, fee);
int result = dialog.showConfirmation();

if (result == JOptionPane.YES_OPTION) {
    performServiceActivation();
} else {
    showCancelledMessage();
}
```

---

## Testing Checklist

### Functional Tests
- [ ] User login with valid/invalid credentials
- [ ] OTP verification flow
- [ ] Deposit transaction creates record
- [ ] Withdrawal with insufficient funds fails
- [ ] FD maturity calculation correct
- [ ] Locker opening records transaction
- [ ] One-locker constraint enforced
- [ ] Locker upgrade/downgrade calculates fee correctly
- [ ] Service activation changes status
- [ ] Stock search returns correct results
- [ ] Trade execution updates portfolio

### Integration Tests
- [ ] Multiple simultaneous transactions
- [ ] Balance consistency across all operations
- [ ] Transaction history shows all operations
- [ ] Service status reflects in UI

### Performance Tests
- [ ] OTP sent within 2 seconds
- [ ] Transaction recorded within 500ms
- [ ] Stock search within 100ms
- [ ] UI remains responsive during long operations

---

## Extension Guide

### Adding New Service

1. **Add to Service Enum**
```java
public enum ServiceType {
    NEW_SERVICE("Description", BigDecimal.valueOf(fee))
}
```

2. **Create Service Dialog**
```java
public class NewServiceDialog extends JDialog {
    // Implement service-specific UI
}
```

3. **Update Portal Service**
```java
portalService.addServiceActivationHandler(
    SERVICE_NAME,
    (userId, details) -> {
        // Custom activation logic
    }
);
```

4. **Update UI Router**
```java
case "NEW_SERVICE":
    new NewServiceFrame().setVisible(true);
    break;
```

### Adding New Investment Type

1. **Create Investment Entity**
```java
public class Investment {
    Integer id;
    Integer userId;
    String type;  // NEW_INVESTMENT
    BigDecimal amount;
    // ...
}
```

2. **Implement Investment Service**
```java
public InvestmentResult openInvestment(
    Integer userId, 
    BigDecimal amount,
    String type
) {
    // Validation, debit, recording logic
}
```

3. **Add UI Frame**
```java
public class NewInvestmentFrame extends JFrame {
    // Custom UI implementation
}
```

---

