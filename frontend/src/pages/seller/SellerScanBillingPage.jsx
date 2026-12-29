import { useCallback, useEffect, useState } from 'react';
import { Camera, CloudOff, MessageCircle, Minus, Plus, Printer, RefreshCw, Trash2, Zap } from 'lucide-react';
import api, { downloadAuthorizedFile, getErrorMessage } from '../../api/client';
import { SaleBurst } from '../../components/motion';
import CashChange from '../../components/CashChange';
import QrScannerModal from '../../components/QrScannerModal';
import { useShop } from '../../context/ShopContext';
import { useToast } from '../../context/ToastContext';
import { buildWhatsAppBillUrl, formatINR } from '../../utils/format';

const OFFLINE_QUEUE_KEY = 'cl_offline_sales_queue_v1';
const CATALOG_CACHE_KEY = 'cl_pos_catalog_cache_v1';

function loadQueue() {
  try { return JSON.parse(localStorage.getItem(OFFLINE_QUEUE_KEY) || '[]'); } catch { return []; }
}
function saveQueue(q) {
  localStorage.setItem(OFFLINE_QUEUE_KEY, JSON.stringify(q));
}

export default function SellerScanBillingPage() {
  const toast = useToast();
  const { shopName } = useShop();
  const [settings, setSettings] = useState({ taxRatePercent: 0 });
  const [quickItems, setQuickItems] = useState([]);
  const [codeInput, setCodeInput] = useState('');
  const [lookupError, setLookupError] = useState('');
  const [lookingUp, setLookingUp] = useState(false);
  const [scannerOpen, setScannerOpen] = useState(false);
  const [scanFeedback, setScanFeedback] = useState(null);

  const [cart, setCart] = useState([]);
  const [paymentMethod, setPaymentMethod] = useState('CASH');
  const [splitCash, setSplitCash] = useState('');
  const [splitUpi, setSplitUpi] = useState('');
  const [splitCard, setSplitCard] = useState('');
  const [customerPhone, setCustomerPhone] = useState('');
  const [checkingOut, setCheckingOut] = useState(false);
  const [completedSale, setCompletedSale] = useState(null);
  const [cashReceived, setCashReceived] = useState('');
  const [lastChange, setLastChange] = useState(null);

  // Offline billing queue
  const [online, setOnline] = useState(typeof navigator !== 'undefined' ? navigator.onLine : true);
  const [offlineQueue, setOfflineQueue] = useState(loadQueue);
  const [syncing, setSyncing] = useState(false);

  useEffect(() => {
    const onUp = () => setOnline(true);
    const onDown = () => setOnline(false);
    window.addEventListener('online', onUp);
    window.addEventListener('offline', onDown);
    return () => {
      window.removeEventListener('online', onUp);
      window.removeEventListener('offline', onDown);
    };
  }, []);

  useEffect(() => {
    api.get('/seller/settings').then((res) => setSettings(res.data)).catch(() => {});
    api
      .get('/seller/inventory/by-product')
      .then((res) => {
        const list = res.data || [];
        localStorage.setItem(CATALOG_CACHE_KEY, JSON.stringify(list));
        setQuickItems(list.filter((p) => p.trackingMode === 'BULK_BARCODE' && p.availableQuantity > 0).slice(0, 8));
      })
      .catch(() => {
        try {
          const cached = JSON.parse(localStorage.getItem(CATALOG_CACHE_KEY) || '[]');
          setQuickItems(cached.filter((p) => p.trackingMode === 'BULK_BARCODE' && p.availableQuantity > 0).slice(0, 8));
        } catch {
          // Ignore cache errors
        }
      });
  }, []);

  const addBulkToCart = useCallback((data) => {
    let added = true;
    setCart((prev) => {
      const existing = prev.find((i) => i.trackingMode === 'BULK_BARCODE' && i.productId === data.productId);
      if (existing) {
        if (existing.quantity >= data.availableQuantity) {
          added = false;
          setScanFeedback({ type: 'warning', text: `Only ${data.availableQuantity} in stock: ${data.productName}` });
          toast.warning(`Only ${data.availableQuantity} in stock.`);
          return prev;
        }
        return prev.map((i) => (i === existing ? { ...i, quantity: i.quantity + 1 } : i));
      }
      return [...prev, { ...data, quantity: 1 }];
    });
    if (added) {
      setScanFeedback({ type: 'success', text: `Added ${data.brandName} ${data.productName} (${formatINR(data.mrpPrice)})` });
      toast.success(`Added ${data.brandName} ${data.productName}`);
    }
  }, [toast]);

  const lookupAndAdd = async (rawCode) => {
    const code = rawCode.trim();
    if (!code) return;
    setLookupError('');
    setCompletedSale(null);

    if (cart.some((b) => b.trackingMode === 'QR_UNIT' && b.qrCode === code)) {
      const msg = 'This bottle is already in your billing cart.';
      setLookupError(msg);
      setScanFeedback({ type: 'warning', text: msg });
      toast.warning(msg);
      return;
    }

    // Offline fallback using cached barcode catalog
    if (!online) {
      try {
        const cached = JSON.parse(localStorage.getItem(CATALOG_CACHE_KEY) || '[]');
        const match = cached.find((p) => p.trackingMode === 'BULK_BARCODE' && p.eanBarcode === code);
        if (match) {
          addBulkToCart({
            trackingMode: 'BULK_BARCODE', productId: match.id, eanBarcode: match.eanBarcode,
            brandName: match.brandName, productName: match.name, volumeMl: match.volumeMl,
            mrpPrice: match.mrpPrice, availableQuantity: match.availableQuantity,
          });
          setCodeInput('');
          return;
        }
      } catch {
        // Fall through
      }
      const msg = 'Offline: only cached barcode items can be added until internet returns.';
      setLookupError(msg);
      setScanFeedback({ type: 'warning', text: msg });
      return;
    }

    setLookingUp(true);
    try {
      const res = await api.get('/seller/lookup', { params: { code } });
      const data = res.data;
      if (data.trackingMode === 'BULK_BARCODE') {
        addBulkToCart(data);
      } else {
        setCart((prev) => [...prev, { ...data, quantity: 1 }]);
        setScanFeedback({ type: 'success', text: `Added ${data.brandName} ${data.productName} (${formatINR(data.mrpPrice)})` });
        toast.success(`Added ${data.brandName} ${data.productName}`);
      }
      setCodeInput('');
    } catch (err) {
      const msg = getErrorMessage(err, 'Invalid or unavailable QR code / barcode.');
      setLookupError(msg);
      setScanFeedback({ type: 'error', text: msg });
      toast.error(msg);
    } finally {
      setLookingUp(false);
    }
  };

  const syncOfflineQueue = useCallback(async () => {
    const queue = loadQueue();
    if (queue.length === 0 || !online) return;
    setSyncing(true);
    const remaining = [];
    let syncedCount = 0;
    for (const qItem of queue) {
      try {
        await api.post('/seller/sales', qItem.payload);
        syncedCount++;
      } catch (err) {
        remaining.push({ ...qItem, syncError: getErrorMessage(err, 'Could not sync bill.') });
      }
    }
    saveQueue(remaining);
    setOfflineQueue(remaining);
    setSyncing(false);
    if (syncedCount > 0) toast.success(`Synced ${syncedCount} offline bill(s).`);
    if (remaining.length > 0) toast.warning(`${remaining.length} bill(s) need attention.`);
  }, [online, toast]);

  useEffect(() => {
    if (online && offlineQueue.length > 0) {
      syncOfflineQueue();
    }
  }, [online, offlineQueue.length, syncOfflineQueue]);

  const totalUnits = cart.reduce((sum, item) => sum + (item.quantity || 1), 0);
  const totalMrp = Math.round(cart.reduce((sum, item) => sum + Number(item.mrpPrice || 0) * (item.quantity || 1), 0) * 100) / 100;
  const taxRate = Number(settings?.taxRatePercent || 0);
  const baseValue = taxRate > 0 ? totalMrp / (1 + taxRate / 100) : totalMrp;
  const includedTax = totalMrp - baseValue;

  const splitTotal = Math.round((Number(splitCash || 0) + Number(splitUpi || 0) + Number(splitCard || 0)) * 100) / 100;
  const splitRemaining = Math.round((totalMrp - splitTotal) * 100) / 100;

  const updateBulkQty = (productId, delta) => {
    setCart((prev) =>
      prev.map((item) => {
        if (item.trackingMode !== 'BULK_BARCODE' || item.productId !== productId) return item;
        const next = Math.max(1, Math.min(item.availableQuantity, item.quantity + delta));
        return { ...item, quantity: next };
      })
    );
  };

  const removeItem = (itemKey) => {
    setCart((prev) =>
      prev.filter((item) => (item.trackingMode === 'QR_UNIT' ? `qr:${item.qrCode}` : `bulk:${item.productId}`) !== itemKey)
    );
  };

  const completeSale = async () => {
    if (cart.length === 0) return;
    if (paymentMethod === 'SPLIT' && Math.abs(splitRemaining) >= 0.01) {
      toast.error(`Split amounts must add up exactly to ${formatINR(totalMrp)}.`);
      return;
    }

    const payload = {
      qrCodes: cart.filter((b) => b.trackingMode === 'QR_UNIT').map((b) => b.qrCode),
      bulkItems: cart
        .filter((b) => b.trackingMode === 'BULK_BARCODE')
        .map((b) => ({ productId: b.productId, quantity: b.quantity })),
      paymentMethod,
      customerPhone: customerPhone.trim() || null,
      cashAmount: paymentMethod === 'SPLIT' ? Number(splitCash || 0) : null,
      upiAmount: paymentMethod === 'SPLIT' ? Number(splitUpi || 0) : null,
      cardAmount: paymentMethod === 'SPLIT' ? Number(splitCard || 0) : null,
    };

    const cashDue = paymentMethod === 'CASH' ? totalMrp : paymentMethod === 'SPLIT' ? Number(splitCash || 0) : 0;
    const change = cashDue > 0 && Number(cashReceived) >= cashDue ? Number(cashReceived) - cashDue : null;

    if (!online) {
      const queued = {
        localId: `OFF-${Date.now()}`,
        createdAt: new Date().toISOString(),
        totalMrpAmount: totalMrp,
        totalBottles: totalUnits,
        paymentMethod,
        payload,
      };
      const next = [...loadQueue(), queued];
      saveQueue(next);
      setOfflineQueue(next);
      setCart([]);
      setCashReceived('');
      setSplitCash(''); setSplitUpi(''); setSplitCard('');
      setCustomerPhone('');
      toast.warning(`Offline: bill ${queued.localId} queued to sync automatically when internet returns.`);
      return;
    }

    setCheckingOut(true);
    setLookupError('');
    try {
      const res = await api.post('/seller/sales', payload);
      setCompletedSale(res.data);
      setLastChange(change);
      setCart([]);
      setCashReceived('');
      setSplitCash(''); setSplitUpi(''); setSplitCard('');
      setCustomerPhone('');
      toast.success(`Invoice ${res.data.invoiceNumber} completed!`);
    } catch (err) {
      const msg = getErrorMessage(err, 'Checkout failed. No stock was deducted.');
      setLookupError(msg);
      toast.error(msg);
    } finally {
      setCheckingOut(false);
    }
  };

  const openReceipt = async (saleId, invoiceNumber, format = 'a5') => {
    try {
      await downloadAuthorizedFile(`/seller/sales/${saleId}/receipt?format=${format}`, `${invoiceNumber}-${format}.pdf`, true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Scan &amp; Bill</h2>
          <p>Tap fast-moving beers or scan bottle QR / company barcodes. Exact printed MRP.</p>
        </div>
      </div>

      {(!online || offlineQueue.length > 0) && (
        <div className={`notice ${online ? 'notice-warning' : 'notice-error'}`} style={{ marginBottom: 14, justifyContent: 'space-between', flexWrap: 'wrap' }}>
          <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <CloudOff size={15} />
            {!online
              ? 'You are offline — cached barcode items can still be billed and saved in the offline queue.'
              : `${offlineQueue.length} offline bill(s) waiting to sync.`}
          </span>
          {online && offlineQueue.length > 0 && (
            <button type="button" className="btn btn-secondary btn-sm" onClick={syncOfflineQueue} disabled={syncing}>
              <RefreshCw size={13} /> {syncing ? 'Syncing...' : 'Sync Now'}
            </button>
          )}
        </div>
      )}

      <div className="grid-pos">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {quickItems.length > 0 && (
            <div className="card">
              <h3 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 10 }}>
                <Zap size={15} color="#0f766e" /> Quick Tap — Fast Movers
              </h3>
              <div className="quick-tap-grid">
                {quickItems.map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    className="quick-tap-btn"
                    onClick={() => addBulkToCart({
                      trackingMode: 'BULK_BARCODE', productId: p.id, eanBarcode: p.eanBarcode,
                      brandName: p.brandName, productName: p.name, volumeMl: p.volumeMl,
                      mrpPrice: p.mrpPrice, availableQuantity: p.availableQuantity,
                    })}
                  >
                    <strong>{p.brandName} {p.name}</strong>
                    <span>{p.volumeMl}ml · {formatINR(p.mrpPrice)} · ({p.availableQuantity} left)</span>
                  </button>
                ))}
              </div>
            </div>
          )}

          <div className="card">
            <h3 className="card-title" style={{ marginBottom: 12 }}>Scan Bottle QR or Company Barcode</h3>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 12 }}>
              <button type="button" className="btn btn-primary" onClick={() => { setScanFeedback(null); setScannerOpen(true); }}>
                <Camera size={16} /> Open Continuous Scanner
              </button>
            </div>
            <form onSubmit={(e) => { e.preventDefault(); lookupAndAdd(codeInput); }} style={{ display: 'flex', gap: 8 }}>
              <input
                type="text"
                className="input mono"
                placeholder="Type QR code or beer barcode..."
                value={codeInput}
                onChange={(e) => setCodeInput(e.target.value)}
                autoFocus
              />
              <button type="submit" className="btn btn-secondary" disabled={lookingUp || !codeInput.trim()}>
                {lookingUp ? 'Checking...' : 'Add'}
              </button>
            </form>

            {lookupError && <div className="notice notice-error" style={{ marginTop: 12 }}>{lookupError}</div>}
          </div>

          {completedSale && (
            <div className="card sale-done">
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--success)', fontWeight: 700, marginBottom: 8 }}>
                <SaleBurst /> Sale Completed — {completedSale.invoiceNumber}
              </div>
              <div style={{ fontSize: 13.5, color: 'var(--text-secondary)', marginBottom: 12 }}>
                {completedSale.totalBottles} unit(s) billed · Total:{' '}
                <strong style={{ color: 'var(--text-primary)' }} className="tabular">{formatINR(completedSale.totalMrpAmount)}</strong>{' '}
                ({completedSale.paymentMethod === 'SPLIT'
                  ? `Cash ${formatINR(completedSale.cashAmount)} · UPI ${formatINR(completedSale.upiAmount)} · Card ${formatINR(completedSale.cardAmount)}`
                  : completedSale.paymentMethod})
              </div>
              {lastChange !== null && lastChange > 0 && (
                <div className="change-line">Return to customer: <strong className="tabular">{formatINR(lastChange)}</strong></div>
              )}
              <div className="btn-group">
                <button type="button" className="btn btn-primary btn-sm" onClick={() => openReceipt(completedSale.id, completedSale.invoiceNumber, '80mm')}>
                  <Printer size={14} /> 80mm Thermal
                </button>
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => openReceipt(completedSale.id, completedSale.invoiceNumber, '58mm')}>
                  58mm Thermal
                </button>
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => openReceipt(completedSale.id, completedSale.invoiceNumber, 'a5')}>
                  A5 PDF
                </button>
                <a className="btn btn-secondary btn-sm" href={buildWhatsAppBillUrl(shopName, completedSale)} target="_blank" rel="noreferrer">
                  <MessageCircle size={14} /> WhatsApp
                </a>
              </div>
            </div>
          )}
        </div>

        <div className="card-tight">
          <div style={{ padding: '16px 18px', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <h3 className="card-title">Billing Cart ({totalUnits})</h3>
            {cart.length > 0 && (
              <button type="button" className="btn btn-ghost btn-sm" onClick={() => { setCart([]); setCashReceived(''); }}>
                Clear Cart
              </button>
            )}
          </div>

          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr><th>Item</th><th className="right">Qty</th><th className="right">MRP</th><th className="right" style={{ width: 42 }} /></tr>
              </thead>
              <tbody>
                {cart.length === 0 ? (
                  <tr><td colSpan={4} className="table-empty">Cart is empty. Tap a quick item or scan a bottle.</td></tr>
                ) : (
                  cart.map((b) => {
                    const key = b.trackingMode === 'QR_UNIT' ? `qr:${b.qrCode}` : `bulk:${b.productId}`;
                    const qty = b.quantity || 1;
                    return (
                      <tr key={key} className="row-new">
                        <td>
                          <div style={{ fontWeight: 600 }}>{b.brandName} — {b.productName}</div>
                          <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                            {b.volumeMl} ml · {b.trackingMode === 'QR_UNIT' ? <span className="mono">{b.qrCode}</span> : <span>Barcode</span>}
                          </div>
                        </td>
                        <td className="right">
                          {b.trackingMode === 'BULK_BARCODE' ? (
                            <div style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                              <button type="button" className="btn btn-secondary btn-sm" style={{ padding: '2px 6px' }} onClick={() => updateBulkQty(b.productId, -1)}><Minus size={12} /></button>
                              <span className="tabular" style={{ minWidth: 20, textAlign: 'center', fontWeight: 700 }}>{qty}</span>
                              <button type="button" className="btn btn-secondary btn-sm" style={{ padding: '2px 6px' }} onClick={() => updateBulkQty(b.productId, 1)}><Plus size={12} /></button>
                            </div>
                          ) : <span className="tabular">1</span>}
                        </td>
                        <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(Number(b.mrpPrice) * qty)}</td>
                        <td className="right">
                          <button type="button" className="btn-ghost" onClick={() => removeItem(key)} aria-label="Remove item">
                            <Trash2 size={15} color="#a62c2b" />
                          </button>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>

          <div style={{ padding: '16px 18px', borderTop: '1px solid var(--border)', background: 'var(--bg-subtle)' }}>
            {taxRate > 0 ? (
              <>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
                  <span style={{ color: 'var(--text-secondary)' }}>Taxable Base</span>
                  <span className="tabular">{formatINR(baseValue)}</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 8 }}>
                  <span style={{ color: 'var(--text-secondary)' }}>Included Tax ({taxRate}%)</span>
                  <span className="tabular">{formatINR(includedTax)}</span>
                </div>
              </>
            ) : (
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12.5, marginBottom: 8, color: 'var(--text-muted)' }}>
                <span>Taxes</span><span>All taxes included in MRP</span>
              </div>
            )}
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 18, fontWeight: 700, paddingTop: 8, borderTop: '1px solid var(--border)', marginBottom: 12 }}>
              <span>Payable (MRP)</span>
              <span className="tabular" style={{ color: 'var(--accent)' }}>{formatINR(totalMrp)}</span>
            </div>

            <div className="field" style={{ marginBottom: 10 }}>
              <label>Customer WhatsApp No. (optional)</label>
              <input type="tel" className="input" placeholder="10-digit mobile number" value={customerPhone} onChange={(e) => setCustomerPhone(e.target.value)} />
            </div>

            <div className="field" style={{ marginBottom: 12 }}>
              <label>Payment Method</label>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 6 }}>
                {['CASH', 'UPI', 'CARD', 'SPLIT'].map((m) => (
                  <button
                    key={m}
                    type="button"
                    className={`btn btn-sm ${paymentMethod === m ? 'btn-primary' : 'btn-secondary'}`}
                    style={{ padding: '6px 4px' }}
                    onClick={() => {
                      setPaymentMethod(m);
                      if (m === 'SPLIT' && !splitCash && !splitUpi && !splitCard) {
                        setSplitCash(String(Math.floor(totalMrp / 2)));
                        setSplitUpi(String(Math.round((totalMrp - Math.floor(totalMrp / 2)) * 100) / 100));
                      }
                    }}
                  >
                    {m}
                  </button>
                ))}
              </div>
            </div>

            {paymentMethod === 'SPLIT' && (
              <div style={{ background: '#fff', border: '1px dashed var(--border-strong)', borderRadius: 'var(--radius-sm)', padding: 10, marginBottom: 12 }}>
                <div className="form-grid-3" style={{ gap: 8 }}>
                  <div className="field"><label>Cash (₹)</label><input type="number" step="0.01" min="0" className="input" value={splitCash} onChange={(e) => setSplitCash(e.target.value)} /></div>
                  <div className="field"><label>UPI (₹)</label><input type="number" step="0.01" min="0" className="input" value={splitUpi} onChange={(e) => setSplitUpi(e.target.value)} /></div>
                  <div className="field"><label>Card (₹)</label><input type="number" step="0.01" min="0" className="input" value={splitCard} onChange={(e) => setSplitCard(e.target.value)} /></div>
                </div>
                <div style={{ fontSize: 12.5, marginTop: 6, fontWeight: 600, color: Math.abs(splitRemaining) < 0.01 ? 'var(--success)' : 'var(--danger)' }}>
                  {Math.abs(splitRemaining) < 0.01 ? 'Balanced! Ready to bill.' : `Remaining to match MRP: ${formatINR(splitRemaining)}`}
                </div>
              </div>
            )}

            {paymentMethod === 'CASH' && cart.length > 0 && (
              <CashChange total={totalMrp} value={cashReceived} onChange={setCashReceived} />
            )}

            <button
              type="button"
              className="btn btn-primary"
              style={{ width: '100%', padding: '11px 14px' }}
              disabled={cart.length === 0 || checkingOut || (paymentMethod === 'SPLIT' && Math.abs(splitRemaining) >= 0.01)}
              onClick={completeSale}
            >
              {checkingOut ? 'Completing Sale...' : !online ? 'Save Bill Offline (Auto-Sync Later)' : 'Complete Sale & Generate Bill'}
            </button>
          </div>
        </div>
      </div>

      <QrScannerModal
        open={scannerOpen}
        title="Scan Bottles to Bill"
        continuous={true}
        scannedCount={totalUnits}
        scannedSummary={totalMrp > 0 ? `Cart Total: ${formatINR(totalMrp)}` : ''}
        scannedItems={cart.map((b) => ({
          key: b.trackingMode === 'QR_UNIT' ? `qr:${b.qrCode}` : `bulk:${b.productId}`,
          label: `${b.brandName} ${b.productName}${b.quantity > 1 ? ` ×${b.quantity}` : ''} — ${formatINR(Number(b.mrpPrice) * (b.quantity || 1))}`,
        }))}
        onRemoveItem={removeItem}
        lastFeedback={scanFeedback}
        onScan={(code) => lookupAndAdd(code)}
        onClose={() => setScannerOpen(false)}
      />
    </div>
  );
}
