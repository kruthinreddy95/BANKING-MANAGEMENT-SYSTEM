# Backend & Database Backup

This folder contains all files needed to restore or migrate the backend databases (MySQL and H2) for the BANKING project.

## Contents
- database-schema.sql (MySQL schema)
- stored-procedures.sql (MySQL stored procedures)
- setup-database.sh (Database setup script)
- .mysql-local/data/ (Raw MySQL data directory)
- banking.db or H2 .mv.db file (if present)
- Documentation: DATABASE_CONNECTION_GUIDE.md, DATABASE_SETUP_SUMMARY.md, H2_DATABASE_SETUP.md, MYSQL_INSTALLATION_ALTERNATIVES.md, VSCODE_MYSQL_SETUP.md

## Optional (for portable backup)
- mysql_backup.sql (mysqldump export, if created)
- backup_h2.sql (H2 export, if created)

---
Copy all these files/folders to a safe location or cloud drive for full backend/database backup.
