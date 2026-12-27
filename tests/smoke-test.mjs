// Checks a RUNNING backend with your real MySQL. It never creates, changes or deletes data.
const BASE = process.env.BASE_URL || 'http://localhost:8089';
let failed = 0;

async function call(path, { method = 'GET', headers = {}, body } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...headers },
    body,
    signal: AbortSignal.timeout(10000),
  });
  const text = await res.text();
  return { status: res.status, text, headers: res.headers };
}

function check(name, ok, detail = '') {
  if (!ok) failed += 1;
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${ok ? '' : `  (${detail})`}`);
}

try {
  const health = await call('/api/health');
  check('server and database are up', health.status === 200 && health.text.includes('"database":"UP"'), health.text);

  for (const path of ['/api/admin/brands', '/api/admin/sellers', '/api/admin/settings', '/api/seller/sales', '/api/auth/me']) {
    const res = await call(path);
    check(`signed-out request to ${path} is refused`, res.status === 401, res.status);
  }

  const forged = await call('/api/admin/brands', { headers: { Authorization: 'Bearer eyJhbGciOiJub25lIn0.eyJzdWIiOiJhZG1pbiJ9.' } });
  check('unsigned token is refused', forged.status === 401, forged.status);

  const broken = await call('/api/auth/login', { method: 'POST', body: '{broken' });
  check('broken request gives 400 without internal details',
    broken.status === 400 && !/Exception|at com\./.test(broken.text), `${broken.status} ${broken.text}`);

  const cors = await call('/api/auth/login', {
    method: 'OPTIONS',
    headers: { Origin: 'https://evil.example', 'Access-Control-Request-Method': 'POST' },
  });
  check('unknown website is blocked (CORS)', !cors.headers.get('access-control-allow-origin'), cors.status);

  check('security headers are present', health.headers.get('x-content-type-options') === 'nosniff'
    && health.headers.get('x-frame-options') === 'DENY', 'missing');

  // Uses a made-up address, so no real account gets locked.
  const body = JSON.stringify({ email: `nobody-${Date.now()}@example.test`, password: 'wrong-password' });
  const statuses = [];
  for (let i = 0; i < 6; i += 1) statuses.push((await call('/api/auth/login', { method: 'POST', body })).status);
  check('password guessing is blocked after 5 tries',
    statuses.slice(0, 5).every((s) => s === 401) && statuses[5] === 429, statuses.join(','));
} catch (error) {
  console.log(`FAIL  could not reach ${BASE}. Start the backend first. (${error.cause?.code || error.message})`);
  failed += 1;
}

console.log(failed ? `\n${failed} check(s) failed.` : '\nAll checks passed.');
process.exit(failed ? 1 : 0);
