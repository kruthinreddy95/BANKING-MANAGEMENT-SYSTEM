#!/bin/bash

# Banking Application - VSCode Database Connection Setup Script
# This script helps setup MySQL connection in VSCode

echo "=========================================="
echo "Banking Application - Database Setup"
echo "=========================================="
echo ""

# Check if MySQL is installed
echo "Checking for MySQL installation..."
if command -v mysql &> /dev/null; then
    echo "✓ MySQL found: $(mysql --version)"
else
    echo "✗ MySQL not found. Please install MySQL first."
    echo "  On macOS: brew install mysql"
    echo "  On Ubuntu/Debian: sudo apt-get install mysql-server"
    exit 1
fi

echo ""
echo "=========================================="
echo "MySQL Connection Details:"
echo "=========================================="
echo "Host:     localhost"
echo "Port:     3306"
echo "Username: root"
echo "Password: 11111111"
echo "Database: bank_management"
echo ""
echo "=========================================="
echo "Testing MySQL Server..."
echo "=========================================="

# Try to connect to MySQL
if mysql -h localhost -u root -p11111111 -e "SELECT 1;" &> /dev/null; then
    echo "✓ MySQL Server is running and accessible!"
else
    echo "✗ Cannot connect to MySQL. Please ensure:"
    echo "  1. MySQL server is running"
    echo "  2. Root password is set to: 11111111"
    echo ""
    echo "To start MySQL on macOS:"
    echo "  brew services start mysql"
    echo ""
    exit 1
fi
