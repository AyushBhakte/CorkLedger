# Wine Shop Inventory & Billing Management System

Production-style full-stack web application built with **React.js**, **Spring Boot 3.5 (Java 21 target)**, **Spring Security + JWT**, **MySQL 8**, **ZXing**, **OpenPDF**, and **Apache POI**.

Designed specifically for real-world Indian retail wine & spirits shops:
- **MRP Tax-Inclusive Billing (INR):** Customer always pays the exact printed MRP. Configurable inclusive tax rate back-calculates base value & included tax inside the MRP without adding extra tax on top.
- **Hybrid Unique QR Tracking:** Supports both **manufacturer/excise pre-printed QR codes** (`MANUFACTURER`) and **shop-generated printable QR sticker labels** (`SHOP_GENERATED`) for brands without QR codes.
- **Physical Bottle Ledger (No Duplicate Stock Counter):** Inventory availability is computed directly from `bottles WHERE status = 'AVAILABLE'` to prevent inventory drift.
- **Strict Role-Based Security:** Backend enforces `ADMIN` vs `SELLER` permissions via Spring Security + JWT (returning `401` when unauthenticated and `403` when unauthorized).
- **Atomic Checkout & Double-Sell Prevention:** Checkout acquires `PESSIMISTIC_WRITE` row locks in MySQL, re-verifies every bottle, and commits sale, items, status updates, and stock movements in one transaction (plus a `UNIQUE` constraint on `sale_items.bottle_id`).

---

## Project Structure

```text
Wine Shop/
├── database/
│   └── schema.sql            # MySQL 8.0 relational schema (8 tables, constraints, indexes)
├── backend/                  # Spring Boot 3.5.6 REST API (Maven, no Lombok)
├── frontend/                 # React 18 + Vite SPA (Admin & Seller consoles + ZXing scanner)
├── start-backend.bat         # One-click backend launcher (Windows)
└── start-frontend.bat        # One-click frontend launcher (Windows)
```

---

## Quick Start

### 1. Database Setup (MySQL 8.0+)
Run [`database/schema.sql`](database/schema.sql) in MySQL Workbench (if not already created).

### 2. Configure Backend Secrets
Copy:
```text
backend/src/main/resources/application-dev.properties.example
  -> backend/src/main/resources/application-dev.properties
```
Fill in:
- `DB_USERNAME` (e.g. `root`)
- `DB_PASSWORD` (your MySQL password)
- `JWT_SECRET` (random string, 32+ characters)
- `SEED_ADMIN_EMAIL` & `SEED_ADMIN_PASSWORD` (auto-creates the first Admin account on startup)

> **Never commit `application-dev.properties` to Git.** It is already ignored in `.gitignore`.

### 3. Run Backend
Double-click **`start-backend.bat`** (or run from terminal):
```powershell
cd "c:\Wine Shop\backend"
..\.tools\apache-maven-3.9.9\bin\mvn.cmd spring-boot:run
```
API starts on `http://localhost:8089` (`GET /api/health` → `{"status":"UP"}`).

### 4. Run Frontend
Double-click **`start-frontend.bat`** (or run from terminal):
```powershell
cd "c:\Wine Shop\frontend"
npm run dev
```
Open **`http://localhost:5173`** and sign in with your seeded Admin email/password.

---

## Running Automated Tests

```powershell
cd "c:\Wine Shop\backend"
..\.tools\apache-maven-3.9.9\bin\mvn.cmd test
```
Tests verify:
- Inclusive INR MRP tax math (`TaxCalculatorTest`)
- Public health vs `401` unauthenticated vs `403` Seller-to-Admin RBAC enforcement
- Duplicate QR rejection (`409 Conflict`: `"This bottle is already registered"`)
- Bulk batch validation & rollback
- Shop QR sticker PNG generation (`image/png`)
- Atomic checkout rollback (no partial deduction when one bottle in cart is unavailable)
- Cross-seller invoice/receipt blocking (`403 Forbidden`)
- PDF receipt, PDF report, and Excel (`.xlsx`) export generation
- Immediate JWT invalidation when Admin deactivates a Seller

---

## Key API Endpoints

### Auth
- `POST /api/auth/login` — Authenticate and receive JWT
- `GET /api/auth/me` — Current authenticated profile

### Admin (`/api/admin/**` — `ROLE_ADMIN` only)
- `GET /api/admin/dashboard`, `GET /api/admin/dashboard/charts?range=daily|weekly|monthly`
- `GET|POST /api/admin/brands`, `PUT /api/admin/brands/{id}`, `PATCH /api/admin/brands/{id}/status`
- `GET|POST /api/admin/products`, `GET|PUT /api/admin/products/{id}`, `PATCH /api/admin/products/{id}/status`
- `GET /api/admin/bottles`, `GET /api/admin/bottles/check-qr?qr=...`, `POST /api/admin/bottles`, `POST /api/admin/bottles/bulk`, `POST /api/admin/bottles/generate`, `GET /api/admin/bottles/{id}/qr-image`, `PATCH /api/admin/bottles/{id}/damaged`
- `GET /api/admin/inventory/summary|by-brand|by-product|low-stock|movements`
- `GET|POST /api/admin/sellers`, `PUT /api/admin/sellers/{id}`, `PATCH /api/admin/sellers/{id}/status`, `PATCH /api/admin/sellers/{id}/reset-password`, `GET /api/admin/sellers/{id}/performance`
- `GET /api/admin/sales`, `GET /api/admin/sales/{id}`, `GET /api/admin/sales/{id}/receipt`
- `GET /api/admin/reports/by-brand|by-product|by-seller`, `GET /api/admin/reports/export/pdf|excel`
- `GET|PUT /api/admin/settings`

### Seller (`/api/seller/**` — `ROLE_SELLER` / `ROLE_ADMIN`)
- `GET /api/seller/dashboard`
- `GET /api/seller/settings`
- `GET /api/seller/inventory/by-brand|by-product` (read-only, wholesale cost hidden)
- `GET /api/seller/bottles/lookup?qr=...`
- `POST /api/seller/sales` (atomic checkout)
- `GET /api/seller/sales`, `GET /api/seller/sales/{id}`, `GET /api/seller/sales/{id}/receipt` (own sales only)

---

## Resume Project Description (Sample)

> **Wine Shop Inventory & Billing Management System** — Built a full-stack retail inventory and POS billing platform using **React.js, Spring Boot 3, Spring Security (JWT), MySQL 8, ZXing, OpenPDF, and Apache POI**. Implemented bottle-level unique QR tracking (supporting both manufacturer and shop-generated QR stickers), MRP tax-inclusive invoicing with historical price snapshots, `PESSIMISTIC_WRITE` atomic checkout preventing concurrent double-selling, role-based Admin/Seller access enforcement, audit-logged stock movements, and downloadable PDF/Excel sales reports.
