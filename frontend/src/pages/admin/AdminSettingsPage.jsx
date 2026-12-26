import { useEffect, useState } from 'react';
import api, { getErrorMessage } from '../../api/client';
import { LoadingSpinner } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { useShop } from '../../context/ShopContext';

export default function AdminSettingsPage() {
  const toast = useToast();
  const { updateShopInfo } = useShop();
  const [form, setForm] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    api
      .get('/admin/settings')
      .then((res) => setForm(res.data))
      .catch((err) => toast.error(getErrorMessage(err)));
  }, [toast]);

  if (!form) return <LoadingSpinner label="Loading shop settings..." />;

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const res = await api.put('/admin/settings', {
        shopName: form.shopName,
        address: form.address,
        phone: form.phone || null,
        exciseLicenseNo: form.exciseLicenseNo || null,
        taxId: form.taxId || null,
        taxRatePercent: Number(form.taxRatePercent),
        invoicePrefix: form.invoicePrefix,
        defaultLowStockThreshold: Number(form.defaultLowStockThreshold),
      });
      setForm(res.data);
      updateShopInfo(res.data.shopName, res.data.address);
      toast.success('Shop settings saved.');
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
          <h2>Shop Settings</h2>
          <p>Printed on every customer PDF receipt and used for inclusive MRP tax breakdown calculations.</p>
        </div>
      </div>

      <div className="card" style={{ maxWidth: 760 }}>
        <form onSubmit={handleSave} className="form-grid">
          <div className="field">
            <label>Shop Name *</label>
            <input type="text" className="input" value={form.shopName || ''} onChange={(e) => setForm({ ...form, shopName: e.target.value })} required />
          </div>
          <div className="field">
            <label>Contact Phone</label>
            <input type="text" className="input" value={form.phone || ''} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          </div>
          <div className="field full">
            <label>Shop Address *</label>
            <input type="text" className="input" value={form.address || ''} onChange={(e) => setForm({ ...form, address: e.target.value })} required />
          </div>
          <div className="field">
            <label>Excise License No.</label>
            <input type="text" className="input" value={form.exciseLicenseNo || ''} onChange={(e) => setForm({ ...form, exciseLicenseNo: e.target.value })} />
          </div>
          <div className="field">
            <label>Tax / GST / VAT ID</label>
            <input type="text" className="input" value={form.taxId || ''} onChange={(e) => setForm({ ...form, taxId: e.target.value })} />
          </div>
          <div className="field">
            <label>Included Tax Rate % (for MRP breakdown, 0 = hide split)</label>
            <input
              type="number"
              step="0.01"
              min="0"
              max="99.99"
              className="input"
              value={form.taxRatePercent ?? 0}
              onChange={(e) => setForm({ ...form, taxRatePercent: e.target.value })}
              required
            />
          </div>
          <div className="field">
            <label>Invoice Number Prefix *</label>
            <input type="text" className="input" value={form.invoicePrefix || ''} onChange={(e) => setForm({ ...form, invoicePrefix: e.target.value })} maxLength={15} required />
          </div>
          <div className="field">
            <label>Default Low-Stock Threshold (bottles) *</label>
            <input
              type="number"
              min="0"
              className="input"
              value={form.defaultLowStockThreshold ?? 5}
              onChange={(e) => setForm({ ...form, defaultLowStockThreshold: e.target.value })}
              required
            />
          </div>

          <div className="field full">
            <div className="notice notice-warning">
              MRP Pricing Rule: Customer always pays the exact printed MRP. When Tax Rate % is above 0,
              receipts back-calculate the taxable base and included tax inside the MRP without adding anything extra.
            </div>
          </div>

          <div className="field full" style={{ flexDirection: 'row', justifyContent: 'flex-end' }}>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving...' : 'Save Settings'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
