import { useCallback, useEffect, useState } from 'react';
import { Edit2, Plus, Search, X } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { ConfirmDialog, LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';

export default function AdminBrandsPage() {
  const toast = useToast();
  const [brands, setBrands] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ name: '', description: '' });
  const [saving, setSaving] = useState(false);
  const [confirmTarget, setConfirmTarget] = useState(null);

  const loadBrands = useCallback(() => {
    setLoading(true);
    api
      .get('/admin/brands', {
        params: {
          search: search.trim() || undefined,
          status: statusFilter || undefined,
        },
      })
      .then((res) => setBrands(res.data))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [search, statusFilter, toast]);

  useEffect(() => {
    const t = setTimeout(loadBrands, 200);
    return () => clearTimeout(t);
  }, [loadBrands]);

  const openCreate = () => {
    setEditing(null);
    setForm({ name: '', description: '' });
    setModalOpen(true);
  };

  const openEdit = (brand) => {
    setEditing(brand);
    setForm({ name: brand.name, description: brand.description || '' });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editing) {
        await api.put(`/admin/brands/${editing.id}`, form);
        toast.success('Brand updated.');
      } else {
        await api.post('/admin/brands', form);
        toast.success('Brand added.');
      }
      setModalOpen(false);
      loadBrands();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleToggleStatus = async () => {
    const next = confirmTarget.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await api.patch(`/admin/brands/${confirmTarget.id}/status`, { status: next });
      toast.success(`Brand marked ${next}.`);
      setConfirmTarget(null);
      loadBrands();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Brands</h2>
          <p>Manage registered wine and spirits brands. Deactivating preserves past sales history.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <Plus size={16} /> Add Brand
        </button>
      </div>

      <div className="toolbar">
        <div className="search-box">
          <Search size={15} />
          <input
            type="text"
            className="input"
            placeholder="Search brands..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select className="select" style={{ width: 160 }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
          <option value="">All Status</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
        </select>
      </div>

      <div className="card-tight">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Brand Name</th>
                  <th>Description</th>
                  <th>Status</th>
                  <th className="right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {brands.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="table-empty">
                      No brands found. Click “Add Brand” to get started.
                    </td>
                  </tr>
                ) : (
                  brands.map((b) => (
                    <tr key={b.id}>
                      <td className="tabular" style={{ color: 'var(--text-muted)' }}>#{b.id}</td>
                      <td style={{ fontWeight: 600 }}>{b.name}</td>
                      <td style={{ color: 'var(--text-secondary)' }}>{b.description || '—'}</td>
                      <td><StatusBadge value={b.status} /></td>
                      <td className="right">
                        <div className="btn-group" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openEdit(b)}>
                            <Edit2 size={13} /> Edit
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => setConfirmTarget(b)}
                          >
                            {b.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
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
              <h3>{editing ? 'Edit Brand' : 'Add New Brand'}</h3>
              <button type="button" className="btn-ghost" onClick={() => setModalOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleSave}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
                <div className="field">
                  <label>Brand Name *</label>
                  <input
                    type="text"
                    className="input"
                    value={form.name}
                    onChange={(e) => setForm({ ...form, name: e.target.value })}
                    required
                    maxLength={120}
                  />
                </div>
                <div className="field">
                  <label>Description</label>
                  <textarea
                    className="textarea"
                    value={form.description}
                    onChange={(e) => setForm({ ...form, description: e.target.value })}
                    maxLength={500}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving...' : 'Save Brand'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(confirmTarget)}
        title={confirmTarget?.status === 'ACTIVE' ? 'Deactivate Brand?' : 'Activate Brand?'}
        message={
          confirmTarget?.status === 'ACTIVE'
            ? `Sellers won't be able to bill bottles from "${confirmTarget?.name}" until reactivated.`
            : `Reactivate "${confirmTarget?.name}" for billing?`
        }
        confirmText={confirmTarget?.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
        danger={confirmTarget?.status === 'ACTIVE'}
        onConfirm={handleToggleStatus}
        onCancel={() => setConfirmTarget(null)}
      />
    </div>
  );
}
