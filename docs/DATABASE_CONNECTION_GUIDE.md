# VSCode MySQL Database Setup Guide

## Step 1: Install Required VSCode Extension

1. Open VSCode
2. Press `Cmd+Shift+X` (Mac) or `Ctrl+Shift+X` (Windows/Linux) to open Extensions
3. Search for "MySQL" and install the official MySQL extension by Microsoft (or "MySQL" by Jul Okai)
4. Alternatively, install "Database Client" by Weijan Chen which supports multiple database types

## Step 2: Create MySQL Database Connection in VSCode

### Using MySQL Extension:

1. Open VSCode Command Palette (`Cmd+Shift+P` on Mac or `Ctrl+Shift+P` on Windows/Linux)
2. Type "MySQL: Add Connection" and select it
3. Configure the connection with these details:
   - **Host**: localhost
   - **Port**: 3306
   - **Username**: root
   - **Password**: 11111111
   - **Database**: (leave empty initially, or type: bank_management)

4. Click "Connect" or "Test Connection"
5. The connection should appear in the MySQL explorer sidebar

## Step 3: Access the Database

Once connected, you can:
- View all databases
- Expand the `bank_management` database
- View tables (users, admin_users, admin_access_log, etc.)
- Run SQL queries
- View table structures
- Execute SQL scripts

## Step 4: Verify MySQL Server is Running

Before connecting, ensure MySQL is running:

**On Mac (using Homebrew):**
```bash
brew services start mysql
# or if you have it installed differently
sudo /usr/local/mysql/support-files/mysql.server start
```

**Check if MySQL is running:**
```bash
mysql -u root -p
# Enter password: 11111111
# If successful, you'll see: mysql>
# Type: exit
```

## Step 5: Create Database Manually (if needed)

If the database doesn't exist, create it:

```sql
CREATE DATABASE IF NOT EXISTS bank_management;
USE bank_management;
```

## Alternative: Using Database Client Extension

1. Search for "Database Client" by Weijan Chen
2. Install it
3. Click the Database icon in the left sidebar
4. Click "+" to add a new connection
5. Select MySQL
6. Fill in:
   - **Name**: Banking MySQL
   - **Host**: 127.0.0.1
   - **Port**: 3306
   - **User**: root
   - **Password**: 11111111
   - **Database**: bank_management

## Troubleshooting

If connection fails:
1. Verify MySQL is running
2. Check username and password are correct
3. Ensure MySQL port 3306 is accessible
4. Try connecting via terminal: `mysql -h localhost -u root -p`
5. If using Docker or specific MySQL installation, adjust host/port accordingly

## Tables Created by Application

Once the application runs, these tables will be auto-created:
- `admin_users` - Administrator accounts
- `admin_access_log` - Admin login history
- `account` - User accounts (from JPA entity)

You can view and manage all these from VSCode!
