#!/bin/bash
# Backup MySQL database to SQL file
mysqldump -u root -p bank_management > mysql_backup.sql

# Backup H2 database (if using file-based H2)
# java -cp h2*.jar org.h2.tools.Script -url jdbc:h2:~/bank_management -user sa -script backup_h2.sql

echo "Backups created: mysql_backup.sql, backup_h2.sql (if H2 used)"
