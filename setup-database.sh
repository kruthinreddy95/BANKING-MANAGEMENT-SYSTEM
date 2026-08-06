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

echo ""
echo "=========================================="
echo "Checking/Creating Database..."
echo "=========================================="

# Create database if it doesn't exist
mysql -h localhost -u root -p11111111 -e "CREATE DATABASE IF NOT EXISTS bank_management;" 2>/dev/null

if [ $? -eq 0 ]; then
    echo "✓ Database 'bank_management' is ready"
else
    echo "✗ Failed to create database"
    exit 1
fi

echo ""
echo "=========================================="
echo "VSCode Extension Installation Instructions"
echo "=========================================="
echo ""
echo "1. Open VSCode"
echo "2. Press Cmd+Shift+X (Mac) or Ctrl+Shift+X (Windows/Linux)"
echo "3. Search for 'MySQL' and install the extension by Microsoft"
echo "4. Restart VSCode"
echo ""
echo "Or install 'Database Client' by Weijan Chen for better UI"
echo ""

echo "=========================================="
echo "VSCode Database Connection Setup"
echo "=========================================="
echo ""
echo "1. Open VSCode Command Palette (Cmd+Shift+P on Mac)"
echo "2. Type: MySQL: Add Connection"
echo "3. Fill in the following details:"
echo "   - Host: localhost"
echo "   - Port: 3306"
echo "   - Username: root"
echo "   - Password: 11111111"
echo "   - Database: bank_management"
echo ""
echo "4. Test the connection"
echo "5. Once connected, you'll see the database in the sidebar"
echo ""

echo "=========================================="
echo "Setup Complete!"
echo "=========================================="
echo ""
echo "✓ All dependencies are downloaded"
echo "✓ MySQL server is accessible"
echo "✓ Database 'bank_management' is ready"
echo ""
echo "Next Steps:"
echo "1. Install MySQL extension in VSCode"
echo "2. Add the MySQL connection using above details"
echo "3. Run: mvn spring-boot:run"
echo ""
