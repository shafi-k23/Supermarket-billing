# Supermarket POS API Documentation

Base URL: `http://localhost:8088` (configured via `server.port` in `src/main/resources/application.properties`)

All monetary values use 2 decimal places (`NUMERIC(10,2)` / `BigDecimal`). All endpoints except `/api/auth/**` and `/api/config` require an authenticated session cookie.

---

## Error Format

```json
{
  "timestamp": "2026-12-09T22:45:00.123456",
  "status": 400,
  "error": "Bad Request",
  "message": "Cash received (50.00) must be at least total payable (80.00)",
  "fieldErrors": {}
}
```
- `400 Bad Request`: Validation failures, insufficient stock, excess return qty, invalid GSTIN, insufficient cash.
- `401 Unauthorized`: Not logged in.
- `403 Forbidden`: Authenticated as `CASHIER` attempting an `ADMIN`-only endpoint.
- `404 Not Found`: Missing resource ID.
- `409 Conflict`: Duplicate SKU/barcode/username/counter code, or concurrent open shift conflict.

---

## 1. Auth & Store Config

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/config` | Public | Store name, address, and store GSTIN |
| `GET` | `/api/auth/me` | Public | Returns `{ authenticated, user }` |
| `POST` | `/api/auth/login` | Public | Authenticates `{ username, password }` and sets session cookie |
| `POST` | `/api/auth/logout` | Public | Invalidates session |
| `GET` | `/api/users` | `ADMIN` | List staff accounts |
| `POST` | `/api/users` | `ADMIN` | Create `ADMIN` or `CASHIER` account |
| `PATCH` | `/api/users/{id}/toggle` | `ADMIN` | Enable/disable another user account |

---

## 2. Dashboard

### `GET /api/dashboard` *(Authenticated)*
Returns today's `todaySales`, `todayReturns`, `todayNetSales`, `todayTax`, `todayInvoiceCount`, `todayReturnCount`, `totalProducts`, `activeProducts`, `outOfStockProducts`, and `lowStockProducts`.

---

## 3. Products & Inventory

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/products?q=&activeOnly=` | Authenticated | List or search by name, SKU, or barcode |
| `GET` | `/api/products/{id}` | Authenticated | Get single product |
| `POST` | `/api/products` | Authenticated | Create product (`name`, `sku`, `barcode`, `sellingPrice`, `availableStock`, `unit`, optional `hsnCode`, `gstRate`, `isActive`) |
| `PUT` | `/api/products/{id}` | `ADMIN` | Update product details & GST slab |
| `PATCH` | `/api/products/{id}/stock` | `ADMIN` | Atomically increment stock (`{ "quantity": 10 }`) |

---

## 4. Billing & Sales History

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/sales` | Authenticated | Create bill, extract inclusive GST, deduct stock (`201 Created`, or `200 OK` on `idempotencyKey` replay) |
| `GET` | `/api/sales?invoice=` | Authenticated | List sales newest-first; filter by invoice #, customer name, or GSTIN |
| `GET` | `/api/sales/{id}` | Authenticated | Get full invoice including line items & `returnedQuantity` per item |

---

## 5. Sales Returns & Refunds

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/returns` | Authenticated | Return items (`idempotencyKey`, `saleId`, optional `reason`, `items: [{ saleItemId, quantity }]`), reverse proportional GST, and restore stock (`RET-YYYYMMDD-XXXX`) |
| `GET` | `/api/returns?q=` | Authenticated | Search returns by return #, invoice #, or reason |
| `GET` | `/api/returns/{id}` | Authenticated | Get full credit note details |

---

## 6. Counters & Shifts

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/counters` | Authenticated | List counters |
| `POST` | `/api/counters` | `ADMIN` | Create counter (`code`, `name`) |
| `PATCH` | `/api/counters/{id}/toggle` | `ADMIN` | Toggle counter active state |
| `GET` | `/api/shifts/current` | Authenticated | Get logged-in user's currently open shift with live expected cash |
| `POST` | `/api/shifts/open` | Authenticated | Open shift (`{ counterId, openingCash }`) |
| `POST` | `/api/shifts/{id}/close` | Authenticated | Close & reconcile shift (`{ actualCash, notes }`) |
| `GET` | `/api/shifts` | Authenticated | List shifts (`ADMIN` sees all; `CASHIER` sees own) |

---

## 7. Reports & CSV Exports (`ADMIN` Only)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/reports/summary?from=YYYY-MM-DD&to=YYYY-MM-DD` | `ADMIN` | Full KPIs, daily breakdown, GST slab summary, top 10 products, low-stock list |
| `GET` | `/api/reports/sales.csv?from=&to=` | `ADMIN` | Downloadable CSV of invoices in date range |
| `GET` | `/api/reports/gst.csv?from=&to=` | `ADMIN` | Downloadable CSV of GST slab summary |
