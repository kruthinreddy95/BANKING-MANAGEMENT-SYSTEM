# VSCode MySQL Connection - Step by Step Guide

## 🎯 Final Quick Reference

### Connection Parameters
```
Connection Name:  Banking MySQL
Host:             localhost
Port:             3306
Username:         root
Password:         11111111
Database:         bank_management
```

---

## 📱 Extension Installation (macOS/Windows/Linux)

### Method 1: GUI Installation
1. **Open VSCode**
2. **Click Extensions** (left sidebar, or `Cmd+Shift+X`)
3. **Search**: "MySQL"
4. **Look for**: "MySQL" by Microsoft (official)
5. **Click Install**
6. **Restart VSCode**

### Method 2: Command Line Installation
```bash
code --install-extension ms-mssql.mssql
# or
code --install-extension ms-vscode.mysql
```

---

## 🗄️ Adding Database Connection

### After Extension is Installed:

1. **Click MySQL icon** in left sidebar (looks like a database/cylinder)
   - If not visible, press `Cmd+Shift+P` and search "MySQL: Show MySQL"

2. **Click the "+" button** to add a new connection

3. **Fill in connection details**:
   ```
   ┌─────────────────────────────────────┐
   │ Connection Name: Banking MySQL      │
   │ Host: localhost                     │
   │ Port: 3306                          │
   │ Username: root                      │
   │ Password: 11111111                  │
   │ Database: bank_management           │
   └─────────────────────────────────────┘
   ```

4. **Press Enter** or **Test Connection**

5. **Connection appears** in the MySQL panel on the left

---

## 🧭 Navigating the Database

### Expanded View:
```
🗄️ Banking MySQL (connected)
  └📁 bank_management
    ├📋 admin_users
    │  ├🔑 admin_id
    │  ├📝 password
    │  ├👤 full_name
    │  ├📧 email
    │  ├🏷️  role
    │  ├✓ is_active
    │  ├⏰ last_login
    │  └📅 created_date
    ├📋 admin_access_log
    │  ├🔑 log_id
    │  ├👤 admin_id
    │  ├⏰ login_time
    │  ├✓ success
    │  ├📝 remarks
    │  └🌐 ip_address
    └📋 account
       ├🔑 id
       ├👤 userId
       ├🔐 password
       ├📝 name
       ├🆔 aadhaarNumber
       ├📅 dob
       ├⚧ gender
       ├📍 address
       └...
```

---

## 💻 Common Operations in VSCode

### View Table Data
1. **Right-click** on table name (e.g., `admin_users`)
2. **Select** "Show Records"
3. Table data displays in editor

### Run SQL Query
1. **Right-click** on database name (`bank_management`)
2. **Select** "New Query"
3. **Write SQL** in the editor
4. **Press** `Cmd+Enter` or `Ctrl+Enter` to execute

### Example Queries
```sql
-- View all admins
SELECT * FROM admin_users;

-- View login history
SELECT * FROM admin_access_log;

-- View all accounts
SELECT * FROM account;

-- Insert new admin
INSERT INTO admin_users (admin_id, password, full_name, email, role)
VALUES ('admin002', 'password123', 'John Doe', 'john@bank.com', 'ADMIN');
```

### Refresh Connection
- **Right-click** connection name
- **Select** "Refresh"

### Delete/Edit Connection
- **Right-click** connection name
- **Select** "Edit Connection" or "Delete Connection"

---

## 🔧 Troubleshooting

### Extension Not Showing Up
```bash
# Restart VSCode completely
# Go to Command Palette: Cmd+Shift+P
# Type: "MySQL: Show MySQL"
# Or reinstall: code --install-extension ms-vscode.mysql
```

### Connection Failed
|Error|Solution|
|-----|--------|
|"Access denied"|Check password = 11111111|
|"Can't connect to MySQL"|Start MySQL: `brew services start mysql`|
|"Unknown host"|Use 127.0.0.1 instead of localhost|
|"Connection timeout"|Check firewall, port 3306 not blocked|

### Database Not Showing
1. Close and reopen VSCode
2. Click the refresh icon next to the connection
3. Create database manually: `CREATE DATABASE bank_management;`

---

## 🚀 Complete Workflow

```bash
# 1. Start MySQL
brew services start mysql

# 2. Create database
mysql -u root -p11111111 << EOF
CREATE DATABASE IF NOT EXISTS bank_management;
EOF

# 3. Open VSCode and add connection
# (Follow steps above)

# 4. Run application
cd /Users/bavanibathini/BANKING
JAVA_HOME=/Users/bavanibathini/.jdk/jdk-21.0.8/jdk-21.0.8+9/Contents/Home \
/Users/bavanibathini/BANKING/apache-maven-3.9.9/bin/mvn spring-boot:run

# 5. View database from VSCode sidebar
# Expand "Banking MySQL" to see tables
# Right-click tables to view data
```

---

## 📞 Quick Help

| Task | Action |
|------|--------|
| **Add connection** | Click "+" in MySQL panel |
| **View tables** | Expand connection → database → tables |
| **View data** | Right-click table → "Show Records" |
| **Run query** | Right-click database → "New Query" |
| **Refresh** | Right-click connection → "Refresh" |
| **Edit connection** | Right-click connection → "Edit Connection" |
| **Delete connection** | Right-click connection → "Delete Connection" |

---

## ✅ Success Indicators

✓ Extension installed: MySQL icon visible in sidebar
✓ Connection added: "Banking MySQL" shows in panel
✓ Connected: Expand connection and see "bank_management"
✓ Tables created: Can see admin_users, admin_access_log, account
✓ Data accessible: Can right-click and view records

---

**You're all set! All dependencies are downloaded and ready to use.**
