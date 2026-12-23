-- PostgreSQL Production Schema for Electricity Billing Management System V3.0

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160),
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'STAFF', 'CUSTOMER')),
    linked_consumer_id VARCHAR(40),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS customers (
    id BIGSERIAL PRIMARY KEY,
    consumer_id VARCHAR(40) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    mobile VARCHAR(15) NOT NULL,
    email VARCHAR(160),
    address VARCHAR(255) NOT NULL,
    city VARCHAR(80) NOT NULL,
    state VARCHAR(80) NOT NULL,
    pin_code VARCHAR(10) NOT NULL,
    connection_type VARCHAR(20) NOT NULL CHECK (connection_type IN ('RESIDENTIAL', 'COMMERCIAL')),
    registration_date DATE NOT NULL,
    updated_at BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS meter_readings (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    previous_reading INT NOT NULL CHECK (previous_reading >= 0),
    current_reading INT NOT NULL CHECK (current_reading >= previous_reading),
    units_consumed INT NOT NULL CHECK (units_consumed >= 0),
    reading_date DATE NOT NULL,
    billing_month VARCHAR(7) NOT NULL,
    notes VARCHAR(255),
    updated_at BIGINT NOT NULL,
    CONSTRAINT uq_meter_customer_month UNIQUE (customer_id, billing_month)
);

CREATE TABLE IF NOT EXISTS bills (
    id BIGSERIAL PRIMARY KEY,
    bill_number VARCHAR(40) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    meter_reading_id BIGINT REFERENCES meter_readings(id) ON DELETE SET NULL,
    previous_reading INT NOT NULL,
    current_reading INT NOT NULL,
    units_consumed INT NOT NULL,
    energy_charge DOUBLE PRECISION NOT NULL,
    fixed_charge DOUBLE PRECISION NOT NULL,
    electricity_duty DOUBLE PRECISION NOT NULL,
    additional_charges DOUBLE PRECISION NOT NULL DEFAULT 0,
    subsidy_discount DOUBLE PRECISION NOT NULL DEFAULT 0,
    previous_outstanding DOUBLE PRECISION NOT NULL DEFAULT 0,
    total_payable DOUBLE PRECISION NOT NULL,
    paid_amount DOUBLE PRECISION NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL CHECK (status IN ('UNPAID', 'PARTIAL', 'PAID', 'CANCELLED')),
    bill_date DATE NOT NULL,
    due_date DATE NOT NULL,
    billing_month VARCHAR(7) NOT NULL,
    slab_breakdown_serialized TEXT,
    remarks VARCHAR(255),
    updated_at BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS payments (
    id BIGSERIAL PRIMARY KEY,
    receipt_number VARCHAR(40) NOT NULL UNIQUE,
    bill_id BIGINT NOT NULL REFERENCES bills(id) ON DELETE CASCADE,
    customer_id BIGINT NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    amount_paid DOUBLE PRECISION NOT NULL CHECK (amount_paid > 0),
    payment_date DATE NOT NULL,
    payment_method VARCHAR(20) NOT NULL CHECK (payment_method IN ('CASH', 'UPI', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER')),
    transaction_ref VARCHAR(80) NOT NULL,
    notes VARCHAR(255),
    updated_at BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS tariffs (
    id BIGSERIAL PRIMARY KEY,
    connection_type VARCHAR(20) NOT NULL UNIQUE CHECK (connection_type IN ('RESIDENTIAL', 'COMMERCIAL')),
    slab1_limit INT NOT NULL,
    slab1_rate DOUBLE PRECISION NOT NULL,
    slab2_limit INT NOT NULL,
    slab2_rate DOUBLE PRECISION NOT NULL,
    slab3_limit INT NOT NULL,
    slab3_rate DOUBLE PRECISION NOT NULL,
    slab4_rate DOUBLE PRECISION NOT NULL,
    fixed_charge DOUBLE PRECISION NOT NULL,
    duty_percent DOUBLE PRECISION NOT NULL,
    default_additional_charge DOUBLE PRECISION NOT NULL DEFAULT 0,
    subsidy_percent DOUBLE PRECISION NOT NULL DEFAULT 0,
    updated_at BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(120) NOT NULL,
    message VARCHAR(500) NOT NULL,
    category VARCHAR(30) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS app_settings (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL,
    updated_at BIGINT NOT NULL
);
