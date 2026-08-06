<p align="center">
  <img src="https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17"/>
  <img src="https://img.shields.io/badge/Maven-3.9-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white" alt="Maven"/>
  <img src="https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql&logoColor=white" alt="MySQL"/>
  <img src="https://img.shields.io/badge/OpenCV-4.9-5C3EE8?style=for-the-badge&logo=opencv&logoColor=white" alt="OpenCV"/>
  <img src="https://img.shields.io/badge/License-Academic-green?style=for-the-badge" alt="License"/>
</p>

# 🏦 Banking Management System

A full-featured **Java Swing desktop application** for banking operations with **Aadhaar-based KYC verification**, **real-time face recognition**, and comprehensive financial services — built as an academic project at **Hindustan Institute of Technology and Science, Chennai**.

---

## ✨ Features

### 🔐 Authentication & Security
- **OTP-based email login** with async verification
- **Live face verification** via webcam using OpenCV Haar cascades
- **Face comparison** between Aadhaar photo and live capture
- **Admin portal** with role-based access

### 📄 Aadhaar Integration & KYC
- Upload Aadhaar documents (PDF, JPG, PNG)
- Automatic extraction of **name, DOB, gender, address, Aadhaar number** via Apache Tika
- Face extraction from Aadhaar card for identity verification
- Document storage in MySQL BLOB fields

### 💳 Banking Services
| Module | Capabilities |
|--------|-------------|
| **Pay** | Fund transfers, bill payments, UPI-style transactions |
| **Save** | Fixed deposits, recurring deposits, locker management |
| **Invest** | Demat account, stock trading, portfolio management |
| **Borrow** | Loan applications, EMI calculation, repayment tracking |

### 🛡️ Admin Portal
- Create customer accounts with cash deposit
- View and manage all accounts
- Send email notifications to customers
- Transaction monitoring and audit trail

---

## 🏗️ Tech Stack

| Layer | Technology |
|-------|-----------|
| **Language** | Java 17 |
| **GUI** | Java Swing (Material Design theme) |
| **Database** | MySQL 8.0 (primary) / H2 (dev fallback) |
| **Build** | Apache Maven |
| **Face Detection** | OpenCV 4.9 via JavaCV (Haar cascades) |
| **Document Parsing** | Apache Tika 2.9, Apache PDFBox 2.0 |
| **HTTP Client** | Apache HttpClient 5 |
| **Email** | Jakarta Mail 2.0 |
| **JSON** | Jackson Databind 2.15 |
| **Webcam** | Sarxos Webcam Capture 0.3 |

---

## 📁 Project Structure

```
banking-system/
├── pom.xml                          # Maven build configuration
├── README.md                        # This file
├── .gitignore
│
├── src/
│   ├── main/
│   │   ├── java/bank/
│   │   │   ├── model/
│   │   │   │   └── User.java                       # User entity with account details
│   │   │   ├── service/
│   │   │   │   ├── AadhaarParserService.java        # Aadhaar document parsing & extraction
│   │   │   │   ├── BankingServicePortalService.java # Service activation & management
│   │   │   │   ├── CustomerQueryService.java        # Customer support & queries
│   │   │   │   ├── DematTradingService.java         # Stock trading & demat operations
│   │   │   │   ├── DocumentService.java             # Document upload & storage
│   │   │   │   ├── EmailService.java                # OTP & notification emails
│   │   │   │   ├── FaceVerificationService.java     # Face detection & comparison (OpenCV)
│   │   │   │   ├── LoanService.java                 # Loan processing & EMI
│   │   │   │   ├── LockerService.java               # Bank locker management
│   │   │   │   ├── StockMarketService.java          # Market data & trading
│   │   │   │   └── TransactionService.java          # Transaction recording & audit
│   │   │   ├── ui/
│   │   │   │   ├── LoginFrame.java                  # Login with OTP verification
│   │   │   │   ├── MainMenuFrame.java               # Dashboard with card navigation
│   │   │   │   ├── CreateAccountFrame.java          # Account creation with Aadhaar
│   │   │   │   ├── PayMenuFrame.java                # Payment services
│   │   │   │   ├── SaveMenuFrame.java               # Savings & deposits
│   │   │   │   ├── InvestMenuFrame.java             # Investment & trading
│   │   │   │   ├── BorrowMenuFrame.java             # Loan services
│   │   │   │   ├── BankingServicesFrame.java        # Service catalog
│   │   │   │   ├── AdminPortalFrame.java            # Admin dashboard
│   │   │   │   ├── FaceComparisonDialog.java        # Side-by-side face comparison
│   │   │   │   ├── WebcamCaptureDialog.java         # Live webcam capture
│   │   │   │   └── ...                              # Other dialog classes
│   │   │   └── util/
│   │   │       └── DatabaseConnection.java          # JDBC connection manager
│   │   └── resources/
│   │       ├── database-schema.sql                  # Table definitions
│   │       ├── stored-procedures.sql                # SQL stored procedures
│   │       └── haarcascade_frontalface_default.xml   # OpenCV face detection model
│   └── test/
│       └── resources/
│           └── test-aadhaar.xml                     # Test fixture
│
├── database/                        # Database setup scripts
│   ├── database-schema.sql          # MySQL schema
│   ├── stored-procedures.sql        # Stored procedures
│   ├── setup-database.sh            # Automated DB setup
│   ├── setup-database-backup.sh     # Backup DB setup
│   └── backup_all_databases.sh      # Full backup script
│
└── docs/                            # Project documentation
    ├── PROJECT_REPORT.md            # Full academic project report
    ├── SYSTEM_ARCHITECTURE.md       # Architecture & design patterns
    ├── SETUP_GUIDE.md               # Detailed setup instructions
    ├── ADMIN_FEATURES_GUIDE.md      # Admin portal guide
    ├── FACE_VERIFICATION_ENHANCEMENT.md  # Face recognition docs
    ├── TESTING_DOCUMENTATION.md     # Test cases & results
    └── ...                          # Additional documentation
```

---

## 🚀 Prerequisites

| Requirement | Version | Notes |
|-------------|---------|-------|
| **JDK** | 17+ | [Download](https://adoptium.net/) |
| **Apache Maven** | 3.9+ | [Download](https://maven.apache.org/download.cgi) |
| **MySQL Server** | 8.0+ | [Download](https://dev.mysql.com/downloads/mysql/) — or use H2 for quick testing |
| **Webcam** | — | Required for face verification feature |

---

## ⚙️ Setup & Installation

### 1. Clone the Repository

```bash
git clone https://github.com/kruthinreddy95/BANKING-MANAGEMENT-SYSTEM.git
cd BANKING-MANAGEMENT-SYSTEM
```

### 2. Set Up the Database

**Option A — MySQL (Recommended for production):**
```bash
# Install MySQL (macOS)
brew install mysql
brew services start mysql

# Run the schema setup
mysql -u root -p < database/database-schema.sql
mysql -u root -p banking_system < database/stored-procedures.sql
```

**Option B — H2 In-Memory (Quick testing, no install required):**
The application falls back to H2 automatically if MySQL is not available.

### 3. Build the Project

```bash
mvn clean compile
```

### 4. Run the Application

```bash
mvn exec:java -Dexec.mainClass="bank.ui.LoginFrame"
```

Or compile and run directly:
```bash
mvn package -DskipTests
java -cp "target/classes:$(mvn dependency:build-classpath -q -DincludeScope=runtime -Dmdep.outputFile=/dev/stderr 2>&1)" bank.ui.LoginFrame
```

---

## 🗄️ Database Schema

The system uses the following core tables:

| Table | Purpose |
|-------|---------|
| `users` | Customer accounts, KYC data, balances |
| `transactions` | Complete financial audit trail |
| `documents` | Aadhaar files stored as BLOBs |
| `services` | Activated banking services per user |
| `loans` | Loan applications and EMI tracking |
| `fixed_deposits` | FD accounts with maturity dates |
| `recurring_deposits` | RD accounts with installment tracking |
| `lockers` | Bank locker assignments |
| `demat_accounts` | Demat & trading accounts |

> See [`database/database-schema.sql`](database/database-schema.sql) for full DDL.

---

## 📖 Documentation

Detailed documentation is available in the [`docs/`](docs/) directory:

| Document | Description |
|----------|-------------|
| [Project Report](docs/PROJECT_REPORT.md) | Full academic project report |
| [System Architecture](docs/SYSTEM_ARCHITECTURE.md) | Architecture layers & design patterns |
| [Setup Guide](docs/SETUP_GUIDE.md) | Step-by-step setup instructions |
| [Admin Features Guide](docs/ADMIN_FEATURES_GUIDE.md) | Admin portal usage |
| [Face Verification](docs/FACE_VERIFICATION_ENHANCEMENT.md) | Face recognition implementation details |
| [Database Setup](docs/COMPLETE_DATABASE_SETUP.md) | MySQL configuration & troubleshooting |
| [Testing Documentation](docs/TESTING_DOCUMENTATION.md) | Test cases and results |
| [Code Quality Standards](docs/CODE_QUALITY_STANDARDS.md) | Coding standards & best practices |

---

## 🧑‍💻 Team

**Hindustan Institute of Technology and Science, Chennai — 603 103**

Academic project submitted in partial fulfillment of the **Bachelor of Technology** degree (2024–2025).

---

## 📄 License

This project is developed for academic purposes at HITS, Chennai. All rights reserved.