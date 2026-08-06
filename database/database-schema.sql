-- Create and Select Database
CREATE DATABASE IF NOT EXISTS bank_management;
USE bank_management;

-- Documents Table for storing uploaded Aadhaar documents
CREATE TABLE IF NOT EXISTS documents (
    document_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(50),
    document_type VARCHAR(50) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_content LONGBLOB NOT NULL,
    file_mime_type VARCHAR(100),
    file_size BIGINT,
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE,
    INDEX idx_user_id (user_id),
    INDEX idx_uploaded_at (uploaded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Document Metadata Table for extracted data
CREATE TABLE IF NOT EXISTS document_metadata (
    metadata_id INT AUTO_INCREMENT PRIMARY KEY,
    document_id INT NOT NULL,
    extraction_status VARCHAR(50),
    extracted_data JSON,
    extraction_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    extraction_error_message TEXT,
    FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE CASCADE,
    INDEX idx_document_id (document_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Audit Trail Table for tracking modifications
CREATE TABLE IF NOT EXISTS document_audit (
    audit_id INT AUTO_INCREMENT PRIMARY KEY,
    document_id INT,
    action VARCHAR(100) NOT NULL,
    performed_by VARCHAR(100),
    performed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    old_value TEXT,
    new_value TEXT,
    description TEXT,
    FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE SET NULL,
    INDEX idx_document_id (document_id),
    INDEX idx_performed_at (performed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- User Account Documents Mapping
CREATE TABLE IF NOT EXISTS user_documents (
    user_doc_id INT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(20),
    document_id INT NOT NULL,
    document_status VARCHAR(50) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE CASCADE,
    UNIQUE KEY unique_account_document (account_number, document_id),
    INDEX idx_account_number (account_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Extracted Aadhaar Data Table
CREATE TABLE IF NOT EXISTS aadhaar_data (
    aadhaar_id INT AUTO_INCREMENT PRIMARY KEY,
    document_id INT NOT NULL,
    aadhaar_number VARCHAR(20),
    name VARCHAR(255),
    dob DATE,
    gender VARCHAR(10),
    address TEXT,
    pincode VARCHAR(6),
    extraction_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (document_id) REFERENCES documents(document_id) ON DELETE CASCADE,
    UNIQUE KEY unique_document_aadhaar (document_id),
    INDEX idx_aadhaar_number (aadhaar_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
