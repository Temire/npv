CREATE TABLE admin_users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(255) NOT NULL,
    middle_name VARCHAR(255),
    last_name VARCHAR(255) NOT NULL,
    phone VARCHAR(20) UNIQUE, -- Ensure phone is unique
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    active  BIT(1) DEFAULT 1,
    created_by VARCHAR(50),
    created_date DATE,
    modified_by VARCHAR(50),
    modified_date DATE
);