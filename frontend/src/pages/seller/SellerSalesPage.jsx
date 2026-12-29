import { useCallback, useEffect, useState } from 'react';
import { Eye, MessageCircle, Printer, RotateCcw, X } from 'lucide-react';
import api, { downloadAuthorizedFile, getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useShop } from '../../context/ShopContext';
import { useToast } from '../../context/ToastContext';
import { buildWhatsAppBillUrl, formatDateTime, formatINR } from '../../utils/format';

export default function SellerSalesPage() {
  const toast = useToast();
  const { shopName } = useShop();
  const [tab, setTab] = useState('sales');
  const [sales, setSales] = useState([]);
  const [returns, setReturns] = useState([]);
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState(null);
  const [waPhone, setWaPhone] = useState('');

  // Return / Cancel request modal
  const [reqModal, setReqModal] = useState(null); // { sale, item|null, requestType }
  const [reqReason, setReqReason] = useState('');
  const [reqCondition, setReqCondition] = useState('RESELLABLE');
  const [submittingReq, setSubmittingReq] = useState(false);

  const loadSales = useCallback(() => {
    setLoading(true);
    Promise.all([
      api.get('/seller/sales', { params: { from: from || undefined, to: to || undefined } }),
      api.get('/seller/returns'),
    ])
      .then(([sRes, rRes]) => {
        setSales(sRes.data);
        setReturns(rRes.data);
      })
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
      setWaPhone(res.data.customerPhone || '');
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const openReceipt = async (id, invoiceNo, format = 'a5') => {
    try {
      await downloadAuthorizedFile(`/seller/sales/${id}/receipt?format=${format}`, `${invoiceNo}-${format}.pdf`, true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const submitReturnRequest = async (e) => {
    e.preventDefault();
    if (!reqModal) return;
    setSubmittingReq(true);
    try {
      await api.post('/seller/returns', {
        saleId: reqModal.sale.id,
        saleItemId: reqModal.item ? reqModal.item.id : null,
        requestType: reqModal.requestType,
        conditionType: reqCondition,
        reason: reqReason.trim(),
      });
      toast.success('Sent to owner for approval.');
      setReqModal(null);
      setReqReason('');
      setReqCondition('RESELLABLE');
      loadSales();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmittingReq(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>My Sales</h2>
          <p>Your bills, receipts, WhatsApp share, and return/cancel requests.</p>
        </div>
      </div>

      <div className="tabs">
        <button type="button" className={`tab-btn ${tab === 'sales' ? 'active' : ''}`} onClick={() => setTab('sales')}>
          Bills ({sales.length})
        </button>
        <button type="button" className={`tab-btn ${tab === 'returns' ? 'active' : ''}`} onClick={() => setTab('returns')}>
          Return Requests ({returns.length})
        </button>
      </div>

      {tab === 'sales' ? (
        <>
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
                <table className="table table-cards">
                  <thead>
                    <tr>
                      <th>Invoice No</th>
                      <th>Date &amp; Time</th>
                      <th className="right">Qty</th>
                      <th>Payment</th>
                      <th>Status</th>
                      <th className="right">Total MRP</th>
                      <th className="right">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {sales.length === 0 ? (
                      <tr><td colSpan={7} className="table-empty">No sales found for this date range.</td></tr>
                    ) : (
                      sales.map((s) => (
                        <tr key={s.id}>
                          <td data-label="Invoice" className="mono" style={{ fontWeight: 600 }}>{s.invoiceNumber}</td>
                          <td data-label="Date" style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{formatDateTime(s.createdAt)}</td>
                          <td data-label="Qty" className="right tabular">{s.totalBottles}</td>
                          <td data-label="Payment"><StatusBadge value={s.paymentMethod} /></td>
                          <td data-label="Status"><StatusBadge value={s.status || 'COMPLETED'} /></td>
                          <td data-label="Total" className="right tabular" style={{ fontWeight: 700, color: 'var(--accent)' }}>
                            {formatINR(s.netMrpAmount ?? s.totalMrpAmount)}
                          </td>
                          <td data-label="Actions" className="right">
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
        </>
      ) : (
        <div className="card-tight">
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>Invoice</th>
                  <th>Type</th>
                  <th>Item</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th className="right">Amount</th>
                </tr>
              </thead>
              <tbody>
                {returns.length === 0 ? (
                  <tr><td colSpan={6} className="table-empty">No return or cancellation requests yet.</td></tr>
                ) : (
                  returns.map((r) => (
                    <tr key={r.id}>
                      <td data-label="Invoice" className="mono" style={{ fontWeight: 600 }}>{r.invoiceNumber}</td>
                      <td data-label="Type"><StatusBadge value={r.requestType} /></td>
                      <td data-label="Item">{r.itemLabel}</td>
                      <td data-label="Reason" style={{ fontSize: 12.5 }}>{r.reason}</td>
                      <td data-label="Status"><StatusBadge value={r.status} /></td>
                      <td data-label="Amount" className="right tabular">{formatINR(r.refundAmount)}</td>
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
                <div><strong>Date:</strong> {formatDateTime(detail.createdAt)}</div>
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
                      <th className="right">Total MRP</th>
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
                          ) : returns.some((r) => r.status === 'PENDING' && r.saleId === detail.id && r.saleItemId === item.id) ? (
                            <StatusBadge value="PENDING" />
                          ) : detail.status !== 'CANCELLED' ? (
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() => {
                                setReqModal({ sale: detail, item, requestType: 'RETURN_BOTTLE' });
                                setReqReason('');
                                setReqCondition('RESELLABLE');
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
                  <input
                    type="tel"
                    className="input"
                    style={{ width: 175 }}
                    placeholder="Customer WhatsApp no."
                    value={waPhone}
                    onChange={(e) => setWaPhone(e.target.value)}
                  />
                  <a
                    className="btn btn-secondary btn-sm"
                    href={buildWhatsAppBillUrl(shopName, detail, waPhone)}
                    target="_blank"
                    rel="noreferrer"
                  >
                    <MessageCircle size={14} /> Send on WhatsApp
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
                    setReqModal({ sale: detail, item: null, requestType: 'CANCEL_BILL' });
                    setReqReason('');
                    setReqCondition('RESELLABLE');
                  }}
                >
                  <RotateCcw size={13} /> Request Cancel Bill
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

      {reqModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 440 }}>
            <div className="modal-header">
              <h3>{reqModal.requestType === 'CANCEL_BILL' ? 'Request Bill Cancel' : 'Request Bottle Return'}</h3>
              <button type="button" className="btn-ghost" onClick={() => setReqModal(null)}><X size={18} /></button>
            </div>
            <form onSubmit={submitReturnRequest}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                  This sends a request to the <strong>Shop Owner</strong> to approve before stock or money changes.
                </div>
                <div className="field">
                  <label>Bottle Condition</label>
                  <select className="select" value={reqCondition} onChange={(e) => setReqCondition(e.target.value)}>
                    <option value="RESELLABLE">Sealed / Good (Put back in stock)</option>
                    <option value="DAMAGED">Damaged / Broken</option>
                  </select>
                </div>
                <div className="field">
                  <label>Reason *</label>
                  <textarea
                    className="textarea"
                    placeholder="e.g. Billed wrong bottle / Customer changed mind"
                    value={reqReason}
                    onChange={(e) => setReqReason(e.target.value)}
                    required
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setReqModal(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={submittingReq}>
                  {submittingReq ? 'Sending...' : 'Send for Approval'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
