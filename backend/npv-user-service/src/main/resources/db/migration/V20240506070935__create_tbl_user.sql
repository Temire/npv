CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(255) NOT NULL,
    middle_name VARCHAR(255),
    last_name VARCHAR(255) NOT NULL,
    phone VARCHAR(20) UNIQUE, -- Ensure phone is unique
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    profile_picture VARCHAR(255), -- Store file path or byte array
    id_type VARCHAR(50),
    id_number VARCHAR(50),
    id_file VARCHAR(255),
    address_line1 VARCHAR(255),
    address_line2 VARCHAR(255),
    city VARCHAR(255),
    state VARCHAR(255),
    country VARCHAR(255),
    postal_code VARCHAR(20),
    proof_of_address VARCHAR(255),
    registration_status VARCHAR(50) NOT NULL,
    kyc_status VARCHAR(50) NOT NULL,
    is_kyc_complete BIT(1) DEFAULT 0,
    role VARCHAR(50) NOT NULL,
    created_by VARCHAR(50),
    created_date DATE,
    modified_by VARCHAR(50),
    modified_date DATE
);

-- Add index on phone and email for faster lookups
CREATE INDEX idx_phone ON users (phone);
CREATE INDEX idx_email ON users (email);
