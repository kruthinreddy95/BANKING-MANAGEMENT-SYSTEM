#!/bin/bash

# Reset Banking System Database to Fresh State
echo "=================================================="
echo "Resetting Banking System Database..."
echo "=================================================="

# 1. Drop and recreate MySQL bank_management database if MySQL is accessible
if command -v mysql &> /dev/null; then
    echo "Dropping and recreating MySQL database 'bank_management'..."
    mysql -h 127.0.0.1 -u root -p12345678 -e "DROP DATABASE IF EXISTS bank_management; CREATE DATABASE bank_management;" 2>/dev/null || \
    mysql -h 127.0.0.1 -u root -proot -e "DROP DATABASE IF EXISTS bank_management; CREATE DATABASE bank_management;" 2>/dev/null || true
fi

# 2. Remove H2 database files if any
echo "Removing embedded H2 database files..."
rm -f ~/bank_management.mv.db ~/bank_management.trace.db ~/bank_management.db

# 3. Re-compile and initialize fresh database schema
echo "Initializing fresh database tables..."
mvn compile exec:java -Dexec.mainClass="bank.util.ResetDatabase"

echo ""
echo "Database reset complete!"
