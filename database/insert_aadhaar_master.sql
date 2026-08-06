-- SQL Script to insert/upload test records into aadhaar_master table
-- You can run this in your MySQL client or VS Code Database Client extension.

CREATE DATABASE IF NOT EXISTS bank_management;
USE bank_management;

-- 1. Insert record for Sanjay B A (Sample test document)
INSERT INTO aadhaar_master (aadhaar_number, full_name, dob, gender, address, mobile, email)
VALUES ('228837233949', 'Sanjay B A', '01/05/2008', 'Male', 'S/O Akkalappa, Budibetta Post,Pavagada Talluku, budibetta, DIST: Tumkur, Karnataka - 572141', '9900413856', 'sanjay.ba@gmail.com')
ON DUPLICATE KEY UPDATE 
    full_name = VALUES(full_name),
    dob = VALUES(dob),
    gender = VALUES(gender),
    address = VALUES(address);

-- 2. Insert record for Ravindra Kumar Singh (Sample test document)
INSERT INTO aadhaar_master (aadhaar_number, full_name, dob, gender, address, mobile, email)
VALUES ('123456789012', 'Ravindra Kumar Singh', '15/06/1985', 'Male', 'D-123, Rajendra Nagar, New Delhi, Delhi-110060', '9876543211', 'ravindra@example.com')
ON DUPLICATE KEY UPDATE 
    full_name = VALUES(full_name),
    dob = VALUES(dob),
    gender = VALUES(gender),
    address = VALUES(address);

-- 3. Query all records in aadhaar_master
SELECT * FROM aadhaar_master;
