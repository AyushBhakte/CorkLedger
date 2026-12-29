import { useCallback, useEffect, useState } from 'react';
import { Check, X } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatDateTime, formatINR } from '../../utils/format';

export default function AdminReturnsPage() {
  const toast = useToast();
  const [filter, setFilter] = useState('PENDING');
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [reviewing, setReviewing] = useState(null); // { row, action: 'approve'|'reject' }
  const [condition, setCondition] = useState('RESELLABLE');
  const [note, setNote] = useState('');
  const [saving, setSaving] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    api
      .get('/admin/returns', { params: { status: filter || undefined } })
      .then((res) => setRows(res.data))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [filter, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const submitReview = async (e) => {
    e.preventDefault();
    if (!reviewing) return;
    setSaving(true);
    try {
      await api.post(`/admin/returns/${reviewing.row.id}/${reviewing.action}`, {
        conditionType: condition,
        note: note.trim() || null,
      });
      toast.success(reviewing.action === 'approve' ? 'Request approved and stock updated.' : 'Request rejected.');
      setReviewing(null);
      setNote('');
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Returns &amp; Bill Cancels</h2>
          <p>Approve or reject staff requests to cancel bills or return bottles.</p>
        </div>
      </div>

      <div className="tabs">
        {['PENDING', 'APPROVED', 'REJECTED', ''].map((st) => (
          <button
            key={st || 'ALL'}
            type="button"
            className={`tab-btn ${filter === st ? 'active' : ''}`}
            onClick={() => setFilter(st)}
          >
            {st || 'All'}
          </button>
        ))}
      </div>

      <div className="card-tight">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>Invoice</th>
                  <th>Type</th>
                  <th>Item</th>
                  <th>Requested By</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th className="right">Refund</th>
                  <th className="right">Action</th>
                </tr>
              </thead>
              <tbody>
                {rows.length === 0 ? (
                  <tr><td colSpan={8} className="table-empty">No requests in this list.</td></tr>
                ) : (
                  rows.map((r) => (
                    <tr key={r.id}>
                      <td data-label="Invoice" className="mono" style={{ fontWeight: 600 }}>{r.invoiceNumber}</td>
                      <td data-label="Type"><StatusBadge value={r.requestType} /></td>
                      <td data-label="Item">{r.itemLabel}</td>
                      <td data-label="By" style={{ fontSize: 12.5 }}>
                        {r.requestedByName}
                        <div style={{ color: 'var(--text-muted)', fontSize: 11.5 }}>{formatDateTime(r.createdAt)}</div>
                      </td>
                      <td data-label="Reason" style={{ fontSize: 12.5 }}>{r.reason}</td>
                      <td data-label="Status"><StatusBadge value={r.status} /></td>
                      <td data-label="Refund" className="right tabular" style={{ fontWeight: 600 }}>{formatINR(r.refundAmount)}</td>
                      <td data-label="Action" className="right">
                        {r.status === 'PENDING' ? (
                          <div className="btn-group" style={{ justifyContent: 'flex-end' }}>
                            <button
                              type="button"
                              className="btn btn-primary btn-sm"
                              onClick={() => {
                                setReviewing({ row: r, action: 'approve' });
                                setCondition(r.conditionType || 'RESELLABLE');
                                setNote('');
                              }}
                            >
                              <Check size={13} /> Approve
                            </button>
                            <button
                              type="button"
                              className="btn btn-danger btn-sm"
                              onClick={() => {
                                setReviewing({ row: r, action: 'reject' });
                                setCondition(r.conditionType || 'RESELLABLE');
                                setNote('');
                              }}
                            >
                              <X size={13} /> Reject
                            </button>
                          </div>
                        ) : (
                          <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                            {r.reviewedByName || 'Done'}
                          </span>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {reviewing && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 440 }}>
            <div className="modal-header">
              <h3>{reviewing.action === 'approve' ? 'Approve Request' : 'Reject Request'}</h3>
              <button type="button" className="btn-ghost" onClick={() => setReviewing(null)}><X size={18} /></button>
            </div>
            <form onSubmit={submitReview}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ fontSize: 13 }}>
                  <strong>{reviewing.row.invoiceNumber}</strong> — {reviewing.row.itemLabel} ({formatINR(reviewing.row.refundAmount)})
                </div>
                {reviewing.action === 'approve' && (
                  <div className="field">
                    <label>Stock Condition</label>
                    <select className="select" value={condition} onChange={(e) => setCondition(e.target.value)}>
                      <option value="RESELLABLE">Sealed / Good (Return to Available Stock)</option>
                      <option value="DAMAGED">Damaged / Broken (Mark Damaged)</option>
                    </select>
                  </div>
                )}
                <div className="field">
                  <label>Owner Note (optional)</label>
                  <input
                    type="text"
                    className="input"
                    placeholder="e.g. Checked seal, cash refunded"
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setReviewing(null)}>Cancel</button>
                <button
                  type="submit"
                  className={`btn ${reviewing.action === 'approve' ? 'btn-primary' : 'btn-danger'}`}
                  disabled={saving}
                >
                  {saving ? 'Saving...' : reviewing.action === 'approve' ? 'Confirm Approve' : 'Confirm Reject'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
