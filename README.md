# CorkLedger — Wine & Beer Shop Inventory & Billing System

**Live Demo:** [corkledger.vercel.app](https://corkledger.vercel.app)  
- **Admin Demo Login:** `admin@wineshop.local` / `Admin@12345`  
- **Seller Demo Login:** `seller@wineshop.local` / `Seller@123`  
*(Hosted on Vercel in isolated `VITE_DEMO_MODE=true` browser storage; full Spring Boot + MySQL 8 backend is included in `backend/` & `database/`.)*

Full-stack retail inventory and POS billing web application built with **React 18 + Vite**, **Spring Boot 3.5.16 (Java 21 target)**, **Spring Security + JWT**, **MySQL 8**, **ZXing**, **OpenPDF**, and **Apache POI**.

Designed for real-world Indian retail wine & spirits shops:
- **MRP Tax-Inclusive Billing (INR):** Customer always pays the exact printed MRP. Configurable tax rate back-calculates base value and included tax inside the MRP without adding tax on top.
- **Hybrid Unique QR Tracking:** Supports both **manufacturer/excise pre-printed QR codes** (`MANUFACTURER`) and **shop-generated printable QR sticker labels** (`SHOP_GENERATED`) for brands without QR codes.
- **Physical Bottle Ledger (No Duplicate Stock Counter):** Inventory counts are derived directly from `bottles WHERE status = 'AVAILABLE'` to eliminate inventory drift.
- **Fast Monthly Restocking:** Inline `+ New Brand` / `+ New Product` modals, persistent **Brand → Product** picker, **Continuous Camera Scan**, and **Fast Restock Auto-Register**.
- **Consistent Teal & Sage Branded Exports:** Printable PDF receipts, PDF sales reports, and 5-sheet Excel (`.xlsx`) exports all match the website's teal (`#0f766e`) and sage (`#f5f7f0`) design system.
- **Strict Role-Based Security & Hardening:**
  - Backend-enforced `ADMIN` vs `SELLER` RBAC (`401` unauthenticated/inactive, `403` forbidden).
  - Brute-force **rate limiting** (`429 Too Many Requests` after 5 failed login attempts).
  - **Strong password policy** & BCrypt hashing.
  - Security headers (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`), strict CORS, and `ProductionSafetyCheck` (refuses unsafe `prod` startup settings).
  - Dedicated **Admin Panel** (`/login/admin`) & **Seller Panel** (`/login/seller`) login tabs with role-mismatch switching so Admins cannot accidentally bill as Sellers without noticing, plus secure Admin recovery-code reset and owner-controlled Seller password reset.
- **Atomic Checkout & Double-Sell Prevention:** `PESSIMISTIC_WRITE` row locks + MySQL `UNIQUE(sale_items.bottle_id)` ensure all-or-nothing transactions with zero partial deductions.
- **Dynamic Shop Branding & Counter UX:** Shop name/details updated in **Shop Settings** immediately sync across the login screen, sidebars, browser tab, and PDF receipts. Includes **Cash Change** calculator, self-hosted fonts, `ErrorBoundary`, and subtle 3D/motion polish (`Bottles3D` with automatic image fallback).

---

## Project Structure

```text
Wine Shop/
├── database/
│   └── schema.sql                   # MySQL 8.0 relational schema (8 tables, constraints, indexes)
├── backend/                         # Spring Boot 3.5.16 REST API (Maven, no Lombok)
│   └── src/main/resources/
│       ├── application.properties
│       ├── application-dev.properties.example
│       └── application-prod.properties.example
├── frontend/                        # React 18 + Vite SPA (Admin Console & Seller Counter)
├── tests/
│   ├── smoke-test.mjs               # Live read-only security & health checks (11 checks)
│   └── load-test.mjs                # Concurrent read-only load test
├── test-report.txt                  # Latest verified test & build summary
├── PRODUCTION.md                    # Production deployment & hardening checklist
├── TEST-RUNNING-APP.bat             # One-click smoke + load test runner
├── start-backend.bat                # One-click backend launcher (port 8089)
└── start-frontend.bat               # One-click frontend launcher (port 5173)
```

---

## Quick Start (Local Development)

### 1. Database Setup (MySQL 8.0+)
Run [`database/schema.sql`](database/schema.sql) in MySQL Workbench.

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
- `SEED_ADMIN_EMAIL` & `SEED_ADMIN_PASSWORD` (auto-creates the first Admin account if none exists)
- `ADMIN_RECOVERY_CODE` (private code for Admin Forgot Password reset)

> **Never commit `application-dev.properties` or `application-prod.properties` to Git.** Both are gitignored.

### 3. Run Servers
- Double-click **`start-backend.bat`** first (wait ~10s until `Started WineShopApplication` on port **`8089`**).
- Double-click **`start-frontend.bat`** (opens Vite on **`http://localhost:5173`**).
  - Admin Panel Login: `http://localhost:5173/login/admin`
  - Seller Panel Login: `http://localhost:5173/login/seller`

For production server setup (HTTPS, reverse proxy, `SPRING_PROFILES_ACTIVE=prod`, backups, headers), see [`PRODUCTION.md`](PRODUCTION.md).

> **Portfolio Demo Mode (Vercel ₹0, No Backend Needed):** Deploy `frontend/` on Vercel with environment variable `VITE_DEMO_MODE=true`. Uses an isolated `localStorage` adapter (`frontend/src/api/demoAdapter.js`) with sample Indian brands, bottles, QR stickers, invoices, charts, and printable teal receipts. Switch back to the real Spring Boot + MySQL backend anytime by setting `VITE_DEMO_MODE=false` and `VITE_API_URL=https://<your-backend-domain>/api`.

---

## Testing & Verification

Full results are recorded in [`test-report.txt`](test-report.txt):
- **Backend tests (`mvn test`):** `14/14` passed (`0` failures, `0` errors)
- **Live smoke test (`node tests/smoke-test.mjs`):** `11/11` passed
- **Load test (`node tests/load-test.mjs 25 10`):** `1,861` requests, `0` errors, typical latency `13–52ms` (p95 `46–93ms`)
- **Frontend build (`npm run build`):** Passed cleanly
- **Browser QA:** All 13 routes checked with zero console errors and zero failed `/api/*` requests
- **Exports verified:** PDF receipt, PDF sales report, and Excel `.xlsx` all use matching `#0f766e` teal & `#f5f7f0` sage styling

---

## Key API Endpoints

### Public & Auth
- `GET /api/health` — Server + MySQL database health
- `GET /api/public/shop-info` — Shop name & address for login/branding
- `POST /api/auth/login` — Authenticate and receive JWT (rate-limited)
- `POST /api/auth/reset-admin-password` — Reset Admin password using `ADMIN_RECOVERY_CODE`
- `GET /api/auth/me` — Current authenticated user profile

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

### Seller (`/api/seller/**` — `ROLE_SELLER` or `ROLE_ADMIN`)
- `GET /api/seller/dashboard`
- `GET /api/seller/settings`
- `GET /api/seller/inventory/by-brand|by-product` (read-only, wholesale cost hidden)
- `GET /api/seller/bottles/lookup?qr=...`
- `POST /api/seller/sales` (atomic checkout)
- `GET /api/seller/sales`, `GET /api/seller/sales/{id}`, `GET /api/seller/sales/{id}/receipt` (Sellers restricted to own sales; Admin can access all)

---

## Project Description

> **CorkLedger — Wine & Beer Shop Inventory & Billing System** — Full-stack retail inventory and POS billing platform built with **React 18, Spring Boot 3.5, Spring Security (JWT), MySQL 8, ZXing, OpenPDF, and Apache POI**. Implemented bottle-level unique QR tracking plus optional barcode+quantity mode for beer, continuous camera scanning for bulk registration and POS billing, MRP tax-inclusive invoicing with historical cost & price snapshots, `PESSIMISTIC_WRITE` atomic checkout preventing concurrent double-selling, bill cancellation & bottle returns with owner approval, day/month/brand profit reports, editable day closing, split payments (Cash/UPI/Card), `58mm`/`80mm` thermal & A5 PDF receipts, WhatsApp bill sharing, offline billing queue, supplier purchase entry, draft excise stock register, role-based Admin/Seller security, and automated integration/smoke/load tests.
