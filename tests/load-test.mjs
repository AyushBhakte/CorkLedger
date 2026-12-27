// Read-only load test. Simulates several counters and the owner refreshing screens at once.
// Usage:  node tests/load-test.mjs [users] [seconds]
// Asks for the admin email and password, or reads ADMIN_EMAIL and ADMIN_PASSWORD.
import { createInterface } from 'node:readline/promises';

const BASE = process.env.BASE_URL || 'http://localhost:8089';
const USERS = Number(process.argv[2] || 25);
const SECONDS = Number(process.argv[3] || 30);
let { ADMIN_EMAIL, ADMIN_PASSWORD } = process.env;

if (!/^https?:\/\/(localhost|127\.0\.0\.1)(:|\/|$)/.test(BASE) && process.env.ALLOW_REMOTE !== 'yes') {
  console.log('Refusing to load-test a remote server. Set ALLOW_REMOTE=yes only for a server you own.');
  process.exit(1);
}
if ((!ADMIN_EMAIL || !ADMIN_PASSWORD) && process.stdin.isTTY) {
  const rl = createInterface({ input: process.stdin, output: process.stdout });
  let hidden = false;
  const write = rl._writeToOutput.bind(rl);
  rl._writeToOutput = (text) => { if (!hidden) write(text); };
  ADMIN_EMAIL = (await rl.question('Admin email: ')).trim();
  const answer = rl.question('Admin password (hidden): ');
  hidden = true;
  ADMIN_PASSWORD = await answer;
  rl.close();
  console.log();
}
if (!ADMIN_EMAIL || !ADMIN_PASSWORD) {
  console.log('Skipped: an admin email and password are needed.');
  process.exit(1);
}

const login = await fetch(`${BASE}/api/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email: ADMIN_EMAIL, password: ADMIN_PASSWORD }),
});
if (!login.ok) {
  console.log(`Login failed (${login.status}). Check the email and password.`);
  process.exit(1);
}
const { token } = await login.json();

const PATHS = [
  '/api/health', '/api/admin/dashboard', '/api/admin/dashboard/charts?range=daily',
  '/api/admin/brands', '/api/admin/products', '/api/admin/inventory/by-product',
  '/api/admin/bottles', '/api/admin/sales', '/api/seller/dashboard',
];
const stats = new Map(PATHS.map((p) => [p, { times: [], errors: 0 }]));
const end = Date.now() + SECONDS * 1000;

async function user(index) {
  let i = index;
  while (Date.now() < end) {
    const path = PATHS[i++ % PATHS.length];
    const started = performance.now();
    try {
      const res = await fetch(BASE + path, {
        headers: { Authorization: `Bearer ${token}` },
        signal: AbortSignal.timeout(20000),
      });
      await res.arrayBuffer();
      if (!res.ok) stats.get(path).errors += 1;
    } catch {
      stats.get(path).errors += 1;
    }
    stats.get(path).times.push(performance.now() - started);
    await new Promise((r) => setTimeout(r, 100));
  }
}

console.log(`${USERS} users for ${SECONDS}s against ${BASE}\n`);
await Promise.all(Array.from({ length: USERS }, (_, i) => user(i)));

let total = 0;
let errors = 0;
let slow = 0;
console.log('requests  errors  typical  slowest-5%  path');
for (const [path, s] of stats) {
  const t = s.times.sort((a, b) => a - b);
  const at = (q) => Math.round(t[Math.floor((t.length - 1) * q)] || 0);
  total += t.length;
  errors += s.errors;
  if (at(0.95) > 1000) slow += 1;
  console.log(`${String(t.length).padStart(8)}  ${String(s.errors).padStart(6)}  ${String(at(0.5)).padStart(5)}ms  ${String(at(0.95)).padStart(8)}ms  ${path}`);
}
const ok = errors === 0 && slow === 0;
console.log(`\n${total} requests, ${errors} errors. ${ok ? 'PASS' : 'FAIL: check the rows with errors or times above 1000ms.'}`);
process.exit(ok ? 0 : 1);
