import { useCallback, useEffect, useState } from 'react';
import { Download, Eye, FileSpreadsheet, MessageCircle, Printer, RotateCcw, X } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import api, { downloadAuthorizedFile, getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useShop } from '../../context/ShopContext';
import { useToast } from '../../context/ToastContext';
import { buildWhatsAppBillUrl, formatDateInput, formatDateTime, formatINR } from '../../utils/format';

export default function AdminReportsPage() {
  const toast = useToast();
  const { shopName } = useShop();
  const [tab, setTab] = useState('transactions');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [loading, setLoading] = useState(true);

  const [sales, setSales] = useState([]);
  const [byBrand, setByBrand] = useState([]);
  const [byProduct, setByProduct] = useState([]);
  const [bySeller, setBySeller] = useState([]);
  const [profitGroup, setProfitGroup] = useState('day');
  const [profit, setProfit] = useState(null);
  const [exciseDate, setExciseDate] = useState(formatDateInput(new Date()));
  const [exciseRows, setExciseRows] = useState([]);

  const [detail, setDetail] = useState(null);
  const [waPhone, setWaPhone] = useState('');
  const [cancelModal, setCancelModal] = useState(null); // { sale, item|null }
  const [cancelCondition, setCancelCondition] = useState('RESELLABLE');
  const [cancelNote, setCancelNote] = useState('');
  const [processingCancel, setProcessingCancel] = useState(false);

  const loadReports = useCallback(() => {
    setLoading(true);
    const params = { from: from || undefined, to: to || undefined };
    Promise.all([
      api.get('/admin/sales', { params }),
      api.get('/admin/reports/by-brand', { params }),
      api.get('/admin/reports/by-product', { params }),
      api.get('/admin/reports/by-seller', { params }),
      api.get('/admin/reports/profit', { params: { ...params, groupBy: profitGroup } }),
      api.get('/admin/reports/excise-register', { params: { date: exciseDate } }),
    ])
      .then(([sRes, bRes, pRes, selRes, prRes, exRes]) => {
        setSales(sRes.data);
        setByBrand(bRes.data);
        setByProduct(pRes.data);
        setBySeller(selRes.data);
        setProfit(prRes.data);
        setExciseRows(exRes.data);
      })
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [from, to, profitGroup, exciseDate, toast]);

  useEffect(() => {
    loadReports();
  }, [loadReports]);

  const totalRevenue = sales.reduce((sum, s) => sum + Number(s.netMrpAmount ?? s.totalMrpAmount ?? 0), 0);
  const totalBottles = profit?.totalUnits ?? sales
    .filter((s) => s.status !== 'CANCELLED')
    .reduce((sum, s) => sum + Number(s.totalBottles || 0), 0);

  const openDetail = async (saleId) => {
    try {
      const res = await api.get(`/admin/sales/${saleId}`);
      setDetail(res.data);
      setWaPhone(res.data.customerPhone || '');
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

  const openReceipt = async (saleId, invoiceNumber, format = 'a5') => {
    try {
      await downloadAuthorizedFile(`/admin/sales/${saleId}/receipt?format=${format}`, `${invoiceNumber}-${format}.pdf`, true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const submitOwnerCancelOrReturn = async (e) => {
    e.preventDefault();
    if (!cancelModal) return;
    setProcessingCancel(true);
    try {
      const payload = { conditionType: cancelCondition, note: cancelNote.trim() || 'Done by owner' };
      const res = cancelModal.item
        ? await api.post(`/admin/sales/${cancelModal.sale.id}/items/${cancelModal.item.id}/return`, payload)
        : await api.post(`/admin/sales/${cancelModal.sale.id}/cancel`, payload);
      toast.success(cancelModal.item ? 'Item returned and stock updated.' : 'Bill cancelled and stock restored.');
      setDetail(res.data);
      setCancelModal(null);
      setCancelNote('');
      loadReports();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setProcessingCancel(false);
    }
  };

  const downloadExciseCsv = () => {
    const headers = ['Brand', 'Product', 'Category', 'Size (ml)', 'Opening', 'Received', 'Sold', 'Returned', 'Damaged', 'Closing', 'Closing Liters'];
    const lines = [headers.join(',')];
    exciseRows.forEach((r) => {
      lines.push([
        `"${String(r.brandName).replace(/"/g, '""')}"`,
        `"${String(r.productName).replace(/"/g, '""')}"`,
        r.category, r.volumeMl, r.openingStock, r.receivedIn, r.sold, r.returned, r.damaged, r.closingStock, r.closingBulkLiters,
      ].join(','));
    });
    const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `excise-daily-register-draft-${exciseDate}.csv`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Sales &amp; Reports</h2>
          <p>Invoices, Profit (day/month/brand), Brand &amp; Staff summaries, and Draft Excise Register.</p>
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
        <div className="field" style={{ width: 160 }}>
          <label>From Date</label>
          <input type="date" className="input" value={from} onChange={(e) => setFrom(e.target.value)} />
        </div>
        <div className="field" style={{ width: 160 }}>
          <label>To Date</label>
          <input type="date" className="input" value={to} onChange={(e) => setTo(e.target.value)} />
        </div>
        {(from || to) && (
          <button type="button" className="btn btn-secondary btn-sm" style={{ alignSelf: 'flex-end', height: 36 }} onClick={() => { setFrom(''); setTo(''); }}>
            Clear Dates
          </button>
        )}
      </div>

      <div className="kpi-grid" style={{ marginBottom: 16 }}>
        <div className="kpi-card">
          <div className="kpi-label">Net Revenue</div>
          <div className="kpi-value">{formatINR(totalRevenue)}</div>
          <div className="kpi-sub">After cancellations &amp; returns</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Gross Profit</div>
          <div className="kpi-value" style={{ color: 'var(--accent)' }}>{formatINR(profit?.grossProfit ?? 0)}</div>
          <div className="kpi-sub">Margin: {profit?.marginPercent ?? 0}%</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Units Sold</div>
          <div className="kpi-value">{totalBottles}</div>
          <div className="kpi-sub">Active billed bottles/cans</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Total Cost</div>
          <div className="kpi-value">{formatINR(profit?.totalCost ?? 0)}</div>
          <div className="kpi-sub">Snapshot purchase price</div>
        </div>
      </div>

      <div className="tabs" style={{ flexWrap: 'wrap' }}>
        {[
          ['transactions', 'Invoices'],
          ['profit', 'Profit Report'],
          ['brand', 'By Brand'],
          ['product', 'By Product'],
          ['seller', 'By Staff'],
          ['excise', 'Excise Register (Draft)'],
        ].map(([k, label]) => (
          <button key={k} type="button" className={`tab-btn ${tab === k ? 'active' : ''}`} onClick={() => setTab(k)}>
            {label}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="card-tight"><LoadingSpinner /></div>
      ) : tab === 'transactions' ? (
        <div className="card-tight">
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>Invoice</th>
                  <th>Date</th>
                  <th>Staff</th>
                  <th className="right">Qty</th>
                  <th>Payment</th>
                  <th>Status</th>
                  <th className="right">Net MRP</th>
                  <th className="right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {sales.length === 0 ? (
                  <tr><td colSpan={8} className="table-empty">No sales in this date range.</td></tr>
                ) : (
                  sales.map((s) => (
                    <tr key={s.id}>
                      <td data-label="Invoice" className="mono" style={{ fontWeight: 600 }}>{s.invoiceNumber}</td>
                      <td data-label="Date" style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{formatDateTime(s.createdAt)}</td>
                      <td data-label="Staff">{s.sellerName}</td>
                      <td data-label="Qty" className="right tabular">{s.totalBottles}</td>
                      <td data-label="Payment"><StatusBadge value={s.paymentMethod} /></td>
                      <td data-label="Status"><StatusBadge value={s.status || 'COMPLETED'} /></td>
                      <td data-label="Net MRP" className="right tabular" style={{ fontWeight: 700, color: 'var(--accent)' }}>
                        {formatINR(s.netMrpAmount ?? s.totalMrpAmount)}
                      </td>
                      <td data-label="Actions" className="right">
                        <div className="btn-group" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openDetail(s.id)}><Eye size={13} /> View</button>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openReceipt(s.id, s.invoiceNumber)}><Printer size={13} /> PDF</button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'profit' ? (
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 14 }}>
            <h3 className="card-title">Profit Breakdown</h3>
            <div className="btn-group">
              {['day', 'month', 'brand'].map((g) => (
                <button key={g} type="button" className={`btn btn-sm ${profitGroup === g ? 'btn-primary' : 'btn-secondary'}`} onClick={() => setProfitGroup(g)}>
                  By {g.charAt(0).toUpperCase() + g.slice(1)}
                </button>
              ))}
            </div>
          </div>
          {profit?.rows?.length > 0 && (
            <div style={{ width: '100%', height: 240, marginBottom: 18 }}>
              <ResponsiveContainer>
                <BarChart data={profit.rows}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e4e9da" />
                  <XAxis dataKey="label" tick={{ fontSize: 11.5 }} />
                  <YAxis tick={{ fontSize: 11.5 }} />
                  <Tooltip formatter={(val) => formatINR(val)} />
                  <Bar dataKey="revenue" name="Revenue" fill="#9cc6bb" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="profit" name="Gross Profit" fill="#0f766e" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>{profitGroup === 'brand' ? 'Brand' : profitGroup === 'month' ? 'Month' : 'Date'}</th>
                  <th className="right">Units</th>
                  <th className="right">Revenue</th>
                  <th className="right">Cost</th>
                  <th className="right">Profit</th>
                  <th className="right">Margin %</th>
                </tr>
              </thead>
              <tbody>
                {!profit?.rows?.length ? (
                  <tr><td colSpan={6} className="table-empty">No sales data yet for profit calculation.</td></tr>
                ) : (
                  profit.rows.map((r) => (
                    <tr key={r.label}>
                      <td data-label="Period" style={{ fontWeight: 600 }}>{r.label}</td>
                      <td data-label="Units" className="right tabular">{r.units}</td>
                      <td data-label="Revenue" className="right tabular">{formatINR(r.revenue)}</td>
                      <td data-label="Cost" className="right tabular">{formatINR(r.cost)}</td>
                      <td data-label="Profit" className="right tabular" style={{ fontWeight: 700, color: Number(r.profit) >= 0 ? 'var(--success)' : 'var(--danger)' }}>
                        {formatINR(r.profit)}
                      </td>
                      <td data-label="Margin" className="right tabular">{r.marginPercent}%</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'excise' ? (
        <div className="card-tight">
          <div style={{ padding: 16, borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
            <div className="notice notice-warning" style={{ flex: 1, minWidth: 240 }}>
              <strong>Draft General Format:</strong> Please check your state’s official excise register format (e.g., FLR-3 / FLR-4) with a local wine shop before using this for government filing.
            </div>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <input type="date" className="input" style={{ width: 155 }} value={exciseDate} onChange={(e) => setExciseDate(e.target.value)} />
              <button type="button" className="btn btn-secondary btn-sm" onClick={downloadExciseCsv}>
                <Download size={14} /> CSV
              </button>
            </div>
          </div>
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>Brand &amp; Product</th>
                  <th className="right">Size</th>
                  <th className="right">Opening</th>
                  <th className="right">In</th>
                  <th className="right">Sold</th>
                  <th className="right">Returned</th>
                  <th className="right">Damaged</th>
                  <th className="right">Closing</th>
                  <th className="right">Liters</th>
                </tr>
              </thead>
              <tbody>
                {exciseRows.length === 0 ? (
                  <tr><td colSpan={9} className="table-empty">No products found.</td></tr>
                ) : (
                  exciseRows.map((r) => (
                    <tr key={r.productId}>
                      <td data-label="Product"><strong>{r.brandName}</strong> {r.productName}</td>
                      <td data-label="Size" className="right tabular">{r.volumeMl} ml</td>
                      <td data-label="Opening" className="right tabular">{r.openingStock}</td>
                      <td data-label="In" className="right tabular">{r.receivedIn}</td>
                      <td data-label="Sold" className="right tabular">{r.sold}</td>
                      <td data-label="Returned" className="right tabular">{r.returned}</td>
                      <td data-label="Damaged" className="right tabular">{r.damaged}</td>
                      <td data-label="Closing" className="right tabular" style={{ fontWeight: 700 }}>{r.closingStock}</td>
                      <td data-label="Liters" className="right tabular">{r.closingBulkLiters} L</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : (
        <div className="card-tight">
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>{tab === 'brand' ? 'Brand' : tab === 'product' ? 'Product' : 'Staff Member'}</th>
                  <th className="right">Units Sold</th>
                  {tab === 'seller' && <th className="right">Bills</th>}
                  <th className="right">Net Revenue</th>
                </tr>
              </thead>
              <tbody>
                {(tab === 'brand' ? byBrand : tab === 'product' ? byProduct : bySeller).length === 0 ? (
                  <tr><td colSpan={4} className="table-empty">No data in this date range.</td></tr>
                ) : (
                  (tab === 'brand' ? byBrand : tab === 'product' ? byProduct : bySeller).map((row) => (
                    <tr key={row.id}>
                      <td data-label="Name">
                        <strong>{row.label}</strong>
                        {row.secondaryLabel && <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{row.secondaryLabel}</div>}
                      </td>
                      <td data-label="Units" className="right tabular">{row.quantitySold}</td>
                      {tab === 'seller' && <td data-label="Bills" className="right tabular">{row.transactionsCount}</td>}
                      <td data-label="Revenue" className="right tabular" style={{ fontWeight: 700 }}>{formatINR(row.totalRevenue)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {detail && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal modal-lg">
            <div className="modal-header">
              <h3>Invoice {detail.invoiceNumber}</h3>
              <button type="button" className="btn-ghost" onClick={() => setDetail(null)}><X size={18} /></button>
            </div>
            <div className="modal-body">
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, marginBottom: 14, fontSize: 13 }}>
                <div><strong>Staff:</strong> {detail.sellerName} &nbsp;·&nbsp; <strong>Date:</strong> {formatDateTime(detail.createdAt)}</div>
                <div style={{ display: 'flex', gap: 6 }}>
                  <StatusBadge value={detail.paymentMethod} />
                  <StatusBadge value={detail.status || 'COMPLETED'} />
                </div>
              </div>
              <div className="table-wrap" style={{ border: '1px solid var(--border)', borderRadius: 6 }}>
                <table className="table table-cards">
                  <thead>
                    <tr>
                      <th>Product</th>
                      <th>Code</th>
                      <th className="right">Qty</th>
                      <th className="right">MRP</th>
                      <th className="right">Return</th>
                    </tr>
                  </thead>
                  <tbody>
                    {detail.items?.map((item) => (
                      <tr key={item.id}>
                        <td data-label="Product">{item.brandName} — {item.productName} ({item.volumeMl}ml)</td>
                        <td data-label="Code" className="mono">{item.qrCode || item.eanBarcode || '—'}</td>
                        <td data-label="Qty" className="right tabular">{item.quantity || 1}</td>
                        <td data-label="MRP" className="right tabular">{formatINR(item.lineMrp ?? item.unitMrp)}</td>
                        <td data-label="Return" className="right">
                          {item.itemStatus && item.itemStatus !== 'SOLD' ? (
                            <StatusBadge value={item.itemStatus} />
                          ) : detail.status !== 'CANCELLED' ? (
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() => {
                                setCancelModal({ sale: detail, item });
                                setCancelCondition('RESELLABLE');
                                setCancelNote('');
                              }}
                            >
                              <RotateCcw size={12} /> Return
                            </button>
                          ) : null}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div style={{ marginTop: 14, display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                  <input type="tel" className="input" style={{ width: 170 }} placeholder="Customer WhatsApp no." value={waPhone} onChange={(e) => setWaPhone(e.target.value)} />
                  <a className="btn btn-secondary btn-sm" href={buildWhatsAppBillUrl(shopName, detail, waPhone)} target="_blank" rel="noreferrer">
                    <MessageCircle size={14} /> WhatsApp
                  </a>
                </div>
                <div style={{ textAlign: 'right', fontSize: 16, fontWeight: 700, color: 'var(--accent)' }}>
                  Net MRP: <span className="tabular">{formatINR(detail.netMrpAmount ?? detail.totalMrpAmount)}</span>
                </div>
              </div>
            </div>
            <div className="modal-footer" style={{ flexWrap: 'wrap' }}>
              {detail.status !== 'CANCELLED' && (
                <button
                  type="button"
                  className="btn btn-danger btn-sm"
                  style={{ marginRight: 'auto' }}
                  onClick={() => {
                    setCancelModal({ sale: detail, item: null });
                    setCancelCondition('RESELLABLE');
                    setCancelNote('');
                  }}
                >
                  <RotateCcw size={13} /> Cancel Full Bill
                </button>
              )}
              <button type="button" className="btn btn-secondary" onClick={() => setDetail(null)}>Close</button>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => openReceipt(detail.id, detail.invoiceNumber, '58mm')}>
                58mm
              </button>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => openReceipt(detail.id, detail.invoiceNumber, '80mm')}>
                80mm Thermal
              </button>
              <button type="button" className="btn btn-primary btn-sm" onClick={() => openReceipt(detail.id, detail.invoiceNumber, 'a5')}>
                <Printer size={14} /> A5 PDF
              </button>
            </div>
          </div>
        </div>
      )}

      {cancelModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 440 }}>
            <div className="modal-header">
              <h3>{cancelModal.item ? 'Return Bottle / Item' : 'Cancel Entire Bill'}</h3>
              <button type="button" className="btn-ghost" onClick={() => setCancelModal(null)}><X size={18} /></button>
            </div>
            <form onSubmit={submitOwnerCancelOrReturn}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div className="field">
                  <label>Stock Condition</label>
                  <select className="select" value={cancelCondition} onChange={(e) => setCancelCondition(e.target.value)}>
                    <option value="RESELLABLE">Sealed / Good (Put back in stock)</option>
                    <option value="DAMAGED">Damaged / Broken</option>
                  </select>
                </div>
                <div className="field">
                  <label>Reason *</label>
                  <input type="text" className="input" placeholder="e.g. Wrong bottle billed" value={cancelNote} onChange={(e) => setCancelNote(e.target.value)} required />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setCancelModal(null)}>Close</button>
                <button type="submit" className="btn btn-danger" disabled={processingCancel}>
                  {processingCancel ? 'Processing...' : cancelModal.item ? 'Confirm Return' : 'Confirm Cancel'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
