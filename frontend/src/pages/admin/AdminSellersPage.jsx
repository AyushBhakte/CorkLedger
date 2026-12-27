import { useCallback, useEffect, useState } from 'react';
import { Edit2, KeyRound, Plus, X } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { ConfirmDialog, LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatINR } from '../../utils/format';

export default function AdminSellersPage() {
  const toast = useToast();
  const [sellers, setSellers] = useState([]);
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ fullName: '', email: '', phone: '', password: '' });
  const [saving, setSaving] = useState(false);

  const [resetTarget, setResetTarget] = useState(null);
  const [newPassword, setNewPassword] = useState('');
  const [confirmTarget, setConfirmTarget] = useState(null);

  const loadSellers = useCallback(() => {
    setLoading(true);
    api
      .get('/admin/sellers')
      .then((res) => setSellers(res.data))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [toast]);

  useEffect(() => {
    loadSellers();
  }, [loadSellers]);

  const openCreate = () => {
    setEditing(null);
    setForm({ fullName: '', email: '', phone: '', password: '' });
    setModalOpen(true);
  };

  const openEdit = (s) => {
    setEditing(s);
    setForm({ fullName: s.fullName, email: s.email, phone: s.phone || '', password: '' });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editing) {
        await api.put(`/admin/sellers/${editing.id}`, {
          fullName: form.fullName,
          email: form.email,
          phone: form.phone,
        });
        toast.success('Seller updated.');
      } else {
        await api.post('/admin/sellers', form);
        toast.success('Seller account created.');
      }
      setModalOpen(false);
      loadSellers();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.patch(`/admin/sellers/${resetTarget.id}/reset-password`, { newPassword });
      toast.success(`Password reset for ${resetTarget.fullName}.`);
      setResetTarget(null);
      setNewPassword('');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleToggleStatus = async () => {
    const next = confirmTarget.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await api.patch(`/admin/sellers/${confirmTarget.id}/status`, { status: next });
      toast.success(`Seller marked ${next}.`);
      setConfirmTarget(null);
      loadSellers();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Sellers &amp; Staff Accounts</h2>
          <p>Manage counter employees, reset passwords, deactivate access immediately, and track performance.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <Plus size={16} /> Create Seller
        </button>
      </div>

      <div className="card-tight">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Seller</th>
                  <th>Phone</th>
                  <th className="right">Invoices</th>
                  <th className="right">Bottles Sold</th>
                  <th className="right">Revenue</th>
                  <th>Status</th>
                  <th className="right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {sellers.length === 0 ? (
                  <tr><td colSpan={7} className="table-empty">No sellers created yet.</td></tr>
                ) : (
                  sellers.map((s) => (
                    <tr key={s.id}>
                      <td>
                        <div style={{ fontWeight: 600 }}>{s.fullName}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{s.email}</div>
                      </td>
                      <td>{s.phone || '—'}</td>
                      <td className="right tabular">{s.totalSalesCount}</td>
                      <td className="right tabular">{s.totalBottlesSold}</td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(s.totalRevenue)}</td>
                      <td><StatusBadge value={s.status} /></td>
                      <td className="right">
                        <div className="btn-group" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openEdit(s)}>
                            <Edit2 size={13} /> Edit
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => {
                              setResetTarget(s);
                              setNewPassword('');
                            }}
                          >
                            <KeyRound size={13} /> Reset Pwd
                          </button>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setConfirmTarget(s)}>
                            {s.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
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

      {modalOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal">
            <div className="modal-header">
              <h3>{editing ? 'Edit Seller' : 'Create Seller Account'}</h3>
              <button type="button" className="btn-ghost" onClick={() => setModalOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleSave}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
                <div className="field">
                  <label>Full Name *</label>
                  <input type="text" className="input" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Email *</label>
                  <input type="email" className="input" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Phone</label>
                  <input type="text" className="input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
                </div>
                {!editing && (
                  <div className="field">
                    <label>Password (min 8 chars) *</label>
                    <input type="password" minLength={8} maxLength={72} className="input" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required />
                  </div>
                )}
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving...' : 'Save Seller'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {resetTarget && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 400 }}>
            <div className="modal-header">
              <h3>Reset Password</h3>
              <button type="button" className="btn-ghost" onClick={() => setResetTarget(null)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleResetPassword}>
              <div className="modal-body field">
                <label>New password for {resetTarget.fullName} *</label>
                <input
                  type="password"
                  minLength={8} maxLength={72}
                  className="input"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  required
                />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setResetTarget(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>Update Password</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(confirmTarget)}
        title={confirmTarget?.status === 'ACTIVE' ? 'Deactivate Seller?' : 'Activate Seller?'}
        message={
          confirmTarget?.status === 'ACTIVE'
            ? `"${confirmTarget?.fullName}" will immediately lose access (including any active login token).`
            : `Restore counter access for "${confirmTarget?.fullName}"?`
        }
        confirmText={confirmTarget?.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
        danger={confirmTarget?.status === 'ACTIVE'}
        onConfirm={handleToggleStatus}
        onCancel={() => setConfirmTarget(null)}
      />
    </div>
  );
}
