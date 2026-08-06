# MySQL Installation Issues - Alternative Solutions

## Current Status
Due to macOS 13 compatibility issues with Homebrew and network connectivity problems, direct MySQL installation via Homebrew is encountering difficulties. However, we have **three alternative solutions**:

---

## Solution 1: Use H2 Database (Recommended - Works Now)

The application is already configured to work with H2 in-memory database as a fallback. This requires NO external installation.

### Steps:
1. **Update application.properties** to use H2:
```properties
server.port=8083
spring.datasource.url=jdbc:h2:mem:bankdb
spring.datasource.username=sa
spring.datasource.password=
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect

# H2 Console access (optional)
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

2. **Run the application**:
```bash
cd /Users/bavanibathini/BANKING
JAVA_HOME=/Users/bavanibathini/.jdk/jdk-21.0.8/jdk-21.0.8+9/Contents/Home \
/Users/bavanibathini/BANKING/apache-maven-3.9.9/bin/mvn spring-boot:run
```

3. **Access H2 Console** in VSCode:
- Install "Database Client" extension
- Open: http://localhost:8083/h2-console
- You can browse and query data from VSCode

---

## Solution 2: Manual MySQL Installation

If you want to install MySQL manually:

### Option A: Download DMG from MySQL Website
1. Visit: https://dev.mysql.com/downloads/mysql/
2. Select macOS (Apple Silicon ARM64 if you have Apple Silicon Mac)
3. Download the DMG file
4. Open and follow installation wizard
5. Start MySQL from System Preferences → MySQL
6. Set root password

### Option B: MacPorts (Alternative Package Manager)
```bash
# Install MacPorts from: https://www.macports.org/install.php
# Then install MySQL:
sudo port install mysql8 +server
```

### Option C: Wait for Network Fix
Once internet connectivity is restored for package downloads:
```bash
brew install mysql
brew services start mysql
mysql_secure_installation  # Set password to: 11111111
```

---

## Solution 3: Use SQLite (File-Based Database)

SQLite is built-in and requires no installation:

```properties
server.port=8083
spring.datasource.url=jdbc:sqlite:banking.db
spring.datasource.username=
spring.datasource.password=
spring.datasource.driver-class-name=org.sqlite.JDBC
spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.SQLiteDialect
```

Add dependency to `pom.xml`:
```xml
<dependency>
    <groupId>org.xerial</groupId>
    <artifactId>sqlite-jdbc</artifactId>
    <version>3.45.0.0</version>
</dependency>
```

---

## Recommended Setup Now: H2 + VSCode Database Client

### Step 1: Update Configuration
Replace content of `src/main/resources/application.properties` with H2 settings above

### Step 2: Install VSCode Extension
1. Open VSCode
2. Press `Cmd+Shift+X`
3. Search: "Database Client"
4. Install by: **Weijan Chen**

### Step 3: Run Application
```bash
cd /Users/bavanibathini/BANKING
JAVA_HOME=/Users/bavanibathini/.jdk/jdk-21.0.8/jdk-21.0.8+9/Contents/Home \
/Users/bavanibathini/BANKING/apache-maven-3.9.9/bin/mvn spring-boot:run
```

### Step 4: Connect in VSCode
1. Click Database icon in sidebar
2. Click "+" to add connection
3. Select "H2"
4. Set connection name: "Banking H2"
5. File path: `banking.db` or `mem:bankdb`
6. Done!

---

## Troubleshooting Checklist

| Issue | Solution |
|-------|----------|
| Brew downloads fail | Check internet connectivity: `ping apple.com` |
| MySQL not found after install | Restart terminal and try: `brew link mysql` |
| Permission errors | Try: `sudo brew install mysql` |
| macOS 13 compatibility | Use SQLite or H2 instead |
| VSCode can't connect | Restart VSCode and application |

---

## Next Steps

1. **Immediate (Use H2 Now)**:
   - Update `application.properties` to H2 config
   - Install "Database Client" VSCode extension
   - Run application
   - Connect from VSCode

2. **When Internet Works**:
   - Try `brew install mysql` again
   - Or download MySQL DMG manually
   - Update config back to MySQL
   - Restart application

3. **Permanent Solution**:
   - Once MySQL is installed and running
   - Update `application.properties` with MySQL config
   - Restart application
   - All data will persist in MySQL

---

## File Locations

- **Application Config**: `src/main/resources/application.properties`
- **Database Connection Class**: `src/main/java/com/example/banking/util/DatabaseConnection.java`
- **H2 Console**: `http://localhost:8083/h2-console` (after updating config)

---

## Quick Command to Switch to H2

```bash
# Update application.properties to H2 mode:
cat > /Users/bavanibathini/BANKING/src/main/resources/application.properties << 'EOF'
server.port=8083
spring.datasource.url=jdbc:h2:mem:bankdb
spring.datasource.username=sa
spring.datasource.password=
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
EOF

# Then run:
JAVA_HOME=/Users/bavanibathini/.jdk/jdk-21.0.8/jdk-21.0.8+9/Contents/Home \
/Users/bavanibathini/BANKING/apache-maven-3.9.9/bin/mvn clean compile spring-boot:run
```

---

**Status**: Choose Solution 1 (H2) for immediate use, then upgrade to MySQL when network is stable.
