import { useCallback, useEffect, useState } from 'react';
import { Eye, Printer, X } from 'lucide-react';
import api, { downloadAuthorizedFile, getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatDateTime, formatINR } from '../../utils/format';

export default function SellerSalesPage() {
  const toast = useToast();
  const [sales, setSales] = useState([]);
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState(null);

  const loadSales = useCallback(() => {
    setLoading(true);
    api
      .get('/seller/sales', { params: { from: from || undefined, to: to || undefined } })
      .then((res) => setSales(res.data))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [from, to, toast]);

  useEffect(() => {
    loadSales();
  }, [loadSales]);

  const openDetail = async (id) => {
    try {
      const res = await api.get(`/seller/sales/${id}`);
      setDetail(res.data);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const openReceipt = async (id, invoiceNo) => {
    try {
      await downloadAuthorizedFile(`/seller/sales/${id}/receipt`, `${invoiceNo}.pdf`, true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>My Sales History</h2>
          <p>Invoices generated under your account. Other sellers' records are restricted.</p>
        </div>
      </div>

      <div className="toolbar">
        <div className="field" style={{ width: 165 }}>
          <label>From Date</label>
          <input type="date" className="input" value={from} onChange={(e) => setFrom(e.target.value)} />
        </div>
        <div className="field" style={{ width: 165 }}>
          <label>To Date</label>
          <input type="date" className="input" value={to} onChange={(e) => setTo(e.target.value)} />
        </div>
      </div>

      <div className="card-tight">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Invoice No</th>
                  <th>Date &amp; Time</th>
                  <th className="right">Bottles</th>
                  <th>Payment</th>
                  <th className="right">Total MRP</th>
                  <th className="right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {sales.length === 0 ? (
                  <tr><td colSpan={6} className="table-empty">No sales found for this date range.</td></tr>
                ) : (
                  sales.map((s) => (
                    <tr key={s.id}>
                      <td className="mono" style={{ fontWeight: 600 }}>{s.invoiceNumber}</td>
                      <td style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{formatDateTime(s.createdAt)}</td>
                      <td className="right tabular">{s.totalBottles}</td>
                      <td><StatusBadge value={s.paymentMethod} /></td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(s.totalMrpAmount)}</td>
                      <td className="right">
                        <div className="btn-group" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openDetail(s.id)}>
                            <Eye size={13} /> View
                          </button>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openReceipt(s.id, s.invoiceNumber)}>
                            <Printer size={13} /> PDF
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {detail && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal modal-lg">
            <div className="modal-header">
              <h3>Invoice {detail.invoiceNumber}</h3>
              <button type="button" className="btn-ghost" onClick={() => setDetail(null)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, marginBottom: 14, fontSize: 13 }}>
                <div><strong>Date:</strong> {formatDateTime(detail.createdAt)}</div>
                <div><strong>Payment:</strong> <StatusBadge value={detail.paymentMethod} /></div>
              </div>
              <div className="table-wrap" style={{ border: '1px solid var(--border)', borderRadius: 6 }}>
                <table className="table">
                  <thead>
                    <tr>
                      <th>Product</th>
                      <th>QR Code</th>
                      <th className="right">Vol</th>
                      <th className="right">MRP</th>
                    </tr>
                  </thead>
                  <tbody>
                    {detail.items?.map((item) => (
                      <tr key={item.id}>
                        <td>{item.brandName} — {item.productName}</td>
                        <td className="mono">{item.qrCode}</td>
                        <td className="right tabular">{item.volumeMl} ml</td>
                        <td className="right tabular">{formatINR(item.unitMrp)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div style={{ marginTop: 14, textAlign: 'right', fontSize: 16, fontWeight: 700, color: 'var(--accent)' }}>
                Total Paid (MRP): <span className="tabular">{formatINR(detail.totalMrpAmount)}</span>
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn btn-secondary" onClick={() => setDetail(null)}>Close</button>
              <button type="button" className="btn btn-primary" onClick={() => openReceipt(detail.id, detail.invoiceNumber)}>
                <Printer size={15} /> Open Printable PDF
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
