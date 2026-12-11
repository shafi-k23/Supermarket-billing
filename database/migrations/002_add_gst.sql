-- Phase 2 Migration 002: Add GST-inclusive tax tracking & optional customer GSTIN

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS hsn_code VARCHAR(15),
    ADD COLUMN IF NOT EXISTS gst_rate NUMERIC(5,2) NOT NULL DEFAULT 0.00;

ALTER TABLE products
    DROP CONSTRAINT IF EXISTS products_gst_rate_check;
ALTER TABLE products
    ADD CONSTRAINT products_gst_rate_check CHECK (gst_rate >= 0 AND gst_rate <= 28);

ALTER TABLE sales
    ADD COLUMN IF NOT EXISTS taxable_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS cgst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS sgst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS total_tax NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS customer_name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS customer_gstin VARCHAR(15);

ALTER TABLE sales
    DROP CONSTRAINT IF EXISTS sales_taxable_amount_check,
    DROP CONSTRAINT IF EXISTS sales_cgst_amount_check,
    DROP CONSTRAINT IF EXISTS sales_sgst_amount_check,
    DROP CONSTRAINT IF EXISTS sales_total_tax_check;

ALTER TABLE sales
    ADD CONSTRAINT sales_taxable_amount_check CHECK (taxable_amount >= 0),
    ADD CONSTRAINT sales_cgst_amount_check CHECK (cgst_amount >= 0),
    ADD CONSTRAINT sales_sgst_amount_check CHECK (sgst_amount >= 0),
    ADD CONSTRAINT sales_total_tax_check CHECK (total_tax >= 0);

ALTER TABLE sale_items
    ADD COLUMN IF NOT EXISTS hsn_code VARCHAR(15),
    ADD COLUMN IF NOT EXISTS gst_rate NUMERIC(5,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS taxable_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS cgst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS sgst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS gst_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00;

ALTER TABLE sale_items
    DROP CONSTRAINT IF EXISTS sale_items_gst_rate_check,
    DROP CONSTRAINT IF EXISTS sale_items_taxable_amount_check,
    DROP CONSTRAINT IF EXISTS sale_items_cgst_amount_check,
    DROP CONSTRAINT IF EXISTS sale_items_sgst_amount_check,
    DROP CONSTRAINT IF EXISTS sale_items_gst_amount_check;

ALTER TABLE sale_items
    ADD CONSTRAINT sale_items_gst_rate_check CHECK (gst_rate >= 0 AND gst_rate <= 28),
    ADD CONSTRAINT sale_items_taxable_amount_check CHECK (taxable_amount >= 0),
    ADD CONSTRAINT sale_items_cgst_amount_check CHECK (cgst_amount >= 0),
    ADD CONSTRAINT sale_items_sgst_amount_check CHECK (sgst_amount >= 0),
    ADD CONSTRAINT sale_items_gst_amount_check CHECK (gst_amount >= 0);

-- Backfill existing Phase 1 sales as 0% tax where taxable_amount was not set
UPDATE sales
SET taxable_amount = total_payable
WHERE taxable_amount = 0 AND total_tax = 0 AND total_payable > 0;

UPDATE sale_items
SET taxable_amount = line_total
WHERE taxable_amount = 0 AND gst_amount = 0 AND line_total > 0;

-- Assign standard retail GST slabs & HSN codes to the 20 seeded products (prices remain GST-inclusive)
UPDATE products SET hsn_code = '1006', gst_rate = 0.00 WHERE sku = 'GRC-001';  -- Basmati Rice
UPDATE products SET hsn_code = '0401', gst_rate = 0.00 WHERE sku = 'DRY-001';  -- Fresh Milk
UPDATE products SET hsn_code = '1101', gst_rate = 0.00 WHERE sku = 'GRC-002';  -- Whole Wheat Atta
UPDATE products SET hsn_code = '1512', gst_rate = 5.00 WHERE sku = 'GRC-003';  -- Sunflower Oil
UPDATE products SET hsn_code = '0713', gst_rate = 0.00 WHERE sku = 'GRC-004';  -- Toor Dal
UPDATE products SET hsn_code = '1701', gst_rate = 5.00 WHERE sku = 'GRC-005';  -- White Sugar
UPDATE products SET hsn_code = '2501', gst_rate = 0.00 WHERE sku = 'GRC-006';  -- Iodized Salt
UPDATE products SET hsn_code = '0902', gst_rate = 5.00 WHERE sku = 'BEV-001';  -- Assam Tea Powder
UPDATE products SET hsn_code = '2101', gst_rate = 18.00 WHERE sku = 'BEV-002'; -- Instant Coffee
UPDATE products SET hsn_code = '1905', gst_rate = 0.00 WHERE sku = 'BKR-001';  -- Brown Bread
UPDATE products SET hsn_code = '0405', gst_rate = 12.00 WHERE sku = 'DRY-002'; -- Salted Butter
UPDATE products SET hsn_code = '0407', gst_rate = 0.00 WHERE sku = 'DRY-003';  -- Farm Eggs
UPDATE products SET hsn_code = '0406', gst_rate = 5.00 WHERE sku = 'DRY-004';  -- Paneer
UPDATE products SET hsn_code = '2103', gst_rate = 12.00 WHERE sku = 'PKD-001'; -- Tomato Ketchup
UPDATE products SET hsn_code = '1902', gst_rate = 12.00 WHERE sku = 'PKD-002'; -- Instant Noodles
UPDATE products SET hsn_code = '1905', gst_rate = 18.00 WHERE sku = 'SNK-001'; -- Cream Biscuits
UPDATE products SET hsn_code = '2005', gst_rate = 12.00 WHERE sku = 'SNK-002'; -- Potato Chips
UPDATE products SET hsn_code = '3401', gst_rate = 18.00 WHERE sku = 'PER-001'; -- Bath Soap
UPDATE products SET hsn_code = '3306', gst_rate = 18.00 WHERE sku = 'PER-002'; -- Toothpaste
UPDATE products SET hsn_code = '3402', gst_rate = 18.00 WHERE sku = 'HSH-001'; -- Dishwash Liquid
