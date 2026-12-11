# Supermarket POS & Billing System — Project Progress Tracker

This file tracks the full implementation across **Phase 1** and **Phase 2**. All core modules are completed and verified.

---

## Phase 1 — Completed

- [x] Spring Boot `4.2.0` + Java `25` Maven setup with PostgreSQL `18` (`supermarket` database).
- [x] Product & Stock APIs (`GET`, `POST`, `PUT`, `PATCH /stock`) with SKU/barcode uniqueness and pessimistic locking.
- [x] `@Transactional` Billing Engine (`POST /api/sales`) with exact `BigDecimal` math, `idempotency_key` duplicate protection, and `INV-YYYYMMDD-XXXX` numbering.
- [x] Sales History (`GET /api/sales`, `GET /api/sales/{id}`) and Dashboard (`GET /api/dashboard`).
- [x] Backup SQL scripts: `database/schema.sql`, `database/seed.sql`.
- [x] Step 7 Live Verification Checks (5/5 passed).

---

## Phase 2 — Completed

### 1. GST / Tax Engine (GST-Inclusive + Optional Customer GSTIN)
- [x] `database/migrations/002_add_gst.sql` — `hsn_code` and `gst_rate` on `products`; `taxable_amount`, `cgst_amount`, `sgst_amount`, `total_tax`, `customer_name`, `customer_gstin` on `sales` & `sale_items`.
- [x] Store config (`app.store.*`) exposed via `GET /api/config`.
- [x] Exact `BigDecimal` GST-inclusive extraction with proportional discount allocation + optional 15-character Indian GSTIN validation.
- [x] B2B / Retail Tax Invoice A4 print view with HSN, GST%, CGST/SGST breakdown, and optional Customer Name/GSTIN.

### 2. Authentication, Roles, Counters & Shifts
- [x] `database/migrations/003_auth_shifts_returns.sql` — `users`, `counters`, `shifts`, `sale_returns`, `sale_return_items`, and attribution columns on `sales`.
- [x] Spring Security session auth (`POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`) with `BCryptPasswordEncoder` and seeded local accounts (`admin` / `admin123`, `cashier` / `cashier123`).
- [x] Role-based access control: `ADMIN` manages products, stock, counters, staff, and reports; `CASHIER` handles billing, shifts, history, and returns.
- [x] Multi-counter management (`/api/counters`) and shift open/close cash drawer reconciliation (`/api/shifts/open`, `/api/shifts/{id}/close`, `/api/shifts/current`, `/api/shifts`).

### 3. Sales Returns & Refunds
- [x] Transactional `POST /api/returns` (`ReturnService`, `ReturnController`) with `idempotency_key`, remaining-quantity validation, exact post-discount refund + GST reversal, and atomic inventory restoration (`RET-YYYYMMDD-XXXX`).
- [x] Returns history (`GET /api/returns`, `GET /api/returns/{id}`) and printable A4 Credit Note / Refund Receipt.

### 4. Reporting & CSV Exports
- [x] Admin reporting endpoints (`GET /api/reports/summary`, `GET /api/reports/sales.csv`, `GET /api/reports/gst.csv`) with daily breakdown, GST slab summary, top-selling products, and low-stock reorder list.

### 5. Frontend, Automated Tests & Documentation
- [x] Polished Vanilla HTML/CSS/JS frontend in `src/main/resources/static/` with Login screen, role-aware navigation, keyboard shortcuts (`F2`, `F9`, `Enter`, `Esc`), POS cart, Returns modal, Shifts & Staff panel, Reports dashboard, and A4 print templates.
- [x] Comprehensive integration tests in `src/test/java/com/supermarket/PosIntegrationTests.java` and `SupermarketApplicationTests.java`.
- [x] Updated `README.md` (including architecture & learning guide) and `API.md`.
