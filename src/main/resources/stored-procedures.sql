-- Stored Procedures for Document Management

-- 1. Insert a new document
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_insert_document(
    IN p_user_id VARCHAR(50),
    IN p_document_type VARCHAR(50),
    IN p_file_name VARCHAR(255),
    IN p_file_content LONGBLOB,
    IN p_file_mime_type VARCHAR(100),
    IN p_file_size BIGINT,
    OUT p_document_id INT
)
BEGIN
    INSERT INTO documents (user_id, document_type, file_name, file_content, file_mime_type, file_size)
    VALUES (p_user_id, p_document_type, p_file_name, p_file_content, p_file_mime_type, p_file_size);
    SET p_document_id = LAST_INSERT_ID();
END $$
DELIMITER ;

-- 2. Get document by ID
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_get_document(
    IN p_document_id INT
)
BEGIN
    SELECT * FROM documents WHERE document_id = p_document_id;
END $$
DELIMITER ;

-- 3. Store extracted Aadhaar data
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_insert_aadhaar_data(
    IN p_document_id INT,
    IN p_aadhaar_number VARCHAR(20),
    IN p_name VARCHAR(255),
    IN p_dob DATE,
    IN p_gender VARCHAR(10),
    IN p_address TEXT,
    IN p_pincode VARCHAR(6),
    OUT p_aadhaar_id INT
)
BEGIN
    INSERT INTO aadhaar_data (document_id, aadhaar_number, name, dob, gender, address, pincode)
    VALUES (p_document_id, p_aadhaar_number, p_name, p_dob, p_gender, p_address, p_pincode);
    SET p_aadhaar_id = LAST_INSERT_ID();
END $$
DELIMITER ;

-- 4. Store document metadata and extraction status
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_insert_document_metadata(
    IN p_document_id INT,
    IN p_extraction_status VARCHAR(50),
    IN p_extracted_data JSON,
    IN p_error_message TEXT,
    OUT p_metadata_id INT
)
BEGIN
    INSERT INTO document_metadata (document_id, extraction_status, extracted_data, extraction_error_message)
    VALUES (p_document_id, p_extraction_status, p_extracted_data, p_error_message);
    SET p_metadata_id = LAST_INSERT_ID();
END $$
DELIMITER ;

-- 5. Insert audit log entry
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_insert_audit_log(
    IN p_document_id INT,
    IN p_action VARCHAR(100),
    IN p_performed_by VARCHAR(100),
    IN p_old_value TEXT,
    IN p_new_value TEXT,
    IN p_description TEXT
)
BEGIN
    INSERT INTO document_audit (document_id, action, performed_by, old_value, new_value, description)
    VALUES (p_document_id, p_action, p_performed_by, p_old_value, p_new_value, p_description);
END $$
DELIMITER ;

-- 6. Get Aadhaar data by document ID
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_get_aadhaar_data(
    IN p_document_id INT
)
BEGIN
    SELECT * FROM aadhaar_data WHERE document_id = p_document_id;
END $$
DELIMITER ;

-- 7. Get document audit trail
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_get_document_audit_trail(
    IN p_document_id INT
)
BEGIN
    SELECT * FROM document_audit WHERE document_id = p_document_id ORDER BY performed_at DESC;
END $$
DELIMITER ;

-- 8. Update document status
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_update_document_status(
    IN p_document_id INT,
    IN p_is_active BOOLEAN
)
BEGIN
    UPDATE documents SET is_active = p_is_active WHERE document_id = p_document_id;
END $$
DELIMITER ;

-- 9. Get all documents for user
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_get_user_documents(
    IN p_user_id VARCHAR(50)
)
BEGIN
    SELECT * FROM documents WHERE user_id = p_user_id AND is_active = TRUE ORDER BY uploaded_at DESC;
END $$
DELIMITER ;

-- 10. Link document to account
DELIMITER $$
CREATE PROCEDURE IF NOT EXISTS sp_link_document_to_account(
    IN p_account_number VARCHAR(20),
    IN p_document_id INT,
    OUT p_user_doc_id INT
)
BEGIN
    INSERT INTO user_documents (account_number, document_id, document_status)
    VALUES (p_account_number, p_document_id, 'ACTIVE');
    SET p_user_doc_id = LAST_INSERT_ID();
END $$
DELIMITER ;
