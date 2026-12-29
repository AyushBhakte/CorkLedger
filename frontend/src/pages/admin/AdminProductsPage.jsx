import { useCallback, useEffect, useState } from 'react';
import { Edit2, Plus, Search, X } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { ConfirmDialog, LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { CATEGORIES, formatINR } from '../../utils/format';

const EMPTY_FORM = {
  brandId: '',
  name: '',
  category: 'WINE',
  volumeMl: 750,
  eanBarcode: '',
  trackingMode: 'QR_UNIT',
  bulkQuantity: 0,
  purchasePrice: '',
  mrpPrice: '',
  lowStockThreshold: '',
};

export default function AdminProductsPage() {
  const toast = useToast();
  const [products, setProducts] = useState([]);
  const [brands, setBrands] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [brandFilter, setBrandFilter] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);
  const [confirmTarget, setConfirmTarget] = useState(null);

  useEffect(() => {
    api.get('/admin/brands').then((res) => setBrands(res.data)).catch(() => {});
  }, []);

  const loadProducts = useCallback(() => {
    setLoading(true);
    api
      .get('/admin/products', {
        params: {
          search: search.trim() || undefined,
          brandId: brandFilter || undefined,
        },
      })
      .then((res) => setProducts(res.data))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [search, brandFilter, toast]);

  useEffect(() => {
    const t = setTimeout(loadProducts, 200);
    return () => clearTimeout(t);
  }, [loadProducts]);

  const openCreate = () => {
    setEditing(null);
    setForm({ ...EMPTY_FORM, brandId: brands.find((b) => b.status === 'ACTIVE')?.id || '' });
    setModalOpen(true);
  };

  const openEdit = (p) => {
    setEditing(p);
    setForm({
      brandId: p.brandId,
      name: p.name,
      category: p.category,
      volumeMl: p.volumeMl,
      eanBarcode: p.eanBarcode || '',
      trackingMode: p.trackingMode || 'QR_UNIT',
      bulkQuantity: p.bulkQuantity ?? 0,
      purchasePrice: p.purchasePrice,
      mrpPrice: p.mrpPrice,
      lowStockThreshold: p.lowStockThreshold ?? '',
    });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    const payload = {
      brandId: Number(form.brandId),
      name: form.name.trim(),
      category: form.category,
      volumeMl: Number(form.volumeMl),
      eanBarcode: form.eanBarcode.trim() || null,
      trackingMode: form.trackingMode,
      bulkQuantity: form.trackingMode === 'BULK_BARCODE' ? Number(form.bulkQuantity || 0) : 0,
      purchasePrice: Number(form.purchasePrice),
      mrpPrice: Number(form.mrpPrice),
      lowStockThreshold: form.lowStockThreshold === '' ? null : Number(form.lowStockThreshold),
    };
    try {
      if (editing) {
        await api.put(`/admin/products/${editing.id}`, payload);
        toast.success('Product updated.');
      } else {
        await api.post('/admin/products', payload);
        toast.success('Product registered.');
      }
      setModalOpen(false);
      loadProducts();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleToggleStatus = async () => {
    const next = confirmTarget.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await api.patch(`/admin/products/${confirmTarget.id}/status`, { status: next });
      toast.success(`Product marked ${next}.`);
      setConfirmTarget(null);
      loadProducts();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Products (SKUs)</h2>
          <p>Register bottle product definitions with size (ml), purchase cost, and final INR MRP.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <Plus size={16} /> Add Product
        </button>
      </div>

      <div className="toolbar">
        <div className="search-box">
          <Search size={15} />
          <input
            type="text"
            className="input"
            placeholder="Search by product, brand, category or EAN..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select className="select" style={{ width: 200 }} value={brandFilter} onChange={(e) => setBrandFilter(e.target.value)}>
          <option value="">All Brands</option>
          {brands.map((b) => (
            <option key={b.id} value={b.id}>{b.name}</option>
          ))}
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
                  <th>Product</th>
                  <th>Category</th>
                  <th className="right">Size</th>
                  <th className="right">Cost</th>
                  <th className="right">MRP</th>
                  <th className="right">Available</th>
                  <th className="right">Sold</th>
                  <th>Status</th>
                  <th className="right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {products.length === 0 ? (
                  <tr>
                    <td colSpan={9} className="table-empty">
                      No products found.
                    </td>
                  </tr>
                ) : (
                  products.map((p) => (
                    <tr key={p.id}>
                      <td>
                        <div style={{ fontWeight: 600 }}>{p.name}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)', display: 'flex', gap: 6, alignItems: 'center', marginTop: 2 }}>
                          <span>{p.brandName}</span>
                          {p.trackingMode === 'BULK_BARCODE' && <span className="badge badge-info">Barcode Qty</span>}
                        </div>
                      </td>
                      <td>{p.category}</td>
                      <td className="right tabular">{p.volumeMl} ml</td>
                      <td className="right tabular">{formatINR(p.purchasePrice)}</td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(p.mrpPrice)}</td>
                      <td className="right tabular">
                        <span className={`badge ${p.lowStock ? 'badge-warning' : 'badge-success'}`}>
                          {p.availableQuantity}
                        </span>
                      </td>
                      <td className="right tabular">{p.soldQuantity}</td>
                      <td><StatusBadge value={p.status} /></td>
                      <td className="right">
                        <div className="btn-group" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openEdit(p)}>
                            <Edit2 size={13} /> Edit
                          </button>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setConfirmTarget(p)}>
                            {p.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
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
          <div className="modal modal-lg">
            <div className="modal-header">
              <h3>{editing ? 'Edit Product' : 'Register New Product'}</h3>
              <button type="button" className="btn-ghost" onClick={() => setModalOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleSave}>
              <div className="modal-body form-grid">
                <div className="field">
                  <label>Brand *</label>
                  <select
                    className="select"
                    value={form.brandId}
                    onChange={(e) => setForm({ ...form, brandId: e.target.value })}
                    required
                  >
                    <option value="">Select Brand</option>
                    {brands.map((b) => (
                      <option key={b.id} value={b.id}>{b.name}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Product Name *</label>
                  <input
                    type="text"
                    className="input"
                    value={form.name}
                    onChange={(e) => setForm({ ...form, name: e.target.value })}
                    required
                  />
                </div>
                <div className="field">
                  <label>Category *</label>
                  <select
                    className="select"
                    value={form.category}
                    onChange={(e) => setForm({ ...form, category: e.target.value })}
                  >
                    {CATEGORIES.map((c) => (
                      <option key={c} value={c}>{c}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Bottle Size (ml) *</label>
                  <input
                    type="number"
                    min="1"
                    className="input"
                    value={form.volumeMl}
                    onChange={(e) => setForm({ ...form, volumeMl: e.target.value })}
                    required
                  />
                </div>
                <div className="field">
                  <label>Purchase Price (INR) *</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    className="input"
                    value={form.purchasePrice}
                    onChange={(e) => setForm({ ...form, purchasePrice: e.target.value })}
                    required
                  />
                </div>
                <div className="field">
                  <label>MRP Selling Price (INR, Tax-Inclusive) *</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    className="input"
                    value={form.mrpPrice}
                    onChange={(e) => setForm({ ...form, mrpPrice: e.target.value })}
                    required
                  />
                </div>
                <div className="field">
                  <label>Stock Tracking Mode</label>
                  <select
                    className="select"
                    value={form.trackingMode}
                    onChange={(e) => setForm({ ...form, trackingMode: e.target.value })}
                  >
                    <option value="QR_UNIT">Individual QR per bottle (Wine / Whisky)</option>
                    <option value="BULK_BARCODE">Company Barcode + Qty (Beer / Cans)</option>
                  </select>
                </div>
                {form.trackingMode === 'BULK_BARCODE' && (
                  <div className="field">
                    <label>Bulk Stock Quantity</label>
                    <input
                      type="number"
                      min="0"
                      className="input"
                      value={form.bulkQuantity}
                      onChange={(e) => setForm({ ...form, bulkQuantity: e.target.value })}
                    />
                  </div>
                )}
                <div className="field">
                  <label>EAN Barcode {form.trackingMode === 'BULK_BARCODE' ? '(used to scan at POS) *' : '(optional)'}</label>
                  <input
                    type="text"
                    className="input"
                    value={form.eanBarcode}
                    onChange={(e) => setForm({ ...form, eanBarcode: e.target.value })}
                    required={form.trackingMode === 'BULK_BARCODE'}
                  />
                </div>
                <div className="field">
                  <label>Low-Stock Threshold (blank = shop default)</label>
                  <input
                    type="number"
                    min="0"
                    className="input"
                    value={form.lowStockThreshold}
                    onChange={(e) => setForm({ ...form, lowStockThreshold: e.target.value })}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving...' : 'Save Product'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(confirmTarget)}
        title={confirmTarget?.status === 'ACTIVE' ? 'Deactivate Product?' : 'Activate Product?'}
        message={`Change status for "${confirmTarget?.name} (${confirmTarget?.volumeMl}ml)"?`}
        confirmText={confirmTarget?.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
        danger={confirmTarget?.status === 'ACTIVE'}
        onConfirm={handleToggleStatus}
        onCancel={() => setConfirmTarget(null)}
      />
    </div>
  );
}
