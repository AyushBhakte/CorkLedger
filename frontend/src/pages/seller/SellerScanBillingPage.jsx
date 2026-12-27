import { useEffect, useState } from 'react';
import { Camera, Printer, Trash2 } from 'lucide-react';
import api, { downloadAuthorizedFile, getErrorMessage } from '../../api/client';
import { CountUp, SaleBurst } from '../../components/motion';
import CashChange from '../../components/CashChange';
import QrScannerModal from '../../components/QrScannerModal';
import { useToast } from '../../context/ToastContext';
import { formatINR } from '../../utils/format';

export default function SellerScanBillingPage() {
  const toast = useToast();
  const [settings, setSettings] = useState({ taxRatePercent: 0 });
  const [qrInput, setQrInput] = useState('');
  const [lookupError, setLookupError] = useState('');
  const [lookingUp, setLookingUp] = useState(false);
  const [scannerOpen, setScannerOpen] = useState(false);

  const [cart, setCart] = useState([]);
  const [paymentMethod, setPaymentMethod] = useState('CASH');
  const [checkingOut, setCheckingOut] = useState(false);
  const [completedSale, setCompletedSale] = useState(null);
  const [cashReceived, setCashReceived] = useState('');
  const [lastChange, setLastChange] = useState(null);

  useEffect(() => {
    api.get('/seller/settings').then((res) => setSettings(res.data)).catch(() => {});
  }, []);

  const lookupAndAdd = async (rawCode) => {
    const code = rawCode.trim();
    if (!code) return;
    setLookupError('');
    setCompletedSale(null);

    if (cart.some((b) => b.qrCode === code)) {
      const msg = 'This bottle is already in your billing cart.';
      setLookupError(msg);
      toast.warning(msg);
      return;
    }

    setLookingUp(true);
    try {
      const res = await api.get('/seller/bottles/lookup', { params: { qr: code } });
      setCart((prev) => [...prev, res.data]);
      setQrInput('');
      toast.success(`Added ${res.data.brandName} ${res.data.productName}`);
    } catch (err) {
      const msg = getErrorMessage(err, 'Invalid or unavailable bottle QR code.');
      setLookupError(msg);
      toast.error(msg);
    } finally {
      setLookingUp(false);
    }
  };

  const handleManualSubmit = (e) => {
    e.preventDefault();
    lookupAndAdd(qrInput);
  };

  const removeItem = (qrCode) => {
    setCart((prev) => prev.filter((item) => item.qrCode !== qrCode));
  };

  const totalMrp = cart.reduce((sum, item) => sum + Number(item.mrpPrice || 0), 0);
  const taxRate = Number(settings?.taxRatePercent || 0);
  const baseValue = taxRate > 0 ? totalMrp / (1 + taxRate / 100) : totalMrp;
  const includedTax = totalMrp - baseValue;

  const completeSale = async () => {
    if (cart.length === 0) return;
    const change = paymentMethod === 'CASH' && Number(cashReceived) >= totalMrp ? Number(cashReceived) - totalMrp : null;
    setCheckingOut(true);
    setLookupError('');
    try {
      const res = await api.post('/seller/sales', {
        qrCodes: cart.map((b) => b.qrCode),
        paymentMethod,
      });
      setCompletedSale(res.data);
      setLastChange(change);
      setCart([]);
      setCashReceived('');
      toast.success(`Invoice ${res.data.invoiceNumber} completed!`);
    } catch (err) {
      const msg = getErrorMessage(err, 'Checkout failed. No stock was deducted.');
      setLookupError(msg);
      toast.error(msg);
    } finally {
      setCheckingOut(false);
    }
  };

  const openReceipt = async (saleId, invoiceNumber) => {
    try {
      await downloadAuthorizedFile(`/seller/sales/${saleId}/receipt`, `${invoiceNumber}.pdf`, true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Scan &amp; Bill</h2>
          <p>Scan physical bottle QR codes to build a bill. Customer always pays the exact printed MRP.</p>
        </div>
      </div>

      <div className="grid-pos">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <div className="card">
            <h3 className="card-title" style={{ marginBottom: 12 }}>Scan or Enter Bottle QR</h3>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 12 }}>
              <button type="button" className="btn btn-primary" onClick={() => setScannerOpen(true)}>
                <Camera size={16} /> Open Camera Scanner
              </button>
            </div>
            <form onSubmit={handleManualSubmit} style={{ display: 'flex', gap: 8 }}>
              <input
                type="text"
                className="input mono"
                placeholder="Type or use USB barcode/QR scanner..."
                value={qrInput}
                onChange={(e) => setQrInput(e.target.value)}
                autoFocus
              />
              <button type="submit" className="btn btn-secondary" disabled={lookingUp || !qrInput.trim()}>
                {lookingUp ? 'Checking...' : 'Add'}
              </button>
            </form>

            {lookupError && (
              <div className="notice notice-error" style={{ marginTop: 12 }}>
                {lookupError}
              </div>
            )}
          </div>

          {completedSale && (
            <div className="card sale-done">
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--success)', fontWeight: 700, marginBottom: 8 }}>
                <SaleBurst /> Sale Completed — {completedSale.invoiceNumber}
              </div>
              <div style={{ fontSize: 13.5, color: 'var(--text-secondary)', marginBottom: 12 }}>
                {completedSale.totalBottles} bottle(s) marked SOLD · Total Paid:{' '}
                <strong style={{ color: 'var(--text-primary)' }} className="tabular">
                  {formatINR(completedSale.totalMrpAmount)}
                </strong>{' '}
                ({completedSale.paymentMethod})
              </div>
              {lastChange !== null && lastChange > 0 && (
                <div className="change-line">
                  Return to customer: <strong className="tabular">{formatINR(lastChange)}</strong>
                </div>
              )}
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => openReceipt(completedSale.id, completedSale.invoiceNumber)}
              >
                <Printer size={15} /> Print / Download PDF Receipt
              </button>
            </div>
          )}
        </div>

        <div className="card-tight">
          <div style={{ padding: '16px 18px', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <h3 className="card-title">Billing Cart ({cart.length})</h3>
            {cart.length > 0 && (
              <button type="button" className="btn btn-ghost btn-sm" onClick={() => {
                setCart([]);
                setCashReceived('');
              }}>
                Clear Cart
              </button>
            )}
          </div>

          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Bottle</th>
                  <th className="right">MRP</th>
                  <th className="right" style={{ width: 44 }} />
                </tr>
              </thead>
              <tbody>
                {cart.length === 0 ? (
                  <tr>
                    <td colSpan={3} className="table-empty">
                      Cart is empty. Scan a bottle QR code to add it.
                    </td>
                  </tr>
                ) : (
                  cart.map((b) => (
                    <tr key={b.qrCode} className="row-new">
                      <td>
                        <div style={{ fontWeight: 600 }}>{b.brandName} — {b.productName}</div>
                        <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                          {b.volumeMl} ml · <span className="mono">{b.qrCode}</span>
                        </div>
                      </td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(b.mrpPrice)}</td>
                      <td className="right">
                        <button
                          type="button"
                          className="btn-ghost"
                          onClick={() => removeItem(b.qrCode)}
                          aria-label="Remove item"
                        >
                          <Trash2 size={15} color="#a62c2b" />
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <div style={{ padding: '16px 18px', borderTop: '1px solid var(--border)', background: 'var(--bg-subtle)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 6 }}>
              <span style={{ color: 'var(--text-secondary)' }}>Total Bottles</span>
              <span className="tabular" style={{ fontWeight: 600 }}>{cart.length}</span>
            </div>
            {taxRate > 0 ? (
              <>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
                  <span style={{ color: 'var(--text-secondary)' }}>Taxable Base (back-calc)</span>
                  <span className="tabular">{formatINR(baseValue)}</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 8 }}>
                  <span style={{ color: 'var(--text-secondary)' }}>Included Tax ({taxRate}%)</span>
                  <span className="tabular">{formatINR(includedTax)}</span>
                </div>
              </>
            ) : (
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12.5, marginBottom: 8, color: 'var(--text-muted)' }}>
                <span>Taxes</span>
                <span>All taxes included in MRP</span>
              </div>
            )}
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 18, fontWeight: 700, paddingTop: 8, borderTop: '1px solid var(--border)', marginBottom: 14 }}>
              <span>Payable (MRP)</span>
              <span className="tabular" style={{ color: 'var(--accent)' }}>
                <CountUp value={totalMrp} format={formatINR} duration={450} />
              </span>
            </div>

            <div className="field" style={{ marginBottom: 12 }}>
              <label>Payment Method</label>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 8 }}>
                {['CASH', 'UPI', 'CARD'].map((m) => (
                  <button
                    key={m}
                    type="button"
                    className={`btn btn-sm ${paymentMethod === m ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setPaymentMethod(m)}
                  >
                    {m}
                  </button>
                ))}
              </div>
            </div>

            {paymentMethod === 'CASH' && cart.length > 0 && (
              <CashChange total={totalMrp} value={cashReceived} onChange={setCashReceived} />
            )}

            <button
              type="button"
              className="btn btn-primary"
              style={{ width: '100%', padding: '11px 14px' }}
              disabled={cart.length === 0 || checkingOut}
              onClick={completeSale}
            >
              {checkingOut ? 'Completing Sale...' : 'Complete Sale & Generate Invoice'}
            </button>
          </div>
        </div>
      </div>

      <QrScannerModal
        open={scannerOpen}
        title="Scan Bottle QR to Add to Bill"
        onScan={(code) => {
          setScannerOpen(false);
          lookupAndAdd(code);
        }}
        onClose={() => setScannerOpen(false)}
      />
    </div>
  );
}
