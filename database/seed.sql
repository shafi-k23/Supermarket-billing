-- Supermarket POS & Billing System (Phase 2 — GST-Inclusive Billing)
-- Sample Supermarket Products (20 items, including 1 out-of-stock item)

INSERT INTO products (name, sku, barcode, selling_price, available_stock, unit, hsn_code, gst_rate, is_active)
VALUES
    ('Basmati Rice 5 kg', 'GRC-001', '890100000001', 350.00, 40, 'bag', '1006', 0.00, TRUE),
    ('Fresh Milk 1 L', 'DRY-001', '890100000002', 60.00, 50, 'L', '0401', 0.00, TRUE),
    ('Whole Wheat Atta 5 kg', 'GRC-002', '890100000003', 240.00, 35, 'bag', '1101', 0.00, TRUE),
    ('Refined Sunflower Oil 1 L', 'GRC-003', '890100000004', 145.00, 30, 'L', '1512', 5.00, TRUE),
    ('Toor Dal 1 kg', 'GRC-004', '890100000005', 165.00, 25, 'kg', '0713', 0.00, TRUE),
    ('White Sugar 1 kg', 'GRC-005', '890100000006', 48.00, 60, 'kg', '1701', 5.00, TRUE),
    ('Iodized Salt 1 kg', 'GRC-006', '890100000007', 28.00, 80, 'pack', '2501', 0.00, TRUE),
    ('Assam Tea Powder 250 g', 'BEV-001', '890100000008', 135.00, 28, 'pack', '0902', 5.00, TRUE),
    ('Instant Coffee 100 g', 'BEV-002', '890100000009', 210.00, 20, 'jar', '2101', 18.00, TRUE),
    ('Brown Bread 400 g', 'BKR-001', '890100000010', 55.00, 18, 'pack', '1905', 0.00, TRUE),
    ('Salted Butter 100 g', 'DRY-002', '890100000011', 58.00, 24, 'pack', '0405', 12.00, TRUE),
    ('Farm Eggs (12 pcs)', 'DRY-003', '890100000012', 84.00, 30, 'tray', '0407', 0.00, TRUE),
    ('Paneer 200 g', 'DRY-004', '890100000013', 95.00, 15, 'pack', '0406', 5.00, TRUE),
    ('Tomato Ketchup 500 g', 'PKD-001', '890100000014', 120.00, 22, 'bottle', '2103', 12.00, TRUE),
    ('Instant Noodles 4-Pack', 'PKD-002', '890100000015', 56.00, 45, 'pack', '1902', 12.00, TRUE),
    ('Cream Biscuits 150 g', 'SNK-001', '890100000016', 30.00, 55, 'pack', '1905', 18.00, TRUE),
    ('Potato Chips 90 g', 'SNK-002', '890100000017', 40.00, 32, 'pack', '2005', 12.00, TRUE),
    ('Bath Soap 125 g', 'PER-001', '890100000018', 45.00, 50, 'pcs', '3401', 18.00, TRUE),
    ('Toothpaste 150 g', 'PER-002', '890100000019', 110.00, 26, 'tube', '3306', 18.00, TRUE),
    ('Dishwash Liquid 500 ml', 'HSH-001', '890100000020', 115.00, 0, 'bottle', '3402', 18.00, TRUE)
ON CONFLICT (sku) DO NOTHING;
