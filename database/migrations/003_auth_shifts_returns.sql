-- Phase 2 Migration 003: Users/Roles, Counters, Shifts, and Sales Returns

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    password_hash VARCHAR(120) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'CASHIER')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS counters (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS shifts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    counter_id BIGINT NOT NULL REFERENCES counters(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'CLOSED')),
    opening_cash NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (opening_cash >= 0),
    expected_cash NUMERIC(10,2),
    actual_cash NUMERIC(10,2) CHECK (actual_cash >= 0),
    cash_variance NUMERIC(10,2),
    notes VARCHAR(255),
    opened_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_shifts_user_status ON shifts (user_id, status);
CREATE INDEX IF NOT EXISTS idx_shifts_counter_status ON shifts (counter_id, status);

ALTER TABLE sales
    ADD COLUMN IF NOT EXISTS cashier_id BIGINT REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS counter_id BIGINT REFERENCES counters(id),
    ADD COLUMN IF NOT EXISTS shift_id BIGINT REFERENCES shifts(id);

CREATE TABLE IF NOT EXISTS sale_returns (
    id BIGSERIAL PRIMARY KEY,
    return_number VARCHAR(40) NOT NULL UNIQUE,
    sale_id BIGINT NOT NULL REFERENCES sales(id),
    idempotency_key UUID NOT NULL UNIQUE,
    user_id BIGINT REFERENCES users(id),
    counter_id BIGINT REFERENCES counters(id),
    shift_id BIGINT REFERENCES shifts(id),
    reason VARCHAR(255),
    total_refund NUMERIC(10,2) NOT NULL CHECK (total_refund >= 0),
    taxable_refund NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (taxable_refund >= 0),
    cgst_refund NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (cgst_refund >= 0),
    sgst_refund NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (sgst_refund >= 0),
    total_tax_refund NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (total_tax_refund >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sale_returns_sale_id ON sale_returns (sale_id);
CREATE INDEX IF NOT EXISTS idx_sale_returns_created_at ON sale_returns (created_at);

CREATE TABLE IF NOT EXISTS sale_return_items (
    id BIGSERIAL PRIMARY KEY,
    sale_return_id BIGINT NOT NULL REFERENCES sale_returns(id) ON DELETE CASCADE,
    sale_item_id BIGINT NOT NULL REFERENCES sale_items(id),
    product_id BIGINT NOT NULL REFERENCES products(id),
    product_name VARCHAR(150) NOT NULL,
    hsn_code VARCHAR(15),
    gst_rate NUMERIC(5,2) NOT NULL DEFAULT 0.00 CHECK (gst_rate >= 0 AND gst_rate <= 28),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_refund NUMERIC(10,2) NOT NULL CHECK (unit_refund >= 0),
    refund_total NUMERIC(10,2) NOT NULL CHECK (refund_total >= 0),
    taxable_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (taxable_amount >= 0),
    cgst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (cgst_amount >= 0),
    sgst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (sgst_amount >= 0),
    gst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (gst_amount >= 0)
);

-- Seed default local counters
INSERT INTO counters (code, name, is_active)
VALUES
    ('CTR-01', 'Counter #1 - Main', TRUE),
    ('CTR-02', 'Counter #2 - Express', TRUE)
ON CONFLICT (code) DO NOTHING;
