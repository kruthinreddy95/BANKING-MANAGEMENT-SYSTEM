# Banking Management System

A comprehensive Java-based banking application with Swing GUI and SQL database backend.

## 📋 Features

- **User Management**: Create accounts, manage user profiles
- **Account Operations**: Check balance, deposit, withdraw
- **Loan Management**: Apply for loans, manage borrowing
- **Investment Services**: Manage investment accounts
- **Payment Processing**: Handle payments and transfers
- **Database**: Secure MySQL/SQL database backend

## 🏗️ Project Structure

```
src/
├── bank/
│   ├── model/           # Data models (User, Account, etc.)
│   ├── ui/              # GUI Frames (Swing)
│   │   ├── LoginFrame.java
│   │   ├── CreateAccountFrame.java
│   │   ├── MainMenuFrame.java
│   │   ├── SaveMenuFrame.java
│   │   ├── PayMenuFrame.java
│   │   ├── BorrowMenuFrame.java
│   │   └── InvestMenuFrame.java
│   └── util/            # Database utilities
│       └── DatabaseConnection.java
```

## 🛠️ Technologies

- **Language**: Java
- **GUI**: Swing (AWT)
- **Database**: SQL
- **IDE**: Eclipse/IntelliJ

## 📊 Database

Located in the database backup folder:
- `database-schema.sql` - Table definitions
- `stored-procedures.sql` - Database procedures
- `database_backup.sql` - Complete backup

## 🚀 How to Run

1. Set up the database using provided SQL files
2. Configure database connection in `DatabaseConnection.java`
3. Compile: `javac -d bin src/bank/*/*.java`
4. Run the application

## 📝 File Descriptions

### Model Layer
- **User.java**: User data model with getters/setters

### UI Layer
- **LoginFrame.java**: Authentication interface
- **CreateAccountFrame.java**: New account creation
- **MainMenuFrame.java**: Main menu navigation
- **SaveMenuFrame.java**: Savings operations
- **PayMenuFrame.java**: Payment processing
- **BorrowMenuFrame.java**: Loan management
- **InvestMenuFrame.java**: Investment services

### Utility Layer
- **DatabaseConnection.java**: Database connection management

---

**Status**: ✅ Complete & Organized
**Last Updated**: June 2026
