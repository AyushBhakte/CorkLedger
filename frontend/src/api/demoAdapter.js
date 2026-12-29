// Isolated browser-only demo adapter used ONLY when VITE_DEMO_MODE=true.
// Stores sample data in localStorage so recruiters can explore the app on Vercel at Rs. 0.
// Does NOT affect real Spring Boot + MySQL deployments (VITE_DEMO_MODE=false).

import { BrowserQRCodeSvgWriter } from '@zxing/browser';

const STORAGE_KEY = 'ws_demo_state_v3';

function isoDaysAgo(daysAgo, hour = 18, minute = 15) {
  const d = new Date();
  d.setDate(d.getDate() - daysAgo);
  d.setHours(hour, minute, 0, 0);
  return d.toISOString();
}

function calcInclusive(mrp, taxRatePercent) {
  const safeMrp = Math.round(Number(mrp) * 100) / 100;
  const rate = Number(taxRatePercent || 0);
  if (rate <= 0) return { mrp: safeMrp, basePrice: safeMrp, taxAmount: 0 };
  const base = Math.round((safeMrp / (1 + rate / 100)) * 100) / 100;
  const tax = Math.round((safeMrp - base) * 100) / 100;
  return { mrp: safeMrp, basePrice: base, taxAmount: tax };
}

function createSeedState() {
  const shopSettings = {
    shopName: 'CorkLedger',
    address: 'MG Road, Pune, Maharashtra',
    phone: '9876543210',
    exciseLicenseNo: 'MH-EXC-2026-01',
    taxId: '27ABCDE1234F1Z5',
    taxRatePercent: 0,
    invoicePrefix: 'CL',
    defaultLowStockThreshold: 5,
    updatedAt: isoDaysAgo(2, 10, 0),
  };

  const users = [
    {
      id: 1,
      fullName: 'Shop Owner',
      email: 'admin@wineshop.local',
      phone: '9876543210',
      password: 'Admin@12345',
      role: 'ADMIN',
      status: 'ACTIVE',
      createdAt: isoDaysAgo(30, 9, 0),
    },
    {
      id: 2,
      fullName: 'Ayush Bhakte',
      email: 'seller@wineshop.local',
      phone: '9822001122',
      password: 'Seller@123',
      role: 'SELLER',
      status: 'ACTIVE',
      createdAt: isoDaysAgo(20, 9, 30),
    },
  ];

  const brands = [
    { id: 1, name: 'Sula Vineyards', description: 'Nashik craft winery', status: 'ACTIVE', createdAt: isoDaysAgo(25), updatedAt: isoDaysAgo(25) },
    { id: 2, name: 'Old Monk', description: 'Classic dark rum', status: 'ACTIVE', createdAt: isoDaysAgo(25), updatedAt: isoDaysAgo(25) },
    { id: 3, name: 'Royal Stag', description: 'Blended Indian whisky', status: 'ACTIVE', createdAt: isoDaysAgo(25), updatedAt: isoDaysAgo(25) },
    { id: 4, name: 'Kingfisher', description: 'Strong & premium lager', status: 'ACTIVE', createdAt: isoDaysAgo(20), updatedAt: isoDaysAgo(20) },
  ];

  const products = [
    { id: 1, brandId: 1, name: 'Shiraz Red Wine', category: 'WINE', volumeMl: 750, eanBarcode: '8901234000011', purchasePrice: 820, mrpPrice: 1200, lowStockThreshold: 3, status: 'ACTIVE', createdAt: isoDaysAgo(24), updatedAt: isoDaysAgo(24) },
    { id: 2, brandId: 2, name: 'XXX Dark Rum', category: 'RUM', volumeMl: 750, eanBarcode: '8901234000028', purchasePrice: 420, mrpPrice: 650, lowStockThreshold: 4, status: 'ACTIVE', createdAt: isoDaysAgo(24), updatedAt: isoDaysAgo(24) },
    { id: 3, brandId: 3, name: 'Deluxe Whisky', category: 'WHISKY', volumeMl: 750, eanBarcode: '8901234000035', purchasePrice: 680, mrpPrice: 980, lowStockThreshold: 4, status: 'ACTIVE', createdAt: isoDaysAgo(24), updatedAt: isoDaysAgo(24) },
    { id: 4, brandId: 4, name: 'Strong Beer', category: 'BEER', volumeMl: 650, eanBarcode: '8901234000042', trackingMode: 'BULK_BARCODE', bulkQuantity: 24, purchasePrice: 130, mrpPrice: 200, lowStockThreshold: 8, status: 'ACTIVE', createdAt: isoDaysAgo(18), updatedAt: isoDaysAgo(18) },
    { id: 5, brandId: 1, name: 'Chenin Blanc', category: 'WINE', volumeMl: 750, eanBarcode: null, trackingMode: 'QR_UNIT', bulkQuantity: 0, purchasePrice: 740, mrpPrice: 1050, lowStockThreshold: 2, status: 'ACTIVE', createdAt: isoDaysAgo(15), updatedAt: isoDaysAgo(15) },
  ];

  const bottles = [];
  const stockMovements = [];
  let bId = 1;
  let mId = 1;
  const addBottle = (productId, qrCode, qrSource, status, daysAgo, soldAt = null) => {
    const bt = {
      id: bId++,
      productId,
      qrCode,
      qrSource,
      status,
      addedById: 1,
      soldAt,
      createdAt: isoDaysAgo(daysAgo, 11, 0),
    };
    bottles.push(bt);
    stockMovements.push({
      id: mId++,
      bottleId: bt.id,
      saleId: null,
      movementType: 'STOCK_IN',
      performedById: 1,
      note: qrSource === 'SHOP_GENERATED' ? 'Demo shop QR sticker' : 'Demo manufacturer QR',
      createdAt: bt.createdAt,
    });
    return bt;
  };

  // Available shelf stock
  for (let i = 1; i <= 4; i++) addBottle(1, `QR-SULA-750-00${i}`, 'MANUFACTURER', 'AVAILABLE', 12);
  for (let i = 1; i <= 5; i++) addBottle(2, `QR-OLDMONK-750-00${i}`, 'MANUFACTURER', 'AVAILABLE', 12);
  for (let i = 1; i <= 2; i++) addBottle(3, `QR-ROYALSTAG-750-00${i}`, 'MANUFACTURER', 'AVAILABLE', 10); // low stock!
  for (let i = 1; i <= 6; i++) addBottle(4, `WSP-DEMO-KF-00${i}`, 'SHOP_GENERATED', 'AVAILABLE', 8);
  for (let i = 1; i <= 2; i++) addBottle(5, `WSP-DEMO-CB-00${i}`, 'SHOP_GENERATED', 'AVAILABLE', 7);

  // Sold history bottles
  const s1 = addBottle(1, 'QR-SULA-750-S01', 'MANUFACTURER', 'SOLD', 14, isoDaysAgo(6, 17, 20));
  const s2 = addBottle(2, 'QR-OLDMONK-750-S01', 'MANUFACTURER', 'SOLD', 14, isoDaysAgo(4, 19, 10));
  const s3 = addBottle(4, 'WSP-DEMO-KF-S01', 'SHOP_GENERATED', 'SOLD', 12, isoDaysAgo(2, 16, 45));
  const s4 = addBottle(3, 'QR-ROYALSTAG-750-S01', 'MANUFACTURER', 'SOLD', 12, isoDaysAgo(1, 20, 15));
  const s5 = addBottle(2, 'QR-OLDMONK-750-S02', 'MANUFACTURER', 'SOLD', 10, isoDaysAgo(0, 13, 30));
  const s6 = addBottle(4, 'WSP-DEMO-KF-S02', 'SHOP_GENERATED', 'SOLD', 10, isoDaysAgo(0, 13, 30));

  const sales = [];
  let saleId = 1;
  const seedSale = (invSuffix, sellerId, paymentMethod, whenIso, soldBottles) => {
    let sub = 0;
    let tax = 0;
    let total = 0;
    const items = soldBottles.map((bt, idx) => {
      const p = products.find((x) => x.id === bt.productId);
      const br = calcInclusive(p.mrpPrice, 0);
      sub += br.basePrice;
      tax += br.taxAmount;
      total += br.mrp;
      return {
        id: saleId * 100 + idx,
        bottleId: bt.id,
        unitMrp: br.mrp,
        unitBasePrice: br.basePrice,
        unitTaxAmount: br.taxAmount,
      };
    });
    const sale = {
      id: saleId++,
      invoiceNumber: `ABS-DEMO-${invSuffix}`,
      sellerId,
      totalBottles: items.length,
      subtotalBase: sub,
      taxRatePercent: 0,
      taxAmount: tax,
      totalMrpAmount: total,
      paymentMethod,
      createdAt: whenIso,
      items,
    };
    sales.push(sale);
    for (const bt of soldBottles) {
      stockMovements.push({
        id: mId++,
        bottleId: bt.id,
        saleId: sale.id,
        movementType: 'SALE',
        performedById: sellerId,
        note: `Sold under invoice ${sale.invoiceNumber}`,
        createdAt: whenIso,
      });
    }
  };

  seedSale('1001', 2, 'UPI', isoDaysAgo(6, 17, 20), [s1]);
  seedSale('1002', 2, 'CASH', isoDaysAgo(4, 19, 10), [s2]);
  seedSale('1003', 1, 'CARD', isoDaysAgo(2, 16, 45), [s3]);
  seedSale('1004', 2, 'UPI', isoDaysAgo(1, 20, 15), [s4]);
  seedSale('1005', 2, 'CASH', isoDaysAgo(0, 13, 30), [s5, s6]);

  return {
    shopSettings, users, brands, products, bottles, sales, stockMovements,
    returnRequests: [],
    dayClosings: [],
    suppliers: [
      { id: 1, name: 'Maharashtra Spirits Distributors', phone: '9822112233', gstNo: '27AAACV1234A1Z2', address: 'Pune MIDC', status: 'ACTIVE', createdAt: isoDaysAgo(20) },
    ],
    purchases: [],
    nextIds: { user: 3, brand: 5, product: 6, bottle: bId, sale: saleId, movement: mId, returnReq: 1, closing: 1, supplier: 2, purchase: 1 },
  };
}

function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) return JSON.parse(raw);
  } catch {
    // Fallback to fresh seed
  }
  const fresh = createSeedState();
  saveState(fresh);
  return fresh;
}

function saveState(state) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
}

export function resetDemoData() {
  const fresh = createSeedState();
  saveState(fresh);
  return fresh;
}

function makeResponse(config, status, data, headers = {}) {
  return { data, status, statusText: String(status), headers, config, request: {} };
}

function fail(config, status, message) {
  const err = new Error(message);
  err.response = makeResponse(config, status, {
    timestamp: new Date().toISOString(),
    status,
    error: status === 401 ? 'Unauthorized' : status === 403 ? 'Forbidden' : status === 404 ? 'Not Found' : status === 409 ? 'Conflict' : 'Bad Request',
    message,
  });
  return Promise.reject(err);
}

function parseBody(data) {
  if (!data) return {};
  if (typeof data === 'string') {
    try { return JSON.parse(data); } catch { return {}; }
  }
  return data;
}

function getDemoUser(config, state) {
  const auth = config.headers?.Authorization || config.headers?.authorization || '';
  if (!auth.startsWith('Bearer demo.')) return null;
  const uid = Number(auth.replace('Bearer demo.', ''));
  const user = state.users.find((u) => u.id === uid);
  if (!user || user.status !== 'ACTIVE') return null;
  return user;
}

function formatProduct(state, p, includeCost) {
  const brand = state.brands.find((b) => b.id === p.brandId);
  let qrAvail = 0; let sold = 0; let dmg = 0;
  for (const bt of state.bottles) {
    if (bt.productId !== p.id) continue;
    if (bt.status === 'AVAILABLE') qrAvail++;
    else if (bt.status === 'SOLD') sold++;
    else if (bt.status === 'DAMAGED') dmg++;
  }
  const avail = p.trackingMode === 'BULK_BARCODE' ? Number(p.bulkQuantity || 0) : qrAvail;
  const threshold = p.lowStockThreshold != null ? p.lowStockThreshold : state.shopSettings.defaultLowStockThreshold;
  return {
    ...p,
    trackingMode: p.trackingMode || 'QR_UNIT',
    bulkQuantity: Number(p.bulkQuantity || 0),
    brandName: brand?.name || 'Unknown',
    purchasePrice: includeCost ? p.purchasePrice : null,
    effectiveLowStockThreshold: threshold,
    availableQuantity: avail,
    soldQuantity: sold,
    damagedQuantity: dmg,
    lowStock: p.status === 'ACTIVE' && avail <= threshold,
  };
}

function formatBottle(state, bt) {
  const p = state.products.find((x) => x.id === bt.productId);
  const b = state.brands.find((x) => x.id === p?.brandId);
  const u = state.users.find((x) => x.id === bt.addedById);
  return {
    id: bt.id,
    productId: p.id,
    brandId: b.id,
    brandName: b.name,
    productName: p.name,
    category: p.category,
    volumeMl: p.volumeMl,
    mrpPrice: p.mrpPrice,
    qrCode: bt.qrCode,
    qrSource: bt.qrSource,
    status: bt.status,
    addedByName: u?.fullName || 'Shop Owner',
    soldAt: bt.soldAt,
    createdAt: bt.createdAt,
  };
}

function formatSale(state, s, includeItems) {
  const seller = state.users.find((u) => u.id === s.sellerId);
  const refunded = Number(s.refundedAmount || 0);
  const out = {
    id: s.id,
    invoiceNumber: s.invoiceNumber,
    sellerId: s.sellerId,
    sellerName: seller?.fullName || 'Staff',
    customerPhone: s.customerPhone || null,
    totalBottles: s.totalBottles,
    subtotalBase: s.subtotalBase,
    taxRatePercent: s.taxRatePercent,
    taxAmount: s.taxAmount,
    totalMrpAmount: s.totalMrpAmount,
    refundedAmount: refunded,
    netMrpAmount: Math.max(0, Number(s.totalMrpAmount) - refunded),
    status: s.status || 'COMPLETED',
    paymentMethod: s.paymentMethod,
    cashAmount: Number(s.cashAmount ?? (s.paymentMethod === 'CASH' ? s.totalMrpAmount : 0)),
    upiAmount: Number(s.upiAmount ?? (s.paymentMethod === 'UPI' ? s.totalMrpAmount : 0)),
    cardAmount: Number(s.cardAmount ?? (s.paymentMethod === 'CARD' ? s.totalMrpAmount : 0)),
    createdAt: s.createdAt,
  };
  if (includeItems) {
    out.items = s.items.map((item) => {
      const bt = item.bottleId ? state.bottles.find((x) => x.id === item.bottleId) : null;
      const pid = item.productId || bt?.productId;
      const p = state.products.find((x) => x.id === pid);
      const b = state.brands.find((x) => x.id === p?.brandId);
      const qty = Number(item.quantity || 1);
      return {
        ...item,
        productId: pid,
        quantity: qty,
        lineMrp: Number(item.unitMrp) * qty,
        qrCode: bt?.qrCode || '',
        eanBarcode: p?.eanBarcode || '',
        trackingMode: p?.trackingMode || 'QR_UNIT',
        brandName: b?.name || '',
        productName: p?.name || '',
        volumeMl: p?.volumeMl || 0,
        itemStatus: item.itemStatus || 'SOLD',
      };
    });
  }
  return out;
}

function inDateRange(isoStr, from, to) {
  const d = isoStr.slice(0, 10);
  if (from && d < from) return false;
  if (to && d > to) return false;
  return true;
}

function makeQrSvgBlob(code) {
  try {
    const writer = new BrowserQRCodeSvgWriter();
    const svg = writer.write(code, 220, 220);
    return new Blob([svg.outerHTML], { type: 'image/svg+xml' });
  } catch {
    const fallback = `<svg xmlns="http://www.w3.org/2000/svg" width="220" height="220"><rect width="220" height="220" fill="#fff"/><text x="110" y="114" font-family="monospace" font-size="11" text-anchor="middle" fill="#0f766e">${code}</text></svg>`;
    return new Blob([fallback], { type: 'image/svg+xml' });
  }
}

function makePrintableReceiptHtml(state, sale, format = 'a5') {
  const full = formatSale(state, sale, true);
  const s = state.shopSettings;
  const maxW = format === '58mm' ? '220px' : format === '80mm' ? '302px' : '520px';
  const payText = full.paymentMethod === 'SPLIT'
    ? `SPLIT (Cash ₹${full.cashAmount.toFixed(2)}, UPI ₹${full.upiAmount.toFixed(2)}, Card ₹${full.cardAmount.toFixed(2)})`
    : full.paymentMethod;
  const rows = full.items
    .map(
      (it, i) =>
        `<tr><td>${i + 1}</td><td><strong>${it.brandName}</strong> ${it.productName}<br/><small>${it.qrCode ? `QR: ${it.qrCode}` : 'Barcode'} · x${it.quantity || 1}</small></td><td>${it.volumeMl} ml</td><td style="text-align:right">₹${Number(it.lineMrp ?? it.unitMrp).toFixed(2)}</td></tr>`
    )
    .join('');
  const html = `<!doctype html><html><head><meta charset="utf-8"/><title>${full.invoiceNumber}</title>
<style>body{font-family:system-ui,sans-serif;max-width:${maxW};margin:18px auto;color:#1d2618;padding:0 12px}
h1{color:#0f766e;margin:0;text-align:center;font-size:${format === '58mm' ? '16px' : '21px'}}.sub{text-align:center;color:#4d5945;font-size:11px;margin:4px 0 12px}
.meta{display:flex;justify-content:space-between;flex-wrap:wrap;gap:4px;font-size:11.5px;margin:8px 0}
table{width:100%;border-collapse:collapse;margin:10px 0}th{background:#0f766e;color:#fff;padding:6px;text-align:left;font-size:11px}
td{padding:6px;border-bottom:1px solid #dde2d3;font-size:11.5px}tr:nth-child(even) td{background:#f5f7f0}
.total{text-align:right;font-size:15px;color:#0f766e;font-weight:700;border-top:2px solid #0f766e;padding-top:8px;margin-top:6px}
.note{text-align:center;color:#66715e;font-size:10.5px;margin-top:14px}</style></head><body>
<h1>${s.shopName}</h1><div class="sub">${s.address}${s.phone ? ` · Ph: ${s.phone}` : ''}${s.exciseLicenseNo ? ` · Lic: ${s.exciseLicenseNo}` : ''}<br/>RETAIL INVOICE (${format.toUpperCase()} · MRP TAX-INCLUSIVE)</div>
<div class="meta"><span><strong>Bill:</strong> ${full.invoiceNumber}</span><span>${new Date(full.createdAt).toLocaleString('en-IN')}</span></div>
<div class="meta"><span><strong>Staff:</strong> ${full.sellerName}</span><span><strong>Pay:</strong> ${payText}</span></div>
<table><thead><tr><th>#</th><th>Item</th><th>Vol</th><th style="text-align:right">MRP</th></tr></thead><tbody>${rows}</tbody></table>
<div class="total">Net Payable (MRP): ₹${Number(full.totalMrpAmount).toFixed(2)}</div>
<p class="note">Press Ctrl+P to print on your ${format.toUpperCase()} printer.</p></body></html>`;
  return new Blob([html], { type: 'text/html' });
}

function makeCsvReportBlob(sales) {
  const header = 'Invoice No,Date & Time,Seller,Bottles,Payment,Base (INR),Included Tax (INR),Total MRP (INR)\n';
  const lines = sales.map((s) =>
    [s.invoiceNumber, new Date(s.createdAt).toLocaleString('en-IN').replace(/,/g, ''), s.sellerName, s.totalBottles, s.paymentMethod, s.subtotalBase, s.taxAmount, s.totalMrpAmount].join(',')
  );
  return new Blob([header + lines.join('\n')], { type: 'text/csv;charset=utf-8' });
}

export function demoAdapter(config) {
  const state = loadState();
  const method = (config.method || 'get').toLowerCase();
  const rawUrl = String(config.url || '').replace(/^\/api/, '');
  const [pathPart, qsPart] = rawUrl.split('?');
  const path = pathPart.startsWith('/') ? pathPart : `/${pathPart}`;
  const params = { ...(config.params || {}) };
  if (qsPart) {
    new URLSearchParams(qsPart).forEach((v, k) => { if (params[k] === undefined) params[k] = v; });
  }
  const body = parseBody(config.data);

  // Public routes
  if (method === 'get' && path === '/health') {
    return Promise.resolve(makeResponse(config, 200, { status: 'UP', database: 'DEMO', service: 'wine-shop-demo' }));
  }
  if (method === 'get' && path === '/public/shop-info') {
    return Promise.resolve(makeResponse(config, 200, { shopName: state.shopSettings.shopName, address: state.shopSettings.address }));
  }
  if (method === 'post' && path === '/auth/login') {
    const email = String(body.email || '').trim().toLowerCase();
    const user = state.users.find((u) => u.email.toLowerCase() === email);
    if (!user) return fail(config, 401, 'Incorrect email / username. No account found with this email.');
    if (user.status !== 'ACTIVE') return fail(config, 403, 'Your account has been deactivated. Contact the shop owner.');
    if (user.password !== body.password) return fail(config, 401, 'Incorrect password. Please try again.');
    return Promise.resolve(makeResponse(config, 200, {
      token: `demo.${user.id}`,
      expiresInMs: 28800000,
      userId: user.id,
      fullName: user.fullName,
      email: user.email,
      role: user.role,
    }));
  }
  if (method === 'post' && path === '/auth/reset-admin-password') {
    if (String(body.recoveryCode || '').trim() !== 'DEMO-RESET-2026') {
      return fail(config, 403, 'Invalid recovery code. (For preview access, use DEMO-RESET-2026.)');
    }
    const user = state.users.find((u) => u.email.toLowerCase() === String(body.email || '').trim().toLowerCase());
    if (!user || user.role !== 'ADMIN') return fail(config, 403, 'Recovery code reset is only for Admin accounts.');
    user.password = body.newPassword;
    saveState(state);
    return Promise.resolve(makeResponse(config, 200, { message: 'Demo Admin password updated.' }));
  }

  // Require auth for everything else
  const user = getDemoUser(config, state);
  if (!user) return fail(config, 401, 'Authentication required. Please log in.');

  if (method === 'get' && path === '/auth/me') {
    return Promise.resolve(makeResponse(config, 200, {
      userId: user.id, fullName: user.fullName, email: user.email, role: user.role,
    }));
  }

  // Admin RBAC guard
  if (path.startsWith('/admin/') && user.role !== 'ADMIN') {
    return fail(config, 403, 'You do not have permission to access this resource.');
  }

  // Settings
  if (path === '/admin/settings' && method === 'get') return Promise.resolve(makeResponse(config, 200, state.shopSettings));
  if (path === '/admin/settings' && method === 'put') {
    state.shopSettings = { ...state.shopSettings, ...body, updatedAt: new Date().toISOString() };
    saveState(state);
    return Promise.resolve(makeResponse(config, 200, state.shopSettings));
  }
  if (path === '/seller/settings' && method === 'get') return Promise.resolve(makeResponse(config, 200, state.shopSettings));

  // Dashboard
  if (path === '/admin/dashboard' && method === 'get') {
    const today = new Date().toISOString().slice(0, 10);
    const month = today.slice(0, 7);
    const avail = state.bottles.filter((b) => b.status === 'AVAILABLE').length;
    const sold = state.bottles.filter((b) => b.status === 'SOLD').length;
    const dmg = state.bottles.filter((b) => b.status === 'DAMAGED').length;
    const todaySalesList = state.sales.filter((s) => s.createdAt.slice(0, 10) === today);
    const monthSalesList = state.sales.filter((s) => s.createdAt.slice(0, 7) === month);
    const lowStockCount = state.products.map((p) => formatProduct(state, p, true)).filter((p) => p.lowStock).length;
    return Promise.resolve(makeResponse(config, 200, {
      totalBrands: state.brands.filter((b) => b.status === 'ACTIVE').length,
      totalProducts: state.products.filter((p) => p.status === 'ACTIVE').length,
      totalPhysicalBottles: avail + sold + dmg,
      totalBottlesAvailable: avail,
      totalBottlesSold: sold,
      totalBottlesDamaged: dmg,
      todaySales: todaySalesList.reduce((a, s) => a + s.totalMrpAmount, 0),
      todayBottlesSold: todaySalesList.reduce((a, s) => a + s.totalBottles, 0),
      monthlySales: monthSalesList.reduce((a, s) => a + s.totalMrpAmount, 0),
      monthlyBottlesSold: monthSalesList.reduce((a, s) => a + s.totalBottles, 0),
      totalRevenue: state.sales.reduce((a, s) => a + s.totalMrpAmount, 0),
      lowStockCount,
    }));
  }

  if (path === '/admin/dashboard/charts' && method === 'get') {
    const range = String(params.range || 'daily');
    const points = [];
    const now = new Date();
    const localYmd = (dt) => `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`;
    const activeSales = state.sales.filter((s) => s.status !== 'CANCELLED');
    const netAmt = (s) => Math.max(0, Number(s.totalMrpAmount || 0) - Number(s.refundedAmount || 0));
    if (range === 'monthly') {
      for (let i = 5; i >= 0; i--) {
        const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
        const ym = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
        const matches = activeSales.filter((s) => s.createdAt.slice(0, 7) === ym);
        points.push({
          label: d.toLocaleString('en-IN', { month: 'short', year: '2-digit' }),
          revenue: matches.reduce((a, s) => a + netAmt(s), 0),
          bottlesSold: matches.reduce((a, s) => a + s.totalBottles, 0),
          transactions: matches.length,
        });
      }
    } else if (range === 'weekly') {
      for (let i = 5; i >= 0; i--) {
        const end = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i * 7);
        const start = new Date(end.getFullYear(), end.getMonth(), end.getDate() - 6);
        const sIso = localYmd(start);
        const eIso = localYmd(end);
        const matches = activeSales.filter((s) => inDateRange(s.createdAt, sIso, eIso));
        points.push({
          label: `${start.toLocaleString('en-IN', { day: '2-digit', month: 'short' })}`,
          revenue: matches.reduce((a, s) => a + netAmt(s), 0),
          bottlesSold: matches.reduce((a, s) => a + s.totalBottles, 0),
          transactions: matches.length,
        });
      }
    } else {
      for (let i = 9; i >= 0; i--) {
        const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i);
        const day = localYmd(d);
        const matches = activeSales.filter((s) => s.createdAt.slice(0, 10) === day);
        points.push({
          label: d.toLocaleString('en-IN', { day: '2-digit', month: 'short' }),
          revenue: matches.reduce((a, s) => a + netAmt(s), 0),
          bottlesSold: matches.reduce((a, s) => a + s.totalBottles, 0),
          transactions: matches.length,
        });
      }
    }
    return Promise.resolve(makeResponse(config, 200, points));
  }

  // Brands
  if (path === '/admin/brands' && method === 'get') {
    const q = String(params.search || '').toLowerCase();
    const list = state.brands.filter((b) =>
      (!params.status || b.status === params.status) &&
      (!q || b.name.toLowerCase().includes(q) || (b.description || '').toLowerCase().includes(q))
    );
    return Promise.resolve(makeResponse(config, 200, list));
  }
  if (path === '/admin/brands' && method === 'post') {
    const name = String(body.name || '').trim();
    if (state.brands.some((b) => b.name.toLowerCase() === name.toLowerCase())) return fail(config, 409, `A brand named '${name}' already exists.`);
    const created = { id: state.nextIds.brand++, name, description: body.description || null, status: 'ACTIVE', createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() };
    state.brands.push(created); saveState(state);
    return Promise.resolve(makeResponse(config, 201, created));
  }
  let m = path.match(/^\/admin\/brands\/(\d+)$/);
  if (m && method === 'put') {
    const b = state.brands.find((x) => x.id === Number(m[1]));
    if (!b) return fail(config, 404, 'Brand not found.');
    b.name = String(body.name || b.name).trim(); b.description = body.description || null; b.updatedAt = new Date().toISOString();
    saveState(state); return Promise.resolve(makeResponse(config, 200, b));
  }
  m = path.match(/^\/admin\/brands\/(\d+)\/status$/);
  if (m && method === 'patch') {
    const b = state.brands.find((x) => x.id === Number(m[1]));
    if (!b) return fail(config, 404, 'Brand not found.');
    b.status = body.status; b.updatedAt = new Date().toISOString();
    saveState(state); return Promise.resolve(makeResponse(config, 200, b));
  }

  // Products
  if (path === '/admin/products' && method === 'get') {
    const q = String(params.search || '').toLowerCase();
    const list = state.products
      .map((p) => formatProduct(state, p, true))
      .filter((p) =>
        (!params.status || p.status === params.status) &&
        (!params.brandId || p.brandId === Number(params.brandId)) &&
        (!q || p.name.toLowerCase().includes(q) || p.brandName.toLowerCase().includes(q) || p.category.toLowerCase().includes(q))
      );
    return Promise.resolve(makeResponse(config, 200, list));
  }
  if (path === '/admin/products' && method === 'post') {
    const created = {
      id: state.nextIds.product++,
      brandId: Number(body.brandId),
      name: String(body.name).trim(),
      category: String(body.category).toUpperCase(),
      volumeMl: Number(body.volumeMl),
      eanBarcode: body.eanBarcode || null,
      purchasePrice: Number(body.purchasePrice),
      mrpPrice: Number(body.mrpPrice),
      lowStockThreshold: body.lowStockThreshold != null && body.lowStockThreshold !== '' ? Number(body.lowStockThreshold) : null,
      status: 'ACTIVE',
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    state.products.push(created); saveState(state);
    return Promise.resolve(makeResponse(config, 201, formatProduct(state, created, true)));
  }
  m = path.match(/^\/admin\/products\/(\d+)$/);
  if (m && method === 'put') {
    const p = state.products.find((x) => x.id === Number(m[1]));
    if (!p) return fail(config, 404, 'Product not found.');
    Object.assign(p, { brandId: Number(body.brandId), name: String(body.name).trim(), category: String(body.category).toUpperCase(), volumeMl: Number(body.volumeMl), eanBarcode: body.eanBarcode || null, purchasePrice: Number(body.purchasePrice), mrpPrice: Number(body.mrpPrice), lowStockThreshold: body.lowStockThreshold != null && body.lowStockThreshold !== '' ? Number(body.lowStockThreshold) : null, updatedAt: new Date().toISOString() });
    saveState(state); return Promise.resolve(makeResponse(config, 200, formatProduct(state, p, true)));
  }
  m = path.match(/^\/admin\/products\/(\d+)\/status$/);
  if (m && method === 'patch') {
    const p = state.products.find((x) => x.id === Number(m[1]));
    if (!p) return fail(config, 404, 'Product not found.');
    p.status = body.status; p.updatedAt = new Date().toISOString();
    saveState(state); return Promise.resolve(makeResponse(config, 200, formatProduct(state, p, true)));
  }

  // Bottles & QR
  if (path === '/admin/bottles/check-qr' && method === 'get') {
    const qr = String(params.qr || '').trim();
    const exists = state.bottles.some((b) => b.qrCode === qr);
    return Promise.resolve(makeResponse(config, 200, { qrCode: qr, exists, message: exists ? 'This bottle is already registered' : 'QR code is available for registration.' }));
  }
  if (path === '/admin/bottles' && method === 'get') {
    const q = String(params.search || '').toLowerCase();
    const list = state.bottles
      .map((bt) => formatBottle(state, bt))
      .filter((b) =>
        (!params.status || b.status === params.status) &&
        (!params.qrSource || b.qrSource === params.qrSource) &&
        (!q || b.qrCode.toLowerCase().includes(q) || b.productName.toLowerCase().includes(q) || b.brandName.toLowerCase().includes(q))
      )
      .reverse();
    return Promise.resolve(makeResponse(config, 200, list));
  }
  if (path === '/admin/bottles' && method === 'post') {
    const qr = String(body.qrCode || '').trim();
    if (!qr) return fail(config, 400, 'QR code cannot be blank.');
    if (state.bottles.some((b) => b.qrCode === qr)) return fail(config, 409, 'This bottle is already registered');
    const bt = { id: state.nextIds.bottle++, productId: Number(body.productId), qrCode: qr, qrSource: 'MANUFACTURER', status: 'AVAILABLE', addedById: user.id, soldAt: null, createdAt: new Date().toISOString() };
    state.bottles.push(bt);
    state.stockMovements.push({ id: state.nextIds.movement++, bottleId: bt.id, saleId: null, movementType: 'STOCK_IN', performedById: user.id, note: body.note || 'Single QR registration', createdAt: bt.createdAt });
    saveState(state);
    return Promise.resolve(makeResponse(config, 201, formatBottle(state, bt)));
  }
  if (path === '/admin/bottles/bulk' && method === 'post') {
    const codes = (body.qrCodes || []).map((c) => String(c).trim()).filter(Boolean);
    const seen = new Set();
    for (const c of codes) {
      if (seen.has(c)) return fail(config, 400, `Duplicate QR code found in batch: ${c}`);
      seen.add(c);
      if (state.bottles.some((b) => b.qrCode === c)) return fail(config, 409, `This bottle is already registered: ${c}`);
    }
    const created = codes.map((qr) => {
      const bt = { id: state.nextIds.bottle++, productId: Number(body.productId), qrCode: qr, qrSource: 'MANUFACTURER', status: 'AVAILABLE', addedById: user.id, soldAt: null, createdAt: new Date().toISOString() };
      state.bottles.push(bt);
      state.stockMovements.push({ id: state.nextIds.movement++, bottleId: bt.id, saleId: null, movementType: 'STOCK_IN', performedById: user.id, note: body.note || `Bulk QR (${codes.length} bottles)`, createdAt: bt.createdAt });
      return formatBottle(state, bt);
    });
    saveState(state);
    return Promise.resolve(makeResponse(config, 201, created));
  }
  if (path === '/admin/bottles/generate' && method === 'post') {
    const qty = Math.min(Math.max(Number(body.quantity || 1), 1), 50);
    const datePart = new Date().toISOString().slice(0, 10).replace(/-/g, '');
    const created = [];
    for (let i = 0; i < qty; i++) {
      const suffix = Math.random().toString(36).slice(2, 10).toUpperCase();
      const bt = { id: state.nextIds.bottle++, productId: Number(body.productId), qrCode: `WSP-${datePart}-${suffix}`, qrSource: 'SHOP_GENERATED', status: 'AVAILABLE', addedById: user.id, soldAt: null, createdAt: new Date().toISOString() };
      state.bottles.push(bt);
      state.stockMovements.push({ id: state.nextIds.movement++, bottleId: bt.id, saleId: null, movementType: 'STOCK_IN', performedById: user.id, note: body.note || 'Shop QR stickers', createdAt: bt.createdAt });
      created.push(formatBottle(state, bt));
    }
    saveState(state);
    return Promise.resolve(makeResponse(config, 201, created));
  }
  m = path.match(/^\/admin\/bottles\/(\d+)\/qr-image$/);
  if (m && method === 'get') {
    const bt = state.bottles.find((x) => x.id === Number(m[1]));
    if (!bt) return fail(config, 404, 'Bottle not found.');
    return Promise.resolve(makeResponse(config, 200, makeQrSvgBlob(bt.qrCode)));
  }
  m = path.match(/^\/admin\/bottles\/(\d+)\/damaged$/);
  if (m && method === 'patch') {
    const bt = state.bottles.find((x) => x.id === Number(m[1]));
    if (!bt || bt.status !== 'AVAILABLE') return fail(config, 409, 'Only AVAILABLE bottles can be marked damaged.');
    bt.status = 'DAMAGED';
    state.stockMovements.push({ id: state.nextIds.movement++, bottleId: bt.id, saleId: null, movementType: 'DAMAGED', performedById: user.id, note: body.note || 'Marked damaged', createdAt: new Date().toISOString() });
    saveState(state);
    return Promise.resolve(makeResponse(config, 200, formatBottle(state, bt)));
  }

  // Inventory
  if (path === '/admin/inventory/summary' && method === 'get') {
    const available = state.bottles.filter((b) => b.status === 'AVAILABLE').length;
    const sold = state.bottles.filter((b) => b.status === 'SOLD').length;
    const damaged = state.bottles.filter((b) => b.status === 'DAMAGED').length;
    return Promise.resolve(makeResponse(config, 200, { available, sold, damaged, total: available + sold + damaged }));
  }
  if ((path === '/admin/inventory/by-brand' || path === '/seller/inventory/by-brand') && method === 'get') {
    const map = new Map();
    for (const bt of state.bottles) {
      const p = state.products.find((x) => x.id === bt.productId);
      const b = state.brands.find((x) => x.id === p?.brandId);
      if (!b) continue;
      if (!map.has(b.id)) map.set(b.id, { brandId: b.id, brandName: b.name, availableCount: 0, soldCount: 0, damagedCount: 0, totalCount: 0 });
      const row = map.get(b.id);
      if (bt.status === 'AVAILABLE') row.availableCount++;
      else if (bt.status === 'SOLD') row.soldCount++;
      else row.damagedCount++;
      row.totalCount++;
    }
    return Promise.resolve(makeResponse(config, 200, [...map.values()].sort((a, b) => a.brandName.localeCompare(b.brandName))));
  }
  if ((path === '/admin/inventory/by-product' || path === '/seller/inventory/by-product') && method === 'get') {
    const includeCost = path.startsWith('/admin/');
    const q = String(params.search || '').toLowerCase();
    const list = state.products
      .filter((p) => p.status === 'ACTIVE')
      .map((p) => formatProduct(state, p, includeCost))
      .filter((p) => !q || p.name.toLowerCase().includes(q) || p.brandName.toLowerCase().includes(q));
    return Promise.resolve(makeResponse(config, 200, list));
  }
  if (path === '/admin/inventory/low-stock' && method === 'get') {
    return Promise.resolve(makeResponse(config, 200, state.products.map((p) => formatProduct(state, p, true)).filter((p) => p.lowStock)));
  }
  if (path === '/admin/inventory/movements' && method === 'get') {
    const q = String(params.search || '').toLowerCase();
    const list = state.stockMovements
      .map((mv) => {
        const bt = state.bottles.find((x) => x.id === mv.bottleId);
        const p = state.products.find((x) => x.id === bt?.productId);
        const b = state.brands.find((x) => x.id === p?.brandId);
        const u = state.users.find((x) => x.id === mv.performedById);
        const s = mv.saleId ? state.sales.find((x) => x.id === mv.saleId) : null;
        return { id: mv.id, bottleId: mv.bottleId, qrCode: bt?.qrCode || '', brandName: b?.name || '', productName: p?.name || '', volumeMl: p?.volumeMl || 0, movementType: mv.movementType, invoiceNumber: s?.invoiceNumber || null, performedByName: u?.fullName || '', note: mv.note, createdAt: mv.createdAt };
      })
      .filter((mv) => (!params.type || mv.movementType === params.type) && (!q || mv.qrCode.toLowerCase().includes(q) || mv.productName.toLowerCase().includes(q) || mv.brandName.toLowerCase().includes(q)))
      .reverse();
    return Promise.resolve(makeResponse(config, 200, list));
  }

  // Sellers
  if (path === '/admin/sellers' && method === 'get') {
    const list = state.users.filter((u) => u.role === 'SELLER').map((u) => {
      const own = state.sales.filter((s) => s.sellerId === u.id);
      return { id: u.id, fullName: u.fullName, email: u.email, phone: u.phone, status: u.status, totalSalesCount: own.length, totalBottlesSold: own.reduce((a, s) => a + s.totalBottles, 0), totalRevenue: own.reduce((a, s) => a + s.totalMrpAmount, 0), createdAt: u.createdAt };
    });
    return Promise.resolve(makeResponse(config, 200, list));
  }
  if (path === '/admin/sellers' && method === 'post') {
    const email = String(body.email || '').trim().toLowerCase();
    if (state.users.some((u) => u.email.toLowerCase() === email)) return fail(config, 409, 'An account with this email already exists.');
    const s = { id: state.nextIds.user++, fullName: String(body.fullName).trim(), email, phone: body.phone || null, password: body.password, role: 'SELLER', status: 'ACTIVE', createdAt: new Date().toISOString() };
    state.users.push(s); saveState(state);
    return Promise.resolve(makeResponse(config, 201, { id: s.id, fullName: s.fullName, email: s.email, phone: s.phone, status: s.status, totalSalesCount: 0, totalBottlesSold: 0, totalRevenue: 0, createdAt: s.createdAt }));
  }
  m = path.match(/^\/admin\/sellers\/(\d+)$/);
  if (m && method === 'put') {
    const s = state.users.find((u) => u.id === Number(m[1]) && u.role === 'SELLER');
    if (!s) return fail(config, 404, 'Seller not found.');
    s.fullName = String(body.fullName).trim(); s.email = String(body.email).trim().toLowerCase(); s.phone = body.phone || null;
    saveState(state); return Promise.resolve(makeResponse(config, 200, { id: s.id, fullName: s.fullName, email: s.email, phone: s.phone, status: s.status }));
  }
  m = path.match(/^\/admin\/sellers\/(\d+)\/status$/);
  if (m && method === 'patch') {
    const s = state.users.find((u) => u.id === Number(m[1]) && u.role === 'SELLER');
    if (!s) return fail(config, 404, 'Seller not found.');
    s.status = body.status; saveState(state);
    return Promise.resolve(makeResponse(config, 200, { id: s.id, status: s.status }));
  }
  m = path.match(/^\/admin\/sellers\/(\d+)\/reset-password$/);
  if (m && method === 'patch') {
    const s = state.users.find((u) => u.id === Number(m[1]) && u.role === 'SELLER');
    if (!s) return fail(config, 404, 'Seller not found.');
    s.password = body.newPassword; saveState(state);
    return Promise.resolve(makeResponse(config, 200, { message: 'Seller password updated.' }));
  }

  // Seller Dashboard & Lookup & Checkout
  if (path === '/seller/dashboard' && method === 'get') {
    const today = new Date().toISOString().slice(0, 10);
    const own = state.sales.filter((s) => s.sellerId === user.id).slice().reverse();
    const ownToday = own.filter((s) => s.createdAt.slice(0, 10) === today);
    return Promise.resolve(makeResponse(config, 200, {
      totalAvailableBottles: state.bottles.filter((b) => b.status === 'AVAILABLE').length,
      todayPersonalSales: ownToday.reduce((a, s) => a + s.totalMrpAmount, 0),
      todayPersonalBottles: ownToday.reduce((a, s) => a + s.totalBottles, 0),
      todayPersonalTransactions: ownToday.length,
      recentTransactions: own.slice(0, 8).map((s) => formatSale(state, s, false)),
    }));
  }
  if (path === '/seller/lookup' && method === 'get') {
    const code = String(params.code || '').trim();
    const bt = state.bottles.find((x) => x.qrCode === code);
    if (bt) {
      if (bt.status === 'SOLD') return fail(config, 409, `This bottle has already been sold (QR: ${code}).`);
      if (bt.status === 'DAMAGED') return fail(config, 409, 'This bottle is marked as DAMAGED.');
      const fb = formatBottle(state, bt);
      return Promise.resolve(makeResponse(config, 200, { ...fb, trackingMode: 'QR_UNIT', bottleId: fb.id, availableQuantity: 1 }));
    }
    const bulkProd = state.products.find((p) => p.trackingMode === 'BULK_BARCODE' && p.eanBarcode === code);
    if (bulkProd) {
      const fp = formatProduct(state, bulkProd, false);
      if (fp.availableQuantity <= 0) return fail(config, 409, `Out of stock: ${fp.brandName} ${fp.name}.`);
      return Promise.resolve(makeResponse(config, 200, {
        trackingMode: 'BULK_BARCODE', bottleId: null, qrCode: null, productId: fp.id,
        eanBarcode: fp.eanBarcode, brandName: fp.brandName, productName: fp.name,
        volumeMl: fp.volumeMl, mrpPrice: fp.mrpPrice, availableQuantity: fp.availableQuantity,
      }));
    }
    return fail(config, 404, `No registered bottle QR or barcode found for: ${code}`);
  }
  if (path === '/seller/sales' && method === 'post') {
    const codes = (body.qrCodes || []).map((c) => String(c).trim()).filter(Boolean);
    const bulkItems = body.bulkItems || [];
    if (codes.length === 0 && bulkItems.length === 0) return fail(config, 400, 'Billing cart cannot be empty.');
    const found = [];
    for (const qr of codes) {
      const bt = state.bottles.find((x) => x.qrCode === qr);
      if (!bt) return fail(config, 404, `Unregistered QR code: ${qr}`);
      if (bt.status !== 'AVAILABLE') return fail(config, 409, `Bottle ${qr} is not available (status: ${bt.status}).`);
      found.push(bt);
    }
    const now = new Date().toISOString();
    const rate = Number(state.shopSettings.taxRatePercent || 0);
    let sub = 0; let tax = 0; let total = 0; let units = 0;
    const saleId = state.nextIds.sale++;
    const invNo = `${state.shopSettings.invoicePrefix}-${now.slice(0, 10).replace(/-/g, '')}-${Math.random().toString(36).slice(2, 6).toUpperCase()}`;
    const items = [];
    found.forEach((bt, idx) => {
      const p = state.products.find((x) => x.id === bt.productId);
      const br = calcInclusive(p.mrpPrice, rate);
      sub += br.basePrice; tax += br.taxAmount; total += br.mrp; units += 1;
      bt.status = 'SOLD'; bt.soldAt = now;
      state.stockMovements.push({ id: state.nextIds.movement++, bottleId: bt.id, productId: p.id, quantity: 1, saleId, movementType: 'SALE', performedById: user.id, note: `Sold under invoice ${invNo}`, createdAt: now });
      items.push({ id: saleId * 100 + idx, productId: p.id, bottleId: bt.id, quantity: 1, unitPurchasePrice: Number(p.purchasePrice || 0), unitMrp: br.mrp, unitBasePrice: br.basePrice, unitTaxAmount: br.taxAmount, itemStatus: 'SOLD' });
    });
    bulkItems.forEach((bi, idx) => {
      const p = state.products.find((x) => x.id === Number(bi.productId));
      const qty = Number(bi.quantity || 1);
      if (!p || p.bulkQuantity < qty) return;
      const br = calcInclusive(p.mrpPrice, rate);
      sub += br.basePrice * qty; tax += br.taxAmount * qty; total += br.mrp * qty; units += qty;
      p.bulkQuantity -= qty;
      state.stockMovements.push({ id: state.nextIds.movement++, bottleId: null, productId: p.id, quantity: qty, saleId, movementType: 'SALE', performedById: user.id, note: `Sold under invoice ${invNo}`, createdAt: now });
      items.push({ id: saleId * 100 + 50 + idx, productId: p.id, bottleId: null, quantity: qty, unitPurchasePrice: Number(p.purchasePrice || 0), unitMrp: br.mrp, unitBasePrice: br.basePrice, unitTaxAmount: br.taxAmount, itemStatus: 'SOLD' });
    });
    const pm = body.paymentMethod || 'CASH';
    const roundedTotal = Math.round(total * 100) / 100;
    let cashAmt = pm === 'CASH' ? roundedTotal : 0;
    let upiAmt = pm === 'UPI' ? roundedTotal : 0;
    let cardAmt = pm === 'CARD' ? roundedTotal : 0;
    if (pm === 'SPLIT') {
      cashAmt = Math.round(Number(body.cashAmount || 0) * 100) / 100;
      upiAmt = Math.round(Number(body.upiAmount || 0) * 100) / 100;
      cardAmt = Math.round(Number(body.cardAmount || 0) * 100) / 100;
      if (Math.abs((cashAmt + upiAmt + cardAmt) - roundedTotal) >= 0.01) {
        return fail(config, 400, `Split payment amounts must add up exactly to ₹${roundedTotal.toFixed(2)}.`);
      }
    }
    const sale = { id: saleId, invoiceNumber: invNo, sellerId: user.id, customerPhone: body.customerPhone || null, totalBottles: units, subtotalBase: Math.round(sub * 100) / 100, taxRatePercent: rate, taxAmount: Math.round(tax * 100) / 100, totalMrpAmount: roundedTotal, refundedAmount: 0, status: 'COMPLETED', paymentMethod: pm, cashAmount: cashAmt, upiAmount: upiAmt, cardAmount: cardAmt, createdAt: now, items };
    state.sales.push(sale); saveState(state);
    return Promise.resolve(makeResponse(config, 201, formatSale(state, sale, true)));
  }

  // Returns & Cancels
  if (path === '/seller/returns' && method === 'get') {
    const list = (state.returnRequests || []).filter((r) => r.requestedById === user.id).slice().reverse();
    return Promise.resolve(makeResponse(config, 200, list));
  }
  if (path === '/seller/returns' && method === 'post') {
    const sale = state.sales.find((s) => s.id === Number(body.saleId));
    if (!sale) return fail(config, 404, 'Sale not found.');
    const item = body.saleItemId ? sale.items.find((i) => i.id === Number(body.saleItemId)) : null;
    const p = item ? state.products.find((x) => x.id === (item.productId || state.bottles.find((b) => b.id === item.bottleId)?.productId)) : null;
    const rr = {
      id: state.nextIds.returnReq++, saleId: sale.id, invoiceNumber: sale.invoiceNumber, saleItemId: item?.id || null,
      itemLabel: item ? `${p?.name || 'Item'} × ${item.quantity || 1}` : `Full Bill (${sale.totalBottles} units)`,
      refundAmount: item ? Number(item.unitMrp) * Number(item.quantity || 1) : Number(sale.totalMrpAmount) - Number(sale.refundedAmount || 0),
      requestType: body.requestType, conditionType: body.conditionType || 'RESELLABLE', reason: body.reason,
      status: 'PENDING', requestedById: user.id, requestedByName: user.fullName, reviewedByName: null, createdAt: new Date().toISOString(),
    };
    state.returnRequests = state.returnRequests || [];
    state.returnRequests.push(rr); saveState(state);
    return Promise.resolve(makeResponse(config, 201, rr));
  }
  if (path === '/admin/returns' && method === 'get') {
    const list = (state.returnRequests || []).filter((r) => !params.status || r.status === params.status).slice().reverse();
    return Promise.resolve(makeResponse(config, 200, list));
  }
  const applyDemoRestore = (sale, item, damaged) => {
    item.itemStatus = damaged ? 'DAMAGED_RETURN' : 'RETURNED';
    const qty = Number(item.quantity || 1);
    const pid = item.productId || (item.bottleId ? state.bottles.find((b) => b.id === item.bottleId)?.productId : null);
    if (item.bottleId) {
      const bt = state.bottles.find((b) => b.id === item.bottleId);
      if (bt) { bt.status = damaged ? 'DAMAGED' : 'AVAILABLE'; if (!damaged) bt.soldAt = null; }
    } else if (!damaged && item.productId) {
      const p = state.products.find((x) => x.id === item.productId);
      if (p && p.trackingMode === 'BULK_BARCODE') p.bulkQuantity = Number(p.bulkQuantity || 0) + qty;
    }
    state.stockMovements.push({
      id: state.nextIds.movement++, bottleId: item.bottleId || null, productId: pid, quantity: qty,
      saleId: sale.id, movementType: damaged ? 'DAMAGED' : 'RETURN_IN', performedById: user.id,
      note: `Returned on ${sale.invoiceNumber}`, createdAt: new Date().toISOString(),
    });
  };
  m = path.match(/^\/admin\/returns\/(\d+)\/(approve|reject)$/);
  if (m && method === 'post') {
    const rr = (state.returnRequests || []).find((r) => r.id === Number(m[1]));
    if (!rr) return fail(config, 404, 'Request not found.');
    const action = m[2];
    if (action === 'approve') {
      const sale = state.sales.find((s) => s.id === rr.saleId);
      const damaged = (body.conditionType || rr.conditionType) === 'DAMAGED';
      if (rr.requestType === 'CANCEL_BILL') {
        sale.items.filter((i) => (i.itemStatus || 'SOLD') === 'SOLD').forEach((i) => applyDemoRestore(sale, i, damaged));
        sale.status = 'CANCELLED'; sale.refundedAmount = sale.totalMrpAmount;
      } else if (rr.saleItemId) {
        const it = sale.items.find((i) => i.id === rr.saleItemId);
        if (it) applyDemoRestore(sale, it, damaged);
        const ref = sale.items.filter((i) => (i.itemStatus || 'SOLD') !== 'SOLD').reduce((a, i) => a + Number(i.unitMrp) * Number(i.quantity || 1), 0);
        sale.refundedAmount = Math.min(sale.totalMrpAmount, ref);
        sale.status = sale.items.every((i) => (i.itemStatus || 'SOLD') !== 'SOLD') ? 'CANCELLED' : 'PARTIALLY_RETURNED';
      }
      rr.status = 'APPROVED';
    } else {
      rr.status = 'REJECTED';
    }
    rr.reviewedByName = user.fullName; rr.reviewNote = body.note || null; rr.reviewedAt = new Date().toISOString();
    saveState(state);
    return Promise.resolve(makeResponse(config, 200, rr));
  }
  m = path.match(/^\/admin\/sales\/(\d+)\/cancel$/);
  if (m && method === 'post') {
    const sale = state.sales.find((s) => s.id === Number(m[1]));
    if (!sale) return fail(config, 404, 'Sale not found.');
    const damaged = body.conditionType === 'DAMAGED';
    sale.items.filter((i) => (i.itemStatus || 'SOLD') === 'SOLD').forEach((i) => applyDemoRestore(sale, i, damaged));
    sale.status = 'CANCELLED'; sale.refundedAmount = sale.totalMrpAmount;
    saveState(state);
    return Promise.resolve(makeResponse(config, 200, formatSale(state, sale, true)));
  }
  m = path.match(/^\/admin\/sales\/(\d+)\/items\/(\d+)\/return$/);
  if (m && method === 'post') {
    const sale = state.sales.find((s) => s.id === Number(m[1]));
    const it = sale?.items.find((i) => i.id === Number(m[2]));
    if (!sale || !it) return fail(config, 404, 'Item not found.');
    applyDemoRestore(sale, it, body.conditionType === 'DAMAGED');
    const ref = sale.items.filter((i) => (i.itemStatus || 'SOLD') !== 'SOLD').reduce((a, i) => a + Number(i.unitMrp) * Number(i.quantity || 1), 0);
    sale.refundedAmount = Math.min(sale.totalMrpAmount, ref);
    sale.status = sale.items.every((i) => (i.itemStatus || 'SOLD') !== 'SOLD') ? 'CANCELLED' : 'PARTIALLY_RETURNED';
    saveState(state);
    return Promise.resolve(makeResponse(config, 200, formatSale(state, sale, true)));
  }

  // Profit Report & Excise Register (Draft)
  if (path === '/admin/reports/profit' && method === 'get') {
    const groupBy = String(params.groupBy || 'day');
    const bucket = new Map();
    let totalRev = 0; let totalCost = 0; let totalUnits = 0;
    for (const s of state.sales.filter((x) => x.status !== 'CANCELLED' && inDateRange(x.createdAt, params.from, params.to))) {
      for (const it of s.items) {
        if ((it.itemStatus || 'SOLD') !== 'SOLD') continue;
        const bt = it.bottleId ? state.bottles.find((b) => b.id === it.bottleId) : null;
        const p = state.products.find((x) => x.id === (it.productId || bt?.productId));
        const b = state.brands.find((x) => x.id === p?.brandId);
        const qty = Number(it.quantity || 1);
        const rev = Number(it.unitMrp) * qty;
        const cost = Number(it.unitPurchasePrice ?? p?.purchasePrice ?? 0) * qty;
        const key = groupBy === 'brand' ? (b?.name || 'Other') : groupBy === 'month' ? s.createdAt.slice(0, 7) : s.createdAt.slice(0, 10);
        if (!bucket.has(key)) bucket.set(key, { label: key, units: 0, revenue: 0, cost: 0 });
        const row = bucket.get(key); row.units += qty; row.revenue += rev; row.cost += cost;
        totalUnits += qty; totalRev += rev; totalCost += cost;
      }
    }
    const rows = [...bucket.values()].map((r) => {
      const profit = Math.round((r.revenue - r.cost) * 100) / 100;
      const marginPercent = r.revenue > 0 ? Math.round((profit * 10000) / r.revenue) / 100 : 0;
      return { ...r, profit, marginPercent };
    });
    const grossProfit = Math.round((totalRev - totalCost) * 100) / 100;
    const marginPercent = totalRev > 0 ? Math.round((grossProfit * 10000) / totalRev) / 100 : 0;
    return Promise.resolve(makeResponse(config, 200, { groupBy, totalRevenue: totalRev, totalCost, grossProfit, marginPercent, totalUnits, rows }));
  }
  if (path === '/admin/reports/excise-register' && method === 'get') {
    const target = String(params.date || new Date().toISOString().slice(0, 10));
    const rows = state.products.filter((p) => p.status === 'ACTIVE').map((p) => {
      const fp = formatProduct(state, p, false);
      const dayMovs = (state.stockMovements || []).filter((mv) => {
        const mvPid = mv.productId || (mv.bottleId ? state.bottles.find((b) => b.id === mv.bottleId)?.productId : null);
        return mvPid === p.id && String(mv.createdAt || '').slice(0, 10) === target;
      });
      const sumType = (...types) => dayMovs.filter((mv) => types.includes(mv.movementType)).reduce((a, mv) => a + Number(mv.quantity || 1), 0);
      const receivedIn = sumType('STOCK_IN');
      const sold = sumType('SALE');
      const returned = sumType('RETURN_IN', 'CANCEL_RESTORE');
      const damaged = sumType('DAMAGED');
      const closing = fp.availableQuantity;
      const opening = Math.max(0, closing - receivedIn + sold - returned + damaged);
      const liters = Math.round(((closing * p.volumeMl) / 1000) * 1000) / 1000;
      return { productId: p.id, brandName: fp.brandName, productName: p.name, category: p.category, volumeMl: p.volumeMl, openingStock: opening, receivedIn, sold, returned, damaged, closingStock: closing, closingBulkLiters: liters };
    });
    return Promise.resolve(makeResponse(config, 200, rows));
  }

  // Day Closing (split-aware + owner edit/reopen)
  const calcDemoExpected = (date) => {
    const list = state.sales.filter((s) => s.createdAt.slice(0, 10) === date);
    let cash = 0; let upi = 0; let card = 0;
    for (const s of list) {
      if (s.status === 'CANCELLED') continue;
      const net = Math.max(0, Number(s.totalMrpAmount || 0) - Number(s.refundedAmount || 0));
      const tot = Number(s.totalMrpAmount || 0);
      if (net === 0 || tot === 0) continue;
      if (s.paymentMethod === 'SPLIT') {
        const ratio = net / tot;
        const nc = Math.round(Number(s.cashAmount || 0) * ratio * 100) / 100;
        const nu = Math.round(Number(s.upiAmount || 0) * ratio * 100) / 100;
        cash += nc; upi += nu; card += Math.max(0, net - nc - nu);
      } else if (s.paymentMethod === 'CASH') cash += net;
      else if (s.paymentMethod === 'UPI') upi += net;
      else card += net;
    }
    const refunds = list.reduce((a, s) => a + Number(s.refundedAmount || 0), 0);
    return { cash: Math.round(cash * 100) / 100, upi: Math.round(upi * 100) / 100, card: Math.round(card * 100) / 100, refunds: Math.round(refunds * 100) / 100 };
  };
  if (path === '/admin/day-closing/preview' && method === 'get') {
    const date = String(params.date || new Date().toISOString().slice(0, 10));
    const t = calcDemoExpected(date);
    return Promise.resolve(makeResponse(config, 200, {
      closingDate: date, expectedCash: t.cash, expectedUpi: t.upi, expectedCard: t.card,
      totalRefunds: t.refunds, totalExpectedSales: Math.round((t.cash + t.upi + t.card) * 100) / 100,
      alreadyClosed: (state.dayClosings || []).some((d) => d.closingDate === date),
    }));
  }
  if (path === '/admin/day-closing' && method === 'get') {
    return Promise.resolve(makeResponse(config, 200, (state.dayClosings || []).slice().reverse()));
  }
  if (path === '/admin/day-closing' && method === 'post') {
    state.dayClosings = state.dayClosings || [];
    if (state.dayClosings.some((d) => d.closingDate === body.closingDate)) return fail(config, 409, `Day closing already saved for ${body.closingDate}.`);
    const t = calcDemoExpected(body.closingDate);
    const opening = Number(body.openingCash || 0);
    const dc = {
      id: state.nextIds.closing++, closingDate: body.closingDate, openingCash: opening,
      expectedCash: t.cash, expectedUpi: t.upi, expectedCard: t.card,
      countedCash: Number(body.countedCash || 0), settledUpi: Number(body.settledUpi || 0), settledCard: Number(body.settledCard || 0),
      cashVariance: Number(body.countedCash || 0) - (opening + t.cash),
      upiVariance: Number(body.settledUpi || 0) - t.upi,
      cardVariance: Number(body.settledCard || 0) - t.card,
      totalRefunds: t.refunds, notes: body.notes || null, closedByName: user.fullName, closedAt: new Date().toISOString(),
    };
    state.dayClosings.push(dc); saveState(state);
    return Promise.resolve(makeResponse(config, 201, dc));
  }
  m = path.match(/^\/admin\/day-closing\/(\d+)$/);
  if (m && method === 'put') {
    const dc = (state.dayClosings || []).find((d) => d.id === Number(m[1]));
    if (!dc) return fail(config, 404, 'Day closing record not found.');
    const t = calcDemoExpected(dc.closingDate);
    const opening = Number(body.openingCash || 0);
    Object.assign(dc, {
      openingCash: opening, expectedCash: t.cash, expectedUpi: t.upi, expectedCard: t.card,
      countedCash: Number(body.countedCash || 0), settledUpi: Number(body.settledUpi || 0), settledCard: Number(body.settledCard || 0),
      cashVariance: Number(body.countedCash || 0) - (opening + t.cash),
      upiVariance: Number(body.settledUpi || 0) - t.upi,
      cardVariance: Number(body.settledCard || 0) - t.card,
      totalRefunds: t.refunds, notes: body.notes || dc.notes, closedByName: user.fullName, closedAt: new Date().toISOString(),
    });
    saveState(state);
    return Promise.resolve(makeResponse(config, 200, dc));
  }

  // Suppliers & Purchases
  if (path === '/admin/suppliers' && method === 'get') return Promise.resolve(makeResponse(config, 200, state.suppliers || []));
  if (path === '/admin/suppliers' && method === 'post') {
    const s = { id: state.nextIds.supplier++, name: String(body.name).trim(), phone: body.phone || null, gstNo: body.gstNo || null, address: body.address || null, status: 'ACTIVE', createdAt: new Date().toISOString() };
    state.suppliers = state.suppliers || []; state.suppliers.push(s); saveState(state);
    return Promise.resolve(makeResponse(config, 201, s));
  }
  if (path === '/admin/purchases' && method === 'get') return Promise.resolve(makeResponse(config, 200, (state.purchases || []).slice().reverse()));
  if (path === '/admin/purchases' && method === 'post') {
    const sup = (state.suppliers || []).find((x) => x.id === Number(body.supplierId));
    let total = 0;
    const items = (body.items || []).map((line, i) => {
      const p = state.products.find((x) => x.id === Number(line.productId));
      const qty = Number(line.quantity || 1); const cost = Number(line.unitCost || 0);
      total += qty * cost;
      if (p) {
        p.purchasePrice = cost;
        if (p.trackingMode === 'BULK_BARCODE') {
          p.bulkQuantity = Number(p.bulkQuantity || 0) + qty;
          state.stockMovements.push({
            id: state.nextIds.movement++, bottleId: null, productId: p.id, quantity: qty, saleId: null,
            movementType: 'STOCK_IN', performedById: user.id,
            note: `Supplier bill ${body.invoiceNumber} (${sup?.name || ''})`, createdAt: new Date().toISOString(),
          });
        }
      }
      return { id: i + 1, productId: p?.id, productName: p?.name || '', brandName: '', volumeMl: p?.volumeMl || 0, quantity: qty, unitCost: cost, lineTotal: qty * cost };
    });
    const pur = { id: state.nextIds.purchase++, supplierId: sup?.id, supplierName: sup?.name || '', invoiceNumber: body.invoiceNumber, invoiceDate: body.invoiceDate, paymentStatus: body.paymentStatus || 'PAID', totalAmount: total, note: body.note || null, recordedByName: user.fullName, createdAt: new Date().toISOString(), items };
    state.purchases = state.purchases || []; state.purchases.push(pur); saveState(state);
    return Promise.resolve(makeResponse(config, 201, pur));
  }

  // Sales list, details & printable receipt
  if ((path === '/admin/sales' || path === '/seller/sales') && method === 'get') {
    const filterSeller = path.startsWith('/seller/') ? user.id : (params.sellerId ? Number(params.sellerId) : null);
    const list = state.sales
      .filter((s) => (!filterSeller || s.sellerId === filterSeller) && inDateRange(s.createdAt, params.from, params.to))
      .slice().reverse()
      .map((s) => formatSale(state, s, false));
    return Promise.resolve(makeResponse(config, 200, list));
  }
  m = path.match(/^\/(admin|seller)\/sales\/(\d+)$/);
  if (m && method === 'get') {
    const s = state.sales.find((x) => x.id === Number(m[2]));
    if (!s) return fail(config, 404, 'Sale not found.');
    if (m[1] === 'seller' && user.role !== 'ADMIN' && s.sellerId !== user.id) return fail(config, 403, 'You can only view your own sales.');
    return Promise.resolve(makeResponse(config, 200, formatSale(state, s, true)));
  }
  m = path.match(/^\/(admin|seller)\/sales\/(\d+)\/receipt$/);
  if (m && method === 'get') {
    const s = state.sales.find((x) => x.id === Number(m[2]));
    if (!s) return fail(config, 404, 'Sale not found.');
    if (m[1] === 'seller' && user.role !== 'ADMIN' && s.sellerId !== user.id) return fail(config, 403, 'You can only view receipts for your own sales.');
    return Promise.resolve(makeResponse(config, 200, makePrintableReceiptHtml(state, s, params.format || 'a5')));
  }

  // Reports & Exports
  if (path === '/admin/reports/by-brand' && method === 'get') {
    const map = new Map();
    for (const s of state.sales.filter((x) => x.status !== 'CANCELLED' && inDateRange(x.createdAt, params.from, params.to))) {
      for (const it of s.items) {
        if ((it.itemStatus || 'SOLD') !== 'SOLD') continue;
        const bt = it.bottleId ? state.bottles.find((x) => x.id === it.bottleId) : null;
        const p = state.products.find((x) => x.id === (it.productId || bt?.productId));
        const b = state.brands.find((x) => x.id === p?.brandId);
        if (!b) continue;
        const qty = Number(it.quantity || 1);
        if (!map.has(b.id)) map.set(b.id, { id: b.id, label: b.name, secondaryLabel: null, quantitySold: 0, transactionsCount: 0, totalRevenue: 0 });
        const r = map.get(b.id); r.quantitySold += qty; r.totalRevenue += Number(it.unitMrp) * qty;
      }
    }
    return Promise.resolve(makeResponse(config, 200, [...map.values()].sort((a, b) => b.totalRevenue - a.totalRevenue)));
  }
  if (path === '/admin/reports/by-product' && method === 'get') {
    const map = new Map();
    for (const s of state.sales.filter((x) => x.status !== 'CANCELLED' && inDateRange(x.createdAt, params.from, params.to))) {
      for (const it of s.items) {
        if ((it.itemStatus || 'SOLD') !== 'SOLD') continue;
        const bt = it.bottleId ? state.bottles.find((x) => x.id === it.bottleId) : null;
        const p = state.products.find((x) => x.id === (it.productId || bt?.productId));
        const b = state.brands.find((x) => x.id === p?.brandId);
        if (!p) continue;
        const qty = Number(it.quantity || 1);
        if (!map.has(p.id)) map.set(p.id, { id: p.id, label: `${p.name} (${p.volumeMl}ml)`, secondaryLabel: b?.name || '', quantitySold: 0, transactionsCount: 0, totalRevenue: 0 });
        const r = map.get(p.id); r.quantitySold += qty; r.totalRevenue += Number(it.unitMrp) * qty;
      }
    }
    return Promise.resolve(makeResponse(config, 200, [...map.values()].sort((a, b) => b.totalRevenue - a.totalRevenue)));
  }
  if (path === '/admin/reports/by-seller' && method === 'get') {
    const map = new Map();
    for (const s of state.sales.filter((x) => x.status !== 'CANCELLED' && inDateRange(x.createdAt, params.from, params.to))) {
      const u = state.users.find((x) => x.id === s.sellerId);
      if (!u) continue;
      const activeQty = s.items.filter((i) => (i.itemStatus || 'SOLD') === 'SOLD').reduce((a, i) => a + Number(i.quantity || 1), 0);
      const net = Math.max(0, Number(s.totalMrpAmount || 0) - Number(s.refundedAmount || 0));
      if (!map.has(u.id)) map.set(u.id, { id: u.id, label: u.fullName, secondaryLabel: u.email, quantitySold: 0, transactionsCount: 0, totalRevenue: 0 });
      const r = map.get(u.id); r.transactionsCount++; r.quantitySold += activeQty; r.totalRevenue += net;
    }
    return Promise.resolve(makeResponse(config, 200, [...map.values()].sort((a, b) => b.totalRevenue - a.totalRevenue)));
  }
  if (path === '/admin/reports/export/pdf' && method === 'get') {
    const list = state.sales.filter((s) => inDateRange(s.createdAt, params.from, params.to)).map((s) => formatSale(state, s, false));
    const total = list.reduce((a, s) => a + s.totalMrpAmount, 0);
    const rows = list.map((s) => `<tr><td>${s.invoiceNumber}</td><td>${new Date(s.createdAt).toLocaleString('en-IN')}</td><td>${s.sellerName}</td><td>${s.totalBottles}</td><td>${s.paymentMethod}</td><td style="text-align:right">₹${s.totalMrpAmount.toFixed(2)}</td></tr>`).join('');
    const html = `<!doctype html><html><head><meta charset="utf-8"/><title>Sales Report</title><style>body{font-family:system-ui,sans-serif;max-width:900px;margin:24px auto;color:#1d2618;padding:0 16px}h1{color:#0f766e}table{width:100%;border-collapse:collapse}th{background:#0f766e;color:#fff;padding:8px;text-align:left}td{padding:8px;border-bottom:1px solid #dde2d3}tr:nth-child(even) td{background:#f5f7f0}</style></head><body><h1>${state.shopSettings.shopName} — Sales Report (Demo)</h1><p>Total Invoices: <strong>${list.length}</strong> · Total Revenue (MRP): <strong>₹${total.toFixed(2)}</strong></p><table><thead><tr><th>Invoice</th><th>Date</th><th>Seller</th><th>Bottles</th><th>Payment</th><th style="text-align:right">Total MRP</th></tr></thead><tbody>${rows}</tbody></table></body></html>`;
    return Promise.resolve(makeResponse(config, 200, new Blob([html], { type: 'text/html' })));
  }
  if (path === '/admin/reports/export/excel' && method === 'get') {
    const list = state.sales.filter((s) => inDateRange(s.createdAt, params.from, params.to)).map((s) => formatSale(state, s, false));
    return Promise.resolve(makeResponse(config, 200, makeCsvReportBlob(list)));
  }

  return fail(config, 404, `Demo endpoint not implemented: ${method.toUpperCase()} ${path}`);
}
