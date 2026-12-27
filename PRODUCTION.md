# Production Deployment Checklist

`npm run dev` and `spring-boot:run` are for local development only. For a live server:

## 1. Environment Variables (Never Commit Secrets)

| Variable | Required Value |
| :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `prod` (`ProductionSafetyCheck` refuses to start with unsafe defaults) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Dedicated MySQL user with privileges on `wine_shop_db` only (not `root`) |
| `JWT_SECRET` | 48+ random characters (never `change-this` or `test-`) |
| `ADMIN_RECOVERY_CODE` | 16+ random characters, or leave empty to disable login recovery reset |
| `CORS_ALLOWED_ORIGINS` | Only your `https://your-domain` origin (no `localhost`, `http://`, or `*`) |
| `SEED_ENABLED` | `false` after the initial Admin account exists |

## 2. Production Profile File

Copy `backend/src/main/resources/application-prod.properties.example` to `application-prod.properties` on the server (or supply those same keys via environment variables). Do **not** append `#---` + `spring.config.activate.on-profile=prod` into `application.properties`, as it can suppress the base `dev` settings on startup.

## 3. Build Artifacts

```powershell
# Backend runnable JAR -> backend/target/wine-shop-backend-1.0.0.jar
cd backend
..\.tools\apache-maven-3.9.9\bin\mvn.cmd clean package

# Frontend static bundle -> frontend/dist/
cd ..\frontend
npm ci
npm run build
```

## 4. Portfolio Demo Mode (₹0 Vercel Only — No Backend or DB Needed)

To showcase the app on Vercel without paying for a database or backend host, import the repo in Vercel with **Root Directory: `frontend`** and set **one** environment variable:

```text
VITE_DEMO_MODE=true
```

This enables `frontend/src/api/demoAdapter.js` (isolated browser `localStorage` data, pre-seeded brands/bottles/invoices, printable teal receipts, CSV report export, and real in-browser ZXing QR stickers). To switch to the real Spring Boot + MySQL backend later, set `VITE_DEMO_MODE=false` and `VITE_API_URL=https://<your-backend-domain>/api` and redeploy.

## 5. Option A — Deploy Frontend on Vercel + Backend on Render/Railway/Fly.io

> **Important:** Vercel hosts the **React/Vite frontend** (`frontend/`) only. It cannot run a persistent **Spring Boot Java 21** server or **MySQL 8** database, so host the backend + MySQL separately and connect them via `VITE_API_URL`.

1. **MySQL 8 Database:** Create a managed MySQL 8 instance (Aiven, Railway, TiDB, RDS, etc.) and execute `database/schema.sql`.
2. **Backend (Spring Boot + `backend/Dockerfile`):**
   - Root Directory: `backend` (uses `backend/Dockerfile`, exposes `PORT`).
   - Set environment variables: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (48+ chars), `ADMIN_RECOVERY_CODE` (16+ chars or empty), `SEED_ENABLED=true` (first boot only, then `false`), `SEED_ADMIN_EMAIL`, `SEED_ADMIN_PASSWORD`, and `CORS_ALLOWED_ORIGINS=https://wine-shop-management-system-bice.vercel.app`.
3. **Frontend (Vercel):**
   - Import the GitHub repository in Vercel.
   - Set **Root Directory** to **`frontend`** (`frontend/vercel.json` handles SPA rewrites and security headers automatically).
   - Add Environment Variable **`VITE_API_URL=https://<your-backend-domain>/api`**.
   - Deploy! (Camera QR scanning works automatically on Vercel's HTTPS URL.)

## 6. Option B — Serve Both Behind Your Own HTTPS Reverse Proxy

Run the backend JAR as an auto-restarting service and place Nginx, Caddy, or IIS with HTTPS in front:
- Serve `frontend/dist/` and rewrite unknown SPA routes to `index.html`.
- Reverse-proxy `/api` to `http://127.0.0.1:8089`, forwarding `X-Forwarded-For` and `X-Forwarded-Proto`.
- Do **not** expose ports `8089` or `3306` publicly.

Recommended HTTP response headers on the reverse proxy:

```text
Strict-Transport-Security: max-age=31536000
Content-Security-Policy: default-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; media-src 'self' blob:; frame-ancestors 'none'
X-Content-Type-Options: nosniff
```

After enabling CSP, test the **camera QR scanner** (requires HTTPS or `localhost`) and **PDF/Excel exports**.

## 7. Operate & Verify

- Back up MySQL (`wine_shop_db`) daily and test restoring a backup periodically.
- Monitor `GET /api/health` (`200` with `"database":"UP"` = healthy; `503` = DB down).
- Run `node tests/smoke-test.mjs` against the deployed backend (with `BASE_URL=https://your-domain`) to verify auth, CORS, headers, and rate limiting.

## 8. Known Limits for Future Iterations

- The JWT is stored in browser `localStorage`; migrating to `HttpOnly; Secure; SameSite` cookies would further reduce XSS risk.
- Login rate limiting is counted in memory per server instance and resets on restart.
- Bottle, sales, and report lists are not yet paginated and will slow down once history grows into tens of thousands of rows.
- Spring Boot 3.5 OSS support ended in June 2026; plan a future upgrade to Spring Boot 4.x.
