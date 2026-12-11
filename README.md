# Supermarket POS & Billing System (Full Phase 1 + Phase 2)

A complete, local, full-stack **Supermarket Point of Sale (POS) & Inventory Billing System** built with **Java 25**, **Spring Boot 4.2.0**, **Spring Security**, **PostgreSQL 18**, and **Vanilla HTML/CSS/JavaScript**.

---

## Implemented Features

### Core POS & Inventory (Phase 1)
- **Live Counter Dashboard**: Displays today's net sales, gross sales, included GST, bills, returns, catalog counts, and low/out-of-stock alerts.
- **Product & Inventory Management**: Search by name/SKU/barcode, filter by stock/status, add/edit products, and atomically restock inventory (`SELECT ... FOR UPDATE`).
- **POS Billing Screen**: Keyboard-friendly search/barcode scan (`F2`, `Enter`, `F9`, `Esc`), cart steppers capped at available stock, bill-level discount, quick cash buttons, and live change calculation.
- **Transactional Billing Engine**: Single `@Transactional` boundary locking products in sorted ID order, exact `BigDecimal` / `NUMERIC(10,2)` math, `idempotency_key` duplicate protection, and sequential `INV-YYYYMMDD-XXXX` invoice numbers.
- **Printable A4 Documents**: Monochrome `@media print` A4 Tax Invoices & Credit Notes via `window.print()`.

### Retail Operations (Phase 2)
- **GST-Inclusive Billing & Optional Customer GSTIN**:
  - Product prices are GST-inclusive (`0%`, `5%`, `12%`, `18%`, `28%`) with optional HSN codes.
  - Proportional bill-discount allocation across line items, extracting Taxable Value, CGST, and SGST (`taxable + tax == totalPayable` exact to the paisa).
  - Walk-in customers bill without a GSTIN (**Retail Tax Invoice**); business customers can optionally add Customer Name & 15-character GSTIN (**Tax Invoice (B2B)**).
- **Authentication & Role-Based Access (`ADMIN` / `CASHIER`)**:
  - Session-based Spring Security (`BCryptPasswordEncoder`).
  - Default seeded local accounts:
    - **Admin:** `admin` / `admin123` (full catalog, stock, counters, staff, reports, and POS)
    - **Cashier:** `cashier` / `cashier123` (POS billing, shifts, sales history/reprint, sales returns, view & add catalog items)
- **Multi-Counter & Shift Reconciliation**:
  - Open shifts on specific counters (`CTR-01`, `CTR-02`, or Admin-created counters) with an opening cash float.
  - Automatically attaches sales and returns to the cashier's open shift and computes expected drawer cash (`opening + cash sales - cash refunds`) and cash variance on close.
- **Sales Returns & Refunds**:
  - Partial or full item returns against any invoice (`RET-YYYYMMDD-XXXX`) with remaining-quantity checks, proportional GST reversal, `idempotency_key` protection, atomic stock restoration, and printable A4 Credit Note.
- **Admin Reports & CSV Exports**:
  - Date-range summary (net revenue, GST slab breakdown, daily totals, top-selling products, low-stock reorder list) plus downloadable `sales-report.csv` and `gst-summary.csv`.

---

## Learning Blueprint (How to Rebuild This Yourself)

If you want to rebuild this project step by step to learn how every piece connects:

1. **Database First (`database/schema.sql`, `database/seed.sql`, `database/migrations/`)**:
   - Start with `products`, `sales`, `sale_items` using `NUMERIC(10,2)` and `CHECK` constraints so PostgreSQL enforces non-negative stock/prices.
   - Add `users`, `counters`, `shifts`, `sale_returns`, `sale_return_items` for Phase 2.
2. **JPA Models & Repositories (`src/main/java/com/supermarket/model/` & `repository/`)**:
   - Map each table to a `@Entity` class (`Product`, `Sale`, `SaleItem`, `SaleReturn`, `SaleReturnItem`, `AppUser`, `Counter`, `Shift`).
   - Add `@Lock(LockModeType.PESSIMISTIC_WRITE)` queries (`findByIdForUpdate`) so two concurrent bills can't oversell the last unit in stock.
3. **Transactional Services (`src/main/java/com/supermarket/service/`)**:
   - Study `SaleService.createSale()` and `ReturnService.createReturn()`: validate everything first, sort IDs before row locking to avoid deadlocks, do all money math in `BigDecimal`, and wrap everything in `@Transactional`.
4. **REST Controllers & Security (`controller/`, `security/`, `exception/`)**:
   - Expose clean JSON DTOs (`dto/`), never raw JPA entities with lazy fields.
   - Configure role rules in `SecurityConfig` and centralize HTTP 400/404/409 responses in `GlobalExceptionHandler`.
5. **Vanilla JS Frontend (`src/main/resources/static/`)**:
   - `api.js` wraps `fetch()` with cookie sessions and unified error parsing.
   - `app.js` manages application state (`cart`, `user`, `currentShift`), renders tables cleanly with HTML escaping (`escapeHtml`), uses integer-paise arithmetic for exact UI previews, and uses `crypto.randomUUID()` for `idempotencyKey`.
   - `styles.css` uses `@media print` to hide app navigation and format only `#invoice-sheet` onto A4 paper.

---

## Running Locally

1. Ensure **PostgreSQL 18** is running on `localhost:5432` with database `supermarket`, and configure the `DB_PASSWORD` environment variable with the PostgreSQL password (`src/main/resources/application.properties` sets the server port to `8088`).
2. Run the app:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
3. Open `http://localhost:8088` in your browser and sign in with `admin` / `admin123` or `cashier` / `cashier123`.

## Running Tests

```powershell
.\mvnw.cmd test
```

See [API.md](API.md) for full endpoint documentation and [PROGRESS.md](PROGRESS.md) for module status.
