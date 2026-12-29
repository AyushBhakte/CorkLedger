export function formatINR(amount) {
  const num = Number(amount ?? 0);
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num);
}

export function formatDateTime(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatDateInput(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export const CATEGORIES = [
  'WHISKY',
  'WINE',
  'BEER',
  'RUM',
  'VODKA',
  'GIN',
  'BRANDY',
  'SCOTCH',
  'TEQUILA',
  'OTHER',
];

export function buildWhatsAppBillUrl(shopName, sale, customPhone) {
  const raw = String(customPhone || sale?.customerPhone || '').replace(/\D/g, '');
  const phone = raw.length === 10 ? `91${raw}` : raw;
  const lines = [
    `*${shopName || 'Wine Shop'}*`,
    `Bill: ${sale.invoiceNumber}`,
    `Date: ${formatDateTime(sale.createdAt)}`,
    '--------------------',
  ];
  if (Array.isArray(sale.items) && sale.items.length > 0) {
    sale.items.forEach((it) => {
      const qty = it.quantity || 1;
      const amt = it.lineMrp ?? Number(it.unitMrp || 0) * qty;
      lines.push(`${it.brandName} ${it.productName} (${it.volumeMl}ml) x${qty} — ${formatINR(amt)}`);
    });
    lines.push('--------------------');
  }
  const net = sale.netMrpAmount ?? sale.totalMrpAmount;
  lines.push(`*Total Paid (MRP): ${formatINR(net)}*`);
  lines.push(`Payment: ${sale.paymentMethod}`);
  if (sale.status && sale.status !== 'COMPLETED') {
    lines.push(`Status: ${String(sale.status).replace(/_/g, ' ')}`);
  }
  lines.push('All taxes included in MRP. Thank you!');
  const text = encodeURIComponent(lines.join('\n'));
  return phone ? `https://wa.me/${phone}?text=${text}` : `https://wa.me/?text=${text}`;
}
