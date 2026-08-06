# ✅ Banking Application Running with H2 Database

## Status: APPLICATION STARTED SUCCESSFULLY

The Banking application is now running on **http://localhost:8083** with an H2 in-memory database.

---

## 🚀 Quick Start

### Application Access
- **URL**: http://localhost:8083/login
- **Admin Login**: 
  - Username: `admin001`
  - Password: `Admin123!@#`

### Database Console (H2)
- **URL**: http://localhost:8083/h2-console
- **JDBC URL**: `jdbc:h2:mem:bankdb`
- **Username**: `sa`
- **Password**: (leave empty)

---

## 🔌 Connect H2 Database to VSCode

### Step 1: Install VSCode Database Extension

1. Open **VSCode**
2. Press **`Cmd+Shift+X`** (Mac) or **`Ctrl+Shift+X`** (Windows)
3. Search: **"Database Client"**
4. Install by: **Weijan Chen**
5. Reload VSCode

### Step 2: Add H2 Connection in VSCode

1. Click **Database icon** in left sidebar (looks like cylinder/database)
2. Click **"+"** button to add new connection
3. Select **"H2"** from the list
4. Fill in details:
   ```
   Connection Name:  Banking H2
   Host:             localhost
   Port:             (leave empty for in-memory)
   Database File:    bankdb
   Username:         sa
   Password:         (leave empty)
   ```
5. Click **Connect**

### Step 3: View Database in VSCode

Once connected:
- Expand "Banking H2" in the database panel
- You'll see the tables:
  - `admin_users` - Admin accounts
  - `admin_access_log` - Login history
  - `account` - User accounts
- Right-click any table to view data
- Right-click on connection to create new SQL query

---

## 📋 Available Tables

### 1. **admin_users**
Stores administrator accounts
- `admin_id` (Primary Key)
- `password`
- `full_name`
- `email`
- `role` (ADMIN, SUPER_ADMIN, OPERATOR)
- `is_active`
- `last_login`
- `created_date`

**Pre-loaded Admin**:
- ID: `admin001`
- Password: `Admin123!@#`
- Name: System Administrator

### 2. **admin_access_log**
Logs all admin login attempts
- `log_id` (Primary Key)
- `admin_id` (Foreign Key)
- `login_time`
- `success` (true/false)
- `remarks`
- `ip_address`

### 3. **account**
User bank accounts created through document scanning
- `id` (Primary Key)
- `userId`
- `password`
- `name`
- `aadhaarNumber`
- `dob`
- `gender`
- `address`
- `accountNumber`
- `debitCardNumber`
- `debitCardExpiry`
- `debitCardCvv`
- `and more...`

---

## 🔍 SQL Queries You Can Run

### View all admins
```sql
SELECT * FROM admin_users;
```

### View login history
```sql
SELECT * FROM admin_access_log ORDER BY login_time DESC;
```

### View all accounts
```sql
SELECT id, userId, name, gender, address FROM account;
```

### Count records
```sql
SELECT 
  (SELECT COUNT(*) FROM admin_users) as admin_count,
  (SELECT COUNT(*) FROM admin_access_log) as logs_count,
  (SELECT COUNT(*) FROM account) as accounts_count;
```

---

## ⚙️ Application Features Available

✅ **Document Scanning**
- Upload Aadhaar/Passport documents
- Extract: Name, Address, DOB, Gender, Aadhaar Number
- Auto-generate: User ID, Account Number, Debit Card Details

✅ **User Management**
- View all accounts from VSCode
- Check account details
- Verify extracted document data

✅ **Admin Panel**
- Login with `admin001` / `Admin123!@#`
- View access logs
- Manage accounts

✅ **Database Access**
- Browse tables in VSCode
- Run SQL queries
- Export data

---

## 📝 Application Configuration

**File**: `src/main/resources/application.properties`

Current settings (H2 Database):
```properties
server.port=8083
spring.datasource.url=jdbc:h2:mem:bankdb
spring.datasource.username=sa
spring.datasource.password=
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.hibernate.ddl-auto=create-drop
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

---

## 🔄 Database Lifecycle

Since H2 is **in-memory**:
- ✅ Data persists during app runtime
- ✅ Auto-created tables on startup
- ❌ Data cleared when app stops
- ⚠️ For persistent data, switch to MySQL or SQLite

---

## 💡 Tips

### Run in Background (Keep App Running)
```bash
# In one terminal window, run:
cd /Users/bavanibathini/BANKING
JAVA_HOME=/Users/bavanibathini/.jdk/jdk-21.0.8/jdk-21.0.8+9/Contents/Home \
/Users/bavanibathini/BANKING/apache-maven-3.9.9/bin/mvn spring-boot:run

# App stays running; open another terminal for other tasks
```

### Access Both App and Database
- **Terminal 1**: Run application (keep it running)
- **VSCode**: Use Database Client to browse tables
- **Browser**: Visit http://localhost:8083/login

### Future: Migrate to MySQL
When you successfully install MySQL:
1. Update `application.properties` with MySQL connection
2. Change `spring.jpa.hibernate.ddl-auto=create-drop` to `update`
3. Restart application
4. All existing data structure will work with MySQL

---

## 🆘 Troubleshooting

| Issue | Solution |
|-------|----------|
| **Port 8083 in use** | `lsof -i :8083` then `kill -9 <PID>` |
| **Can't see tables in VSCode** | Restart VSCode and click refresh icon |
| **H2 console won't load** | Check app is running: `curl http://localhost:8083` |
| **Database error on startup** | Check `application.properties` has correct H2 config |
| **Data disappeared** | Expected - H2 in-memory clears on app restart |

---

## 📞 Next Steps

### Option 1: Keep Using H2
✅ Run the application as-is
✅ Use VSCode Database Client to browse
✅ Perfect for development and testing

### Option 2: Switch to MySQL Later
1. Install MySQL when network is stable
2. Update `application.properties`
3. Restart application
4. See: `MYSQL_INSTALLATION_ALTERNATIVES.md`

### Option 3: Use Persistent SQLite
1. Update `application.properties` with SQLite config
2. Data saves to `banking.db` file
3. Survives app restarts

---

## ✨ Summary

| Component | Status | Details |
|-----------|--------|---------|
| **Application** | ✅ Running | http://localhost:8083 |
| **Database** | ✅ H2 In-Memory | jdbc:h2:mem:bankdb |
| **Admin Login** | ✅ Ready | admin001 / Admin123!@# |
| **H2 Console** | ✅ Available | http://localhost:8083/h2-console |
| **VSCode Integration** | ⏳ Ready to Setup | Install "Database Client" extension |
| **MySQL** | ⏸️ Optional | Install when network is stable |

---

**🎉 Everything is working! Open VSCode and add the H2 database connection to start browsing tables!**
