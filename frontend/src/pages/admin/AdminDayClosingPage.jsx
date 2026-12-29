import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, Wallet } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { LoadingSpinner } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatDateInput, formatDateTime, formatINR } from '../../utils/format';

export default function AdminDayClosingPage() {
  const toast = useToast();
  const [date, setDate] = useState(formatDateInput(new Date()));
  const [preview, setPreview] = useState(null);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);

  const [openingCash, setOpeningCash] = useState('0');
  const [countedCash, setCountedCash] = useState('');
  const [settledUpi, setSettledUpi] = useState('');
  const [settledCard, setSettledCard] = useState('');
  const [notes, setNotes] = useState('');
  const [editingId, setEditingId] = useState(null);
  const [saving, setSaving] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    Promise.all([
      api.get('/admin/day-closing/preview', { params: { date } }),
      api.get('/admin/day-closing'),
    ])
      .then(([pRes, hRes]) => {
        setPreview(pRes.data);
        setHistory(hRes.data);
        setSettledUpi(String(pRes.data.expectedUpi ?? 0));
        setSettledCard(String(pRes.data.expectedCard ?? 0));
      })
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [date, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const expectedDrawerCash = Number(openingCash || 0) + Number(preview?.expectedCash || 0);
  const cashVar = countedCash === '' ? 0 : Number(countedCash) - expectedDrawerCash;
  const upiVar = settledUpi === '' ? 0 : Number(settledUpi) - Number(preview?.expectedUpi || 0);
  const cardVar = settledCard === '' ? 0 : Number(settledCard) - Number(preview?.expectedCard || 0);

  const renderVar = (v) => {
    if (Math.abs(v) < 0.01) return <span className="badge badge-success">Balanced</span>;
    if (v > 0) return <span className="badge badge-warning">Extra {formatINR(v)}</span>;
    return <span className="badge badge-danger">Short {formatINR(Math.abs(v))}</span>;
  };

  const handleCloseDay = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        closingDate: date,
        openingCash: Number(openingCash || 0),
        countedCash: Number(countedCash || 0),
        settledUpi: Number(settledUpi || 0),
        settledCard: Number(settledCard || 0),
        notes: notes.trim() || null,
      };
      if (editingId) {
        await api.put(`/admin/day-closing/${editingId}`, payload);
        toast.success(`Day closing updated for ${date}.`);
      } else {
        await api.post('/admin/day-closing', payload);
        toast.success(`Day closing saved for ${date}.`);
      }
      setEditingId(null);
      setNotes('');
      setCountedCash('');
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const startEdit = (row) => {
    setDate(row.closingDate);
    setEditingId(row.id);
    setOpeningCash(String(row.openingCash));
    setCountedCash(String(row.countedCash));
    setSettledUpi(String(row.settledUpi));
    setSettledCard(String(row.settledCard));
    setNotes(row.notes || '');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Day Closing</h2>
          <p>Match expected Cash, UPI &amp; Card sales against the real money in your drawer.</p>
        </div>
        <div className="field" style={{ width: 170 }}>
          <label>Closing Date</label>
          <input type="date" className="input" value={date} onChange={(e) => setDate(e.target.value)} />
        </div>
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : (
        <div className="grid-2" style={{ marginBottom: 20 }}>
          <div className="card">
            <h3 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 14 }}>
              <Wallet size={17} /> System Expected Totals ({date})
            </h3>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10, fontSize: 14 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span style={{ color: 'var(--text-secondary)' }}>Net Cash Sales</span>
                <strong className="tabular">{formatINR(preview?.expectedCash)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span style={{ color: 'var(--text-secondary)' }}>Net UPI Sales</span>
                <strong className="tabular">{formatINR(preview?.expectedUpi)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span style={{ color: 'var(--text-secondary)' }}>Net Card Sales</span>
                <strong className="tabular">{formatINR(preview?.expectedCard)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--danger)' }}>
                <span>Refunds / Cancels</span>
                <strong className="tabular">{formatINR(preview?.totalRefunds)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between', paddingTop: 10, borderTop: '1px solid var(--border)', fontSize: 16 }}>
                <span>Total Net Sales</span>
                <strong className="tabular" style={{ color: 'var(--accent)' }}>{formatINR(preview?.totalExpectedSales)}</strong>
              </div>
            </div>
            {preview?.alreadyClosed && !editingId && (
              <div className="notice notice-success" style={{ marginTop: 14 }}>
                <CheckCircle2 size={15} /> This date is already closed. Click <strong>Edit</strong> below to correct any miscount.
              </div>
            )}
            {editingId && (
              <div className="notice notice-warning" style={{ marginTop: 14 }}>
                Editing saved closing for <strong>{date}</strong> — please add a short reason note.
              </div>
            )}
          </div>

          <form className="card" onSubmit={handleCloseDay}>
            <h3 className="card-title" style={{ marginBottom: 14 }}>Actual Money Counted</h3>
            <div className="form-grid">
              <div className="field">
                <label>Opening Drawer Cash (₹)</label>
                <input type="number" step="0.01" min="0" className="input" value={openingCash} onChange={(e) => setOpeningCash(e.target.value)} required />
              </div>
              <div className="field">
                <label>Expected Cash in Drawer</label>
                <div className="input tabular" style={{ background: 'var(--bg-subtle)', fontWeight: 700 }}>{formatINR(expectedDrawerCash)}</div>
              </div>
              <div className="field">
                <label>Counted Cash in Drawer (₹) *</label>
                <input type="number" step="0.01" min="0" className="input" value={countedCash} onChange={(e) => setCountedCash(e.target.value)} required />
                {countedCash !== '' && <div style={{ marginTop: 4 }}>{renderVar(cashVar)}</div>}
              </div>
              <div className="field">
                <label>Settled UPI (₹) *</label>
                <input type="number" step="0.01" min="0" className="input" value={settledUpi} onChange={(e) => setSettledUpi(e.target.value)} required />
                <div style={{ marginTop: 4 }}>{renderVar(upiVar)}</div>
              </div>
              <div className="field">
                <label>Settled Card (₹) *</label>
                <input type="number" step="0.01" min="0" className="input" value={settledCard} onChange={(e) => setSettledCard(e.target.value)} required />
                <div style={{ marginTop: 4 }}>{renderVar(cardVar)}</div>
              </div>
              <div className="field">
                <label>{editingId ? 'Reason for Edit *' : 'Notes (optional)'}</label>
                <input type="text" className="input" placeholder="e.g. Recounted ₹50 note in drawer" value={notes} onChange={(e) => setNotes(e.target.value)} required={Boolean(editingId)} />
              </div>
            </div>
            <div className="btn-group" style={{ marginTop: 14 }}>
              <button
                type="submit"
                className="btn btn-primary"
                style={{ flex: 1 }}
                disabled={saving || (preview?.alreadyClosed && !editingId)}
              >
                {editingId ? (saving ? 'Updating...' : 'Update Closing') : preview?.alreadyClosed ? 'Already Closed' : saving ? 'Saving...' : 'Save Day Closing'}
              </button>
              {editingId && (
                <button type="button" className="btn btn-secondary" onClick={() => { setEditingId(null); setNotes(''); setCountedCash(''); }}>
                  Cancel
                </button>
              )}
            </div>
          </form>
        </div>
      )}

      <div className="card-tight">
        <div style={{ padding: '14px 18px', borderBottom: '1px solid var(--border)' }}>
          <h3 className="card-title">Closing History</h3>
        </div>
        <div className="table-wrap">
          <table className="table table-cards">
            <thead>
              <tr>
                <th>Date</th>
                <th className="right">Cash Exp.</th>
                <th className="right">Cash Counted</th>
                <th className="right">Cash Diff</th>
                <th className="right">UPI Diff</th>
                <th className="right">Card Diff</th>
                <th>Closed By</th>
                <th className="right">Action</th>
              </tr>
            </thead>
            <tbody>
              {history.length === 0 ? (
                <tr><td colSpan={8} className="table-empty">No day closings recorded yet.</td></tr>
              ) : (
                history.map((h) => (
                  <tr key={h.id}>
                    <td data-label="Date" className="mono" style={{ fontWeight: 600 }}>{h.closingDate}</td>
                    <td data-label="Cash Exp." className="right tabular">{formatINR(Number(h.openingCash) + Number(h.expectedCash))}</td>
                    <td data-label="Counted" className="right tabular">{formatINR(h.countedCash)}</td>
                    <td data-label="Cash Diff" className="right">{renderVar(Number(h.cashVariance))}</td>
                    <td data-label="UPI Diff" className="right">{renderVar(Number(h.upiVariance))}</td>
                    <td data-label="Card Diff" className="right">{renderVar(Number(h.cardVariance))}</td>
                    <td data-label="Closed By" style={{ fontSize: 12.5 }}>
                      {h.closedByName}
                      <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{formatDateTime(h.closedAt)}</div>
                    </td>
                    <td data-label="Action" className="right">
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => startEdit(h)}>
                        Edit
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
