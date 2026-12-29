import { useCallback, useEffect, useState } from 'react';
import { Plus, Trash2, X } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatDateInput, formatINR } from '../../utils/format';

export default function AdminPurchasesPage() {
  const toast = useToast();
  const [tab, setTab] = useState('purchases');
  const [suppliers, setSuppliers] = useState([]);
  const [purchases, setPurchases] = useState([]);
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);

  const [supModal, setSupModal] = useState(false);
  const [supForm, setSupForm] = useState({ name: '', phone: '', gstNo: '', address: '' });

  const [purModal, setPurModal] = useState(false);
  const [purForm, setPurForm] = useState({
    supplierId: '',
    invoiceNumber: '',
    invoiceDate: formatDateInput(new Date()),
    paymentStatus: 'PAID',
    note: '',
    items: [{ productId: '', quantity: 12, unitCost: '' }],
  });
  const [saving, setSaving] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    Promise.all([
      api.get('/admin/suppliers'),
      api.get('/admin/purchases'),
      api.get('/admin/products'),
    ])
      .then(([sRes, pRes, prRes]) => {
        setSuppliers(sRes.data);
        setPurchases(pRes.data);
        setProducts(prRes.data.filter((p) => p.status === 'ACTIVE'));
      })
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [toast]);

  useEffect(() => {
    load();
  }, [load]);

  const saveSupplier = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.post('/admin/suppliers', supForm);
      toast.success('Supplier added.');
      setSupModal(false);
      setSupForm({ name: '', phone: '', gstNo: '', address: '' });
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const updateLine = (idx, field, value) => {
    setPurForm((prev) => {
      const next = prev.items.map((it, i) => {
        if (i !== idx) return it;
        const copy = { ...it, [field]: value };
        if (field === 'productId') {
          const found = products.find((p) => String(p.id) === String(value));
          if (found && !copy.unitCost) copy.unitCost = String(found.purchasePrice);
        }
        return copy;
      });
      return { ...prev, items: next };
    });
  };

  const savePurchase = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.post('/admin/purchases', {
        supplierId: Number(purForm.supplierId),
        invoiceNumber: purForm.invoiceNumber.trim(),
        invoiceDate: purForm.invoiceDate,
        paymentStatus: purForm.paymentStatus,
        note: purForm.note.trim() || null,
        items: purForm.items.map((i) => ({
          productId: Number(i.productId),
          quantity: Number(i.quantity),
          unitCost: Number(i.unitCost),
        })),
      });
      toast.success('Supplier purchase recorded. Cost & bulk stock updated!');
      setPurModal(false);
      setPurForm({
        supplierId: '',
        invoiceNumber: '',
        invoiceDate: formatDateInput(new Date()),
        paymentStatus: 'PAID',
        note: '',
        items: [{ productId: '', quantity: 12, unitCost: '' }],
      });
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const draftTotal = purForm.items.reduce(
    (sum, i) => sum + Number(i.quantity || 0) * Number(i.unitCost || 0),
    0
  );

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Supplier Purchases</h2>
          <p>Record wholesale purchase bills. Updates buying cost and adds beer/barcode stock automatically.</p>
        </div>
        <div className="btn-group">
          <button type="button" className="btn btn-secondary" onClick={() => setSupModal(true)}>
            <Plus size={15} /> Add Supplier
          </button>
          <button type="button" className="btn btn-primary" onClick={() => setPurModal(true)}>
            <Plus size={15} /> New Purchase Bill
          </button>
        </div>
      </div>

      <div className="tabs">
        <button type="button" className={`tab-btn ${tab === 'purchases' ? 'active' : ''}`} onClick={() => setTab('purchases')}>
          Purchase Bills ({purchases.length})
        </button>
        <button type="button" className={`tab-btn ${tab === 'suppliers' ? 'active' : ''}`} onClick={() => setTab('suppliers')}>
          Suppliers ({suppliers.length})
        </button>
      </div>

      <div className="card-tight">
        {loading ? (
          <LoadingSpinner />
        ) : tab === 'purchases' ? (
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>Bill No</th>
                  <th>Supplier</th>
                  <th>Date</th>
                  <th>Items</th>
                  <th>Payment</th>
                  <th className="right">Total Cost</th>
                </tr>
              </thead>
              <tbody>
                {purchases.length === 0 ? (
                  <tr><td colSpan={6} className="table-empty">No purchase bills recorded yet.</td></tr>
                ) : (
                  purchases.map((p) => (
                    <tr key={p.id}>
                      <td data-label="Bill No" className="mono" style={{ fontWeight: 600 }}>{p.invoiceNumber}</td>
                      <td data-label="Supplier">{p.supplierName}</td>
                      <td data-label="Date">{p.invoiceDate}</td>
                      <td data-label="Items" style={{ fontSize: 12.5 }}>
                        {p.items?.map((i) => `${i.productName} ×${i.quantity}`).join(', ')}
                      </td>
                      <td data-label="Payment"><StatusBadge value={p.paymentStatus} /></td>
                      <td data-label="Total" className="right tabular" style={{ fontWeight: 700 }}>{formatINR(p.totalAmount)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="table table-cards">
              <thead>
                <tr>
                  <th>Supplier Name</th>
                  <th>Phone</th>
                  <th>GST / Excise ID</th>
                  <th>Address</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {suppliers.length === 0 ? (
                  <tr><td colSpan={5} className="table-empty">No suppliers added yet.</td></tr>
                ) : (
                  suppliers.map((s) => (
                    <tr key={s.id}>
                      <td data-label="Name" style={{ fontWeight: 600 }}>{s.name}</td>
                      <td data-label="Phone">{s.phone || '—'}</td>
                      <td data-label="GST" className="mono">{s.gstNo || '—'}</td>
                      <td data-label="Address" style={{ fontSize: 12.5 }}>{s.address || '—'}</td>
                      <td data-label="Status"><StatusBadge value={s.status} /></td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {supModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 460 }}>
            <div className="modal-header">
              <h3>Add Supplier</h3>
              <button type="button" className="btn-ghost" onClick={() => setSupModal(false)}><X size={18} /></button>
            </div>
            <form onSubmit={saveSupplier}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div className="field"><label>Supplier Name *</label><input className="input" value={supForm.name} onChange={(e) => setSupForm({ ...supForm, name: e.target.value })} required /></div>
                <div className="field"><label>Phone</label><input className="input" value={supForm.phone} onChange={(e) => setSupForm({ ...supForm, phone: e.target.value })} /></div>
                <div className="field"><label>GST / Distributor ID</label><input className="input" value={supForm.gstNo} onChange={(e) => setSupForm({ ...supForm, gstNo: e.target.value })} /></div>
                <div className="field"><label>Address</label><input className="input" value={supForm.address} onChange={(e) => setSupForm({ ...supForm, address: e.target.value })} /></div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setSupModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Supplier'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {purModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal modal-lg">
            <div className="modal-header">
              <h3>Record Supplier Purchase Bill</h3>
              <button type="button" className="btn-ghost" onClick={() => setPurModal(false)}><X size={18} /></button>
            </div>
            <form onSubmit={savePurchase}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
                <div className="form-grid">
                  <div className="field">
                    <label>Supplier *</label>
                    <select className="select" value={purForm.supplierId} onChange={(e) => setPurForm({ ...purForm, supplierId: e.target.value })} required>
                      <option value="">Select Supplier</option>
                      {suppliers.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
                    </select>
                  </div>
                  <div className="field">
                    <label>Supplier Invoice No *</label>
                    <input className="input" value={purForm.invoiceNumber} onChange={(e) => setPurForm({ ...purForm, invoiceNumber: e.target.value })} required />
                  </div>
                  <div className="field">
                    <label>Invoice Date *</label>
                    <input type="date" className="input" value={purForm.invoiceDate} onChange={(e) => setPurForm({ ...purForm, invoiceDate: e.target.value })} required />
                  </div>
                  <div className="field">
                    <label>Payment Status</label>
                    <select className="select" value={purForm.paymentStatus} onChange={(e) => setPurForm({ ...purForm, paymentStatus: e.target.value })}>
                      <option value="PAID">Paid</option>
                      <option value="PENDING">Pending</option>
                      <option value="PARTIAL">Partial</option>
                    </select>
                  </div>
                </div>

                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                    <strong style={{ fontSize: 13 }}>Items</strong>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => setPurForm((prev) => ({ ...prev, items: [...prev.items, { productId: '', quantity: 12, unitCost: '' }] }))}
                    >
                      <Plus size={13} /> Add Line
                    </button>
                  </div>
                  {purForm.items.map((line, idx) => (
                    <div key={idx} style={{ display: 'grid', gridTemplateColumns: '2.2fr 0.8fr 1fr auto', gap: 8, marginBottom: 8 }}>
                      <select className="select" value={line.productId} onChange={(e) => updateLine(idx, 'productId', e.target.value)} required>
                        <option value="">Select Product</option>
                        {products.map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.brandName} {p.name} ({p.volumeMl}ml){p.trackingMode === 'BULK_BARCODE' ? ' [Barcode]' : ' [QR]'}
                          </option>
                        ))}
                      </select>
                      <input type="number" min="1" className="input" placeholder="Qty" value={line.quantity} onChange={(e) => updateLine(idx, 'quantity', e.target.value)} required />
                      <input type="number" step="0.01" min="0" className="input" placeholder="Cost/unit" value={line.unitCost} onChange={(e) => updateLine(idx, 'unitCost', e.target.value)} required />
                      <button
                        type="button"
                        className="btn-ghost"
                        disabled={purForm.items.length === 1}
                        onClick={() => setPurForm((prev) => ({ ...prev, items: prev.items.filter((_, i) => i !== idx) }))}
                      >
                        <Trash2 size={15} color="#a62c2b" />
                      </button>
                    </div>
                  ))}
                  <div style={{ textAlign: 'right', fontSize: 15, fontWeight: 700, color: 'var(--accent)', marginTop: 8 }}>
                    Total Bill: <span className="tabular">{formatINR(draftTotal)}</span>
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 6 }}>
                    Tip: For <strong>Barcode (Beer)</strong> products, stock increases automatically. For <strong>QR</strong> products, cost updates now — scan bottles under <em>Bottles &amp; QR</em> to add QR codes.
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setPurModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Purchase'}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
