# Banking Application - Admin Features Quick Reference

## 1. Creating Account Manually (Admin Portal)

### Step-by-Step Guide:

**Access:**
1. Login as Admin (Username: `admin`)
2. Click "Create New Account (Manual)" button at the top

**Fill Account Form:**
```
First Name:        [Enter first name]
Last Name:         [Enter last name]
Email:             [Valid email address]
Phone:             [10-digit phone number]
Aadhaar:           [12-digit Aadhaar number]
Gender:            [Select: Male/Female/Other]
Full Address:      [Enter complete address]
Pincode:           [6-digit pincode]
Initial Balance:   [Default ₹10,000, can modify]
```

**Validation Rules:**
- ✓ All fields are required
- ✓ Email must be valid format (example@domain.com)
- ✓ Phone must be exactly 10 digits
- ✓ Aadhaar must be exactly 12 digits
- ✓ Pincode must be exactly 6 digits
- ✓ Email and Aadhaar cannot be duplicates

**What Happens Automatically:**
- User ID generated: `USR[timestamp][random]`
- Account Number generated: `ACCT[12random digits]`
- Secure Password generated: 12 characters with special characters
- Account created in database
- Welcome email sent to customer with credentials
- Account immediately ready for use (no document/face verification needed)

---

## 2. Loan Approval with Email Notification

### Step-by-Step Guide:

**Access Pending Loans:**
1. Login as Admin
2. Go to "Loans" tab
3. Click "Refresh Loans" to see pending applications

**Approve Loan:**
1. Select a loan with status "PENDING"
2. Click "Approve Selected Loan"
3. (Optional) Enter admin remarks
4. Confirm

**What Happens:**
- Loan amount credited to customer account
- Loan status changed to "APPROVED"
- Customer receives detailed approval email with:
  - Loan type and amount
  - Tenure and interest rate
  - Account number and processing date
- Loan appears in transaction history

**Approval Email Contains:**
```
Dear Customer,

Your loan application has been APPROVED!

Loan Details:
- Loan Type: [e.g., Personal Loan]
- Approved Amount: ₹[amount]
- Tenure: [months] months
- Interest Rate: [rate]%

The approved amount will be credited to your account shortly.
```

---

## 3. Loan Rejection with Email Notification

### Step-by-Step Guide:

**Reject Loan:**
1. Select a pending loan from Loans tab
2. Click "Reject Selected Loan"
3. Enter rejection reason/remarks
4. Confirm

**What Happens:**
- Loan status changed to "REJECTED"
- No amount credited to account
- Customer receives rejection email with:
  - Rejection reason
  - Instructions to reapply
  - Encouragement to improve profile if applicable

**Rejection Email Contains:**
```
Dear Customer,

Your loan application has been REJECTED.

Loan Details:
- Loan Type: [e.g., Personal Loan]
- Applied Amount: ₹[amount]

Reason/Remarks:
[Admin's provided reason]

You may reapply after improving your profile.
```

---

## 4. Service Request Approval with Email

### Step-by-Step Guide:

**Access Pending Service Requests:**
1. Login as Admin
2. Go to "Service Requests" tab
3. Click "Refresh Requests" to see pending requests

**Approve Service:**
1. Select a service request with status "PENDING"
2. Click "Approve Service"
3. (Optional) Enter admin remarks
4. Confirm

**What Happens:**
- Service activated on customer account
- Service appears in "Active Services" list
- Customer receives approval email with:
  - Service name
  - Activation confirmation
  - Service details

**Approval Email Contains:**
```
Dear Customer,

Your service request has been APPROVED!

Service Details:
- Service: [e.g., Credit Card]
- Details: [Specific request details]

The service is now active on your account.
```

---

## 5. Service Request Rejection with Email

### Step-by-Step Guide:

**Reject Service Request:**
1. Select a pending service request from Service Requests tab
2. Click "Reject Service"
3. Enter rejection reason/remarks
4. Confirm

**What Happens:**
- Service request status changed to "REJECTED"
- Service not activated
- Customer receives rejection email with:
  - Service name
  - Rejection reason
  - Reapplication option

**Rejection Email Contains:**
```
Dear Customer,

Your service request has been REJECTED.

Service: [e.g., Credit Card]

Reason/Remarks:
[Admin's provided reason]

You may reapply for this service. Contact support for details.
```

---

## 6. Transaction Emails (Already Integrated)

### Automatic Sending On:
- **Fund Transfer**: Both sender and receiver get emails
- **Debit Alert**: Sender gets debit notification
- **Credit Alert**: Receiver gets credit notification

### Transfer Email Contains:
```
Dear Customer,

[DEBIT / CREDIT] Transaction Alert

Transaction No: [Unique ID]
From/To Account: [Account details]
Amount: ₹[amount]
Channel: [BANK_TRANSFER/UPI/etc]
Date: [Timestamp]
```

---

## Email Configuration Setup

### For System Administrator:

**Required Environment Variables:**
```bash
export BANK_SMTP_HOST=smtp.gmail.com
export BANK_SMTP_PORT=587
export BANK_SMTP_USER=your-bank-email@gmail.com
export BANK_SMTP_PASSWORD=your-app-password
export BANK_FROM_EMAIL=your-bank-email@gmail.com
```

**Gmail Setup Steps:**
1. Enable 2-Factor Authentication on Gmail
2. Generate App Password (not your regular password)
3. Use App Password in BANK_SMTP_PASSWORD
4. Set the environment variables before running application

**Verify Configuration:**
```bash
# Add to ~/.zshrc or ~/.bash_profile
export BANK_SMTP_HOST=smtp.gmail.com
export BANK_SMTP_PORT=587
export BANK_SMTP_USER=banking-app@gmail.com
export BANK_SMTP_PASSWORD=xxx xxx xxx xxx
export BANK_FROM_EMAIL=banking-app@gmail.com

# Then reload
source ~/.zshrc
```

---

## Important Notes

### Account Creation:
- ✅ No face verification required
- ✅ No document upload required
- ✅ Immediate account access
- ✅ Automatic password generation (12 char, includes special chars)
- ✅ Welcome email sent automatically

### Email Notifications:
- ✅ Professional formatted emails
- ✅ Non-blocking: App continues if email fails
- ✅ All customer decisions include email
- ✅ Transaction emails for all fund movements
- ✅ Secure account details in creation email

### Admin Responsibilities:
- ✓ Verify customer identity before manual account creation
- ✓ Provide accurate contact information
- ✓ Use remarks field for audit trail
- ✓ Check email delivery responsibly

### Security Notes:
- Email addresses must be valid
- Passwords auto-generated; user should change on first login
- Admin accounts should change initial password
- Never use regular Gmail password; use App Password only
- Keep SMTP credentials secure

---

## Troubleshooting

### Email Not Sending?
1. Verify SMTP environment variables are set
2. Check Gmail account has App Password (not regular password)
3. Verify email is in correct format (user@domain.com)
4. Check firewall allows SMTP port 587
5. Test: `echo $BANK_SMTP_PASSWORD` (should show password)

### Account Creation Failed?
1. Check all required fields are filled
2. Verify email format is valid
3. Ensure email not already registered
4. Ensure Aadhaar not already registered
5. Clear form and try again

### Loan/Service Email Not Sent?
1. Verify customer email address in database
2. Ensure SMTP configuration correct
3. Check email doesn't end with non-existent domain
4. Loan/service still processes even if email fails (check database)

---

## Admin Portal Features Matrix

| Feature | Before | After |
|---------|--------|-------|
| Manual Account Creation | ❌ Not available | ✅ With admin dialog |
| Document Required | ✅ Always | ❌ Not for admin-created |
| Face Verification | ✅ Required | ❌ Skipped for admin-created |
| Loan Approval Emails | ❌ Basic text | ✅ Professional formatted |
| Loan Rejection Emails | ❌ Basic text | ✅ Professional formatted |
| Service Approval Emails | ❌ Not sent | ✅ Sent automatically |
| Service Rejection Emails | ❌ Not sent | ✅ Sent automatically |
| Account Creation Emails | ❌ Not sent | ✅ Sent with credentials |
| Transfer Emails | ✅ Exists | ✅ Still working |

---

## Email Examples

### Account Creation Email
```
Subject: Your Bank Account Created Successfully

Dear John Doe,

Your bank account has been created successfully!

Account Details:
User ID: USR1712345678999
Account Number: ACCT123456789012

Login Credentials:
User ID: USR1712345678999
Password: aB$c12De@fGh3

Please change your password on your first login.
Keep your credentials safe and secure.

Welcome to our bank!

Regards,
Bank Support
```

### Loan Approval Email
```
Subject: Loan Application Approved

Dear John Doe,

Your loan application has been APPROVED!

Loan Details:
User ID: USR1712345678999
Account Number: ACCT123456789012
Loan Type: Personal Loan
Approved Amount: ₹ 500,000.00
Tenure: 60 months
Interest Rate: 9.50%

The approved amount will be credited to your account shortly.

Regards,
Bank Support
```

---

Last Updated: April 2026
Version: 2.0 (Admin Features Edition)
