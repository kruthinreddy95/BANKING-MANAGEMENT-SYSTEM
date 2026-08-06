# Banking Management System - Code Quality Standards

## Javadoc Documentation Standards

All classes must include comprehensive Javadoc headers documenting:

### For Service Classes
```java
/**
 * [ServiceName] manages [domain] operations within the Banking System.
 * 
 * Responsibilities:
 * - [Responsibility 1]
 * - [Responsibility 2]
 * - [Responsibility 3]
 * 
 * Key Design Patterns:
 * 1. [Pattern 1]: [Explanation]
 * 2. [Pattern 2]: [Explanation]
 * 
 * Database Tables:
 * @see DatabaseConnection for table definitions
 * 
 * @author Banking System Team
 * @version 1.0
 * @since 2025-04
 */
public class [ServiceName] {
```

### For UI Frame Classes
```java
/**
 * [FrameName] provides the user interface for [functionality].
 * 
 * Features:
 * - [Feature 1]
 * - [Feature 2]
 * 
 * Design Pattern:
 * [Card-based / Dialog-based / etc.]
 * 
 * Dependencies:
 * - [Service 1]
 * - [Service 2]
 * 
 * @author Banking System Team
 * @version 1.0
 * @since 2025-04
 */
public class [FrameName] extends JFrame {
```

---

## Documentation in Key Services

### TransactionService - COMPLETED ✓
**Javadoc Status**: Contains comprehensive documentation
- ✓ Audit trail responsibilities
- ✓ Transaction types enumeration
- ✓ Balance tracking design pattern
- ✓ Immediate recording policy

### LockerService - COMPLETED ✓
**Javadoc Status**: Contains critical constraint documentation
- ✓ One-locker-per-user constraint explanation
- ✓ Three-layer enforcement strategy (DB, App, UI)
- ✓ Fee structure (SMALL, MEDIUM, LARGE)
- ✓ Upgrade/downgrade fee calculation
- ✓ Transaction recording details

### Services Requiring Documentation

#### 1. BankingServicePortalService
**Key Points to Document:**
- Service activation workflow
- Status tracking (ACTIVE/INACTIVE)
- Fee calculation and application
- Service availability checking
- Constraint enforcement (no double activation)

#### 2. StockMarketService
**Key Points to Document:**
- 50+ market quotes database
- Symbol-based search capability
- Company name search
- Real-time quote lookup
- Price update mechanism

#### 3. DematTradingService
**Key Points to Document:**
- Trade execution (BUY/SELL)
- Portfolio management
- Trade history tracking
- Demat account activation
- Transaction recording for trades

#### 4. LoginFrame
**Key Points to Document:**
- Async OTP verification using SwingWorker
- Non-blocking UI pattern
- Progress dialog management
- Email delivery integration
- Authentication workflow

---

## Code Patterns to Enforce

### Pattern 1: Transaction Recording
**Wrong:**
```java
performDebit(userId, amount);
// UI feedback without recording
```

**Correct:**
```java
performDebit(userId, amount);
transactionService.recordTransaction(userId, type, amount, description);
// Transaction recorded immediately
```

### Pattern 2: Constraint Validation
**Wrong:**
```java
if (userHasLocker(userId)) {
    showError("Already has locker");
}
// Only in UI, database can be violated
```

**Correct:**
```java
try {
    // Database constraint prevents violation
    lockerService.openLocker(userId, type);
} catch (SQLException e) {
    if (e.getErrorCode() == UNIQUE_VIOLATION) {
        showError("User already has one locker");
    }
}
```

### Pattern 3: Async Operations
**Wrong:**
```java
buttonPressed() {
    // Long operation blocks UI thread
    sendOTP();
    updateUI();
}
```

**Correct:**
```java
buttonPressed() {
    showProgressDialog();
    new SwingWorker<Result, Void>() {
        protected Result doInBackground() {
            return sendOTP();  // Off UI thread
        }
        protected void done() {
            hideProgressDialog();
            updateUI();  // Back on UI thread
        }
    }.execute();
}
```

### Pattern 4: Status Tracking
**Wrong:**
```java
if (serviceActivated) {
    // No way to query across app restarts
}
```

**Correct:**
```java
// Store in active_services table with status = 'ACTIVE'
boolean isActive = servicePortal.isServiceActive(userId, SERVICE_NAME);
if (isActive) {
    // Status persists across sessions
}
```

---

## Naming Conventions

### Services
- `[Domain]Service.java` - Core business logic
- Examples: `TransactionService`, `LockerService`, `DematTradingService`

### UI Components
- `[Functionality]Frame.java` - Main JFrame windows
- `[Functionality]Dialog.java` - Modal dialogs
- Examples: `SaveMenuFrame`, `PayMenuFrame`, `LockerDialog`

### Database Classes
- `DatabaseConnection.java` - Connection and schema management
- `[Entity]Repository.java` - Data access layer (if using repository pattern)

### Models/Entities
- `[Entity].java` - Data model
- Examples: `User`, `Transaction`, `Locker`

---

## Comment Requirements

### Class-Level Comments
- [x] Describe the class purpose
- [x] List key responsibilities
- [x] Document design patterns used
- [x] Note external dependencies
- [x] Include @author, @version, @since tags

### Method-Level Comments (for public methods)
- [x] Describe what the method does
- [x] Document parameters with @param
- [x] Document return value with @return
- [x] List potential exceptions with @throws
- [x] Include important business logic notes

### Business Logic Comments
Example from LockerService:
```java
// CRITICAL: This check enforces database UNIQUE constraint
// at application layer to provide meaningful error message
if (lockExistingLocker(conn, userId) != null) {
    throw new IllegalStateException(
        "User already has one locker. " +
        "Please upgrade/downgrade existing locker " +
        "or close it before opening a new one.");
}
```

---

## Code Review Checklist

### For Transaction Operations
- [ ] Transaction is recorded immediately
- [ ] Balance-after is calculated correctly
- [ ] Timestamp is from system clock
- [ ] Description is meaningful and specific
- [ ] Insufficient funds check performed

### For Service Operations
- [ ] Service status is checked (ACTIVE/INACTIVE)
- [ ] Service activation updates status table
- [ ] Fee is deducted or applied
- [ ] Transaction is recorded
- [ ] User receives confirmation

### For Locker Operations
- [ ] One-locker constraint is enforced
- [ ] Locker type is validated
- [ ] Annual fee is calculated correctly
- [ ] Upgrade/downgrade fee difference is correct
- [ ] Transaction records fee change
- [ ] UI is updated with new status

### For UI Operations
- [ ] Long operations use SwingWorker
- [ ] Progress dialog is shown during wait
- [ ] UI thread is never blocked
- [ ] Error messages are user-friendly
- [ ] Success feedback is provided

### For Database Operations
- [ ] Connection is properly closed
- [ ] Prepared statements prevent SQL injection
- [ ] Transactions are atomic (all or nothing)
- [ ] Constraints are enforced at DB level
- [ ] Indexes exist for frequent queries

---

## Performance Standards

### Target Performance Metrics
| Operation | Target | Method |
|-----------|--------|--------|
| Login + OTP | < 2 sec | SwingWorker |
| Transaction Record | < 500ms | Prepared statements |
| Stock Search | < 100ms | Indexed queries |
| Locker Open | < 1 sec | Connection pooling |
| Service Activation | < 1 sec | Transaction optimization |

### Optimization Techniques
1. **Lazy Loading**: Load data only when needed
2. **Connection Pooling**: Reuse database connections
3. **Prepared Statements**: Compile queries once
4. **Indexed Queries**: Create indexes on frequently searched columns
5. **Async Operations**: Move heavy work off UI thread

---

## Security Standards

### Authentication
- [x] Password stored securely (hashed)
- [x] OTP sent via email (not displayed in code)
- [x] Session management implemented
- [x] Session timeout enforced

### Database Security
- [x] Prepared statements prevent SQL injection
- [x] Constraints enforce business rules
- [x] UNIQUE constraints prevent duplicates
- [x] Foreign key constraints maintain integrity

### Transaction Security
- [x] Every transaction recorded with audit trail
- [x] Balance verified before debit
- [x] Transactions are atomic
- [x] Failed operations rollback changes

### UI Security
- [x] Sensitive data not logged to console
- [x] Error messages don't expose system details
- [x] User input is validated before use
- [x] Readonly fields for sensitive information

---

## Testing Standards

### Unit Testing
- Test individual methods in isolation
- Mock external dependencies
- Test both success and failure paths
- Verify balance consistency

### Integration Testing
- Test complete workflows (login → service activation)
- Test across multiple services
- Verify database state changes
- Test transaction recording

### System Testing
- Test full user journeys
- Test multiple concurrent operations
- Test error recovery
- Test regulatory compliance (audit trail)

### Test Case Requirements
Each test should include:
1. **Input**: What data is provided
2. **Expected Output**: What should happen
3. **Actual Result**: What did happen
4. **Pass/Fail**: Did it meet expectations

---

## Release Checklist

Before each release:

### Code Quality
- [ ] All classes have Javadoc documentation
- [ ] All public methods have comments
- [ ] No TODO or FIXME comments remain
- [ ] Code follows naming conventions
- [ ] No hardcoded values (use constants)

### Testing
- [ ] All unit tests pass
- [ ] All integration tests pass
- [ ] Performance benchmarks met
- [ ] Security review completed

### Database
- [ ] Schema changes documented
- [ ] Constraints verified
- [ ] Indexes created for performance
- [ ] Migration scripts tested

### Documentation
- [ ] Architecture documentation updated
- [ ] Implementation guide updated
- [ ] API documentation current
- [ ] README reflects current state

### Security
- [ ] Vulnerabilities scanned
- [ ] SQL injection prevented
- [ ] Sensitive data protected
- [ ] Audit logging enabled

---

## Continuous Improvement

### Code Review Process
1. Developer submits code with Javadoc
2. Peer reviews against standards
3. Automated checks verify patterns
4. Final approval before merge

### Monitoring & Metrics
- Transaction success rate > 99.9%
- Error rate < 0.1%
- Average response time < 1 second
- Code coverage > 80%

### Documentation Updates
- Update architecture doc when adding service
- Update implementation guide with new patterns
- Keep README reflecting current system
- Maintain test documentation

---

