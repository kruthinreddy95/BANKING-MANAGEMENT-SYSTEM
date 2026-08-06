# Complete Database Setup Guide for Banking Application

## Prerequisites Installation

### 1. Install MySQL Server

#### macOS (using Homebrew):
```bash
# Install Homebrew if not already installed
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"

# Install MySQL
brew install mysql

# Start MySQL
brew services start mysql

# Verify installation
mysql --version
```

#### macOS (using DMG installer):
Visit: https://dev.mysql.com/downloads/mysql/
Download and install the macOS installer DMG file

#### Windows (using MSI installer):
1. Download MySQL from: https://dev.mysql.com/downloads/mysql/
2. Run the MSI installer
3. Follow the installation wizard
4. During setup, set root password to: `11111111`

#### Linux (Ubuntu/Debian):
```bash
sudo apt-get update
sudo apt-get install mysql-server

# Secure MySQL installation
sudo mysql_secure_installation

# Start MySQL service
sudo systemctl start mysql
sudo systemctl enable mysql
```

### 2. Verify MySQL Installation

```bash
# Check MySQL version
mysql --version

# Connect to MySQL (will prompt for password)
mysql -u root -p
# Enter password: 11111111

# Inside MySQL shell
SHOW DATABASES;
EXIT;
```

### 3. Create Database

```bash
mysql -u root -p11111111 << EOF
CREATE DATABASE IF NOT EXISTS bank_management;
USE bank_management;
EXIT;
EOF
```

---

## VSCode Setup

### Step 1: Install MySQL Extension

1. **Open VSCode**
2. **Press `Cmd+Shift+X`** (Mac) or **`Ctrl+Shift+X`** (Windows/Linux)
3. **Search for "MySQL"**
4. **Install "MySQL" extension by Microsoft** (or "MySQL" by Aug)
5. **Restart VSCode**

### Step 2: Add MySQL Connection in VSCode

1. Open VSCode
2. Look for the **MySQL icon** in the left sidebar (it looks like a database cylinder)
3. Click the **"+"** button to add a new connection
4. Fill in the connection details:

```
Connection Name:  Banking MySQL
Host:             127.0.0.1 or localhost
Port:             3306
Username:         root
Password:         11111111
Database:         bank_management
```

5. **Test Connection** - if successful, you'll see ✓
6. The connection will appear in the sidebar

### Step 3: View Database in VSCode

Once connected:
- Expand "Banking MySQL" to see databases
- Expand "bank_management" to see tables
- Expand tables to see columns
- Right-click on tables to run queries
- Click the SQL file icon to open query editor

---

## Alternative: Using Database Client Extension

If you prefer a different UI:

1. **Search for "Database Client"** by Weijan Chen
2. **Install it**
3. Click the **Database icon** (looks like a cylinder/database)
4. Click **"+"** to add connection
5. Select **MySQL**
6. Enter same credentials as above

---

## Application Database Setup

### Automatic Tables Creation

When you run the application, it will automatically create these tables:

1. **admin_users** - Stores admin accounts
   - admin_id (PK)
   - password
   - full_name
   - email
   - role (SUPER_ADMIN, ADMIN, OPERATOR)
   - is_active
   - last_login
   - created_date

2. **admin_access_log** - Logs admin logins
   - log_id (PK)
   - admin_id (FK)
   - login_time
   - success (boolean)
   - remarks
   - ip_address

3. **account** - User accounts (from JPA entity)
   - id (PK)
   - userId
   - password
   - name
   - aadhaarNumber
   - dob
   - gender
   - address
   - accountNumber
   - debitCardNumber
   - debitCardExpiry
   - debitCardCvv
   - And other fields...

### Manual Table Creation (Optional)

If tables don't auto-create, run:

```sql
CREATE TABLE admin_users (
  admin_id VARCHAR(50) PRIMARY KEY,
  password VARCHAR(100) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(100) NOT NULL,
  role ENUM('SUPER_ADMIN', 'ADMIN', 'OPERATOR') DEFAULT 'ADMIN',
  is_active BOOLEAN DEFAULT TRUE,
  last_login TIMESTAMP NULL,
  created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT IGNORE INTO admin_users (admin_id, password, full_name, email, role) 
VALUES ('admin001', 'Admin123!@#', 'System Administrator', 'admin@bankmanagementsystem.in', 'SUPER_ADMIN');
```

---

## Run the Application

Once MySQL is set up and VSCode connection is configured:

```bash
cd /Users/bavanibathini/BANKING

# Set Java home and run
JAVA_HOME=/Users/bavanibathini/.jdk/jdk-21.0.8/jdk-21.0.8+9/Contents/Home \
/Users/bavanibathini/BANKING/apache-maven-3.9.9/bin/mvn spring-boot:run
```

The application will:
1. Connect to MySQL
2. Create tables if they don't exist
3. Initialize admin user
4. Start web server on http://localhost:8083
5. Open the login page automatically

---

## Quick Verification Checklist

- [ ] MySQL is installed and running
- [ ] Can connect via terminal: `mysql -u root -p11111111`
- [ ] Database `bank_management` exists
- [ ] VSCode MySQL extension is installed
- [ ] VSCode connection is added and tested
- [ ] All Maven dependencies are downloaded
- [ ] Application builds successfully

---

## Troubleshooting

### MySQL Connection Refused
```bash
# Check if MySQL is running
ps aux | grep mysql

# Start MySQL (macOS)
brew services start mysql

# Start MySQL (Linux)
sudo systemctl start mysql
```

### Wrong Password
```bash
# Reset MySQL root password (macOS)
mysql -u root
# Inside MySQL:
ALTER USER 'root'@'localhost' IDENTIFIED BY '11111111';
FLUSH PRIVILEGES;
EXIT;
```

### VSCode Can't Find MySQL
1. Restart VSCode completely
2. Reinstall the extension
3. Check if MySQL extension appears in left sidebar
4. Extension might be under a "Database" or "SQL" section

### Connection Timeout
- Check firewall settings
- Ensure port 3306 is not blocked
- Verify MySQL is listening on 127.0.0.1:3306
- Try: `mysql -h 127.0.0.1 -u root -p11111111`

---

## Dependencies Downloaded

All required dependencies are downloaded via Maven:
- Spring Boot Framework
- Spring Data JPA
- MySQL JDBC Driver
- Apache Tika (for document parsing)
- Jackson JSON processor
- JUnit for testing
- And more...

Total size: ~92MB in `/target/banking-0.0.1-SNAPSHOT.jar`

All dependencies are cached in `~/.m2/repository/` for offline use.
