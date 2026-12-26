import { useCallback, useEffect, useState } from 'react';
import { Download, Eye, FileSpreadsheet, Printer, X } from 'lucide-react';
import api, { downloadAuthorizedFile, getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatDateTime, formatINR } from '../../utils/format';

export default function AdminReportsPage() {
  const toast = useToast();
  const [tab, setTab] = useState('transactions');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [loading, setLoading] = useState(true);

  const [sales, setSales] = useState([]);
  const [byBrand, setByBrand] = useState([]);
  const [byProduct, setByProduct] = useState([]);
  const [bySeller, setBySeller] = useState([]);
  const [detail, setDetail] = useState(null);

  const loadReports = useCallback(() => {
    setLoading(true);
    const params = { from: from || undefined, to: to || undefined };
    Promise.all([
      api.get('/admin/sales', { params }),
      api.get('/admin/reports/by-brand', { params }),
      api.get('/admin/reports/by-product', { params }),
      api.get('/admin/reports/by-seller', { params }),
    ])
      .then(([sRes, bRes, pRes, selRes]) => {
        setSales(sRes.data);
        setByBrand(bRes.data);
        setByProduct(pRes.data);
        setBySeller(selRes.data);
      })
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [from, to, toast]);

  useEffect(() => {
    loadReports();
  }, [loadReports]);

  const totalRevenue = sales.reduce((sum, s) => sum + Number(s.totalMrpAmount || 0), 0);
  const totalBottles = sales.reduce((sum, s) => sum + Number(s.totalBottles || 0), 0);

  const openDetail = async (saleId) => {
    try {
      const res = await api.get(`/admin/sales/${saleId}`);
      setDetail(res.data);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleExport = async (type) => {
    const qs = new URLSearchParams();
    if (from) qs.set('from', from);
    if (to) qs.set('to', to);
    const query = qs.toString() ? `?${qs.toString()}` : '';
    try {
      if (type === 'pdf') {
        await downloadAuthorizedFile(`/admin/reports/export/pdf${query}`, 'sales-report.pdf');
      } else {
        await downloadAuthorizedFile(`/admin/reports/export/excel${query}`, 'sales-report.xlsx');
      }
      toast.success(`Exported ${type.toUpperCase()} report.`);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const openReceipt = async (saleId, invoiceNumber) => {
    try {
      await downloadAuthorizedFile(`/admin/sales/${saleId}/receipt`, `${invoiceNumber}.pdf`, true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Sales &amp; Reports</h2>
          <p>Filter by date range, inspect invoices, and export full PDF or Excel reports.</p>
        </div>
        <div className="btn-group">
          <button type="button" className="btn btn-secondary" onClick={() => handleExport('pdf')}>
            <Download size={15} /> Export PDF
          </button>
          <button type="button" className="btn btn-primary" onClick={() => handleExport('excel')}>
            <FileSpreadsheet size={15} /> Export Excel
          </button>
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
        {(from || to) && (
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            style={{ alignSelf: 'flex-end', height: 36 }}
            onClick={() => {
              setFrom('');
              setTo('');
            }}
          >
            Clear Dates
          </button>
        )}
      </div>

      <div className="kpi-grid" style={{ gridTemplateColumns: 'repeat(3, minmax(180px, 1fr))' }}>
        <div className="kpi-card">
          <div className="kpi-label">Invoices in Range</div>
          <div className="kpi-value">{sales.length}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Total Bottles Sold</div>
          <div className="kpi-value">{totalBottles}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Total Revenue (MRP)</div>
          <div className="kpi-value">{formatINR(totalRevenue)}</div>
        </div>
      </div>

      <div className="tabs">
        <button type="button" className={`tab-btn ${tab === 'transactions' ? 'active' : ''}`} onClick={() => setTab('transactions')}>
          Transactions
        </button>
        <button type="button" className={`tab-btn ${tab === 'brand' ? 'active' : ''}`} onClick={() => setTab('brand')}>
          Brand-wise
        </button>
        <button type="button" className={`tab-btn ${tab === 'product' ? 'active' : ''}`} onClick={() => setTab('product')}>
          Product-wise
        </button>
        <button type="button" className={`tab-btn ${tab === 'seller' ? 'active' : ''}`} onClick={() => setTab('seller')}>
          Seller-wise
        </button>
      </div>

      <div className="card-tight">
        {loading ? (
          <LoadingSpinner />
        ) : tab === 'transactions' ? (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Invoice No</th>
                  <th>Date &amp; Time</th>
                  <th>Seller</th>
                  <th className="right">Bottles</th>
                  <th>Payment</th>
                  <th className="right">Total MRP</th>
                  <th className="right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {sales.length === 0 ? (
                  <tr><td colSpan={7} className="table-empty">No sales recorded for this period.</td></tr>
                ) : (
                  sales.map((s) => (
                    <tr key={s.id}>
                      <td className="mono" style={{ fontWeight: 600 }}>{s.invoiceNumber}</td>
                      <td style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{formatDateTime(s.createdAt)}</td>
                      <td>{s.sellerName}</td>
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
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>{tab === 'brand' ? 'Brand' : tab === 'product' ? 'Product' : 'Seller'}</th>
                  {tab === 'seller' && <th className="right">Invoices</th>}
                  <th className="right">Bottles Sold</th>
                  <th className="right">Revenue (MRP)</th>
                </tr>
              </thead>
              <tbody>
                {(tab === 'brand' ? byBrand : tab === 'product' ? byProduct : bySeller).length === 0 ? (
                  <tr><td colSpan={4} className="table-empty">No sales data for this period.</td></tr>
                ) : (
                  (tab === 'brand' ? byBrand : tab === 'product' ? byProduct : bySeller).map((r) => (
                    <tr key={r.id}>
                      <td>
                        <div style={{ fontWeight: 600 }}>{r.label}</div>
                        {r.secondaryLabel && (
                          <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{r.secondaryLabel}</div>
                        )}
                      </td>
                      {tab === 'seller' && <td className="right tabular">{r.transactionsCount}</td>}
                      <td className="right tabular">{r.quantitySold}</td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(r.totalRevenue)}</td>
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
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, marginBottom: 16, fontSize: 13 }}>
                <div><strong>Seller:</strong> {detail.sellerName}</div>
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
              <div style={{ marginTop: 14, textAlign: 'right', fontSize: 13.5, lineHeight: 1.8 }}>
                {Number(detail.taxRatePercent) > 0 && (
                  <>
                    <div>Base Value: <strong className="tabular">{formatINR(detail.subtotalBase)}</strong></div>
                    <div>Included Tax ({detail.taxRatePercent}%): <strong className="tabular">{formatINR(detail.taxAmount)}</strong></div>
                  </>
                )}
                <div style={{ fontSize: 16, color: 'var(--accent)' }}>
                  Total Paid (MRP): <strong className="tabular">{formatINR(detail.totalMrpAmount)}</strong>
                </div>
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
