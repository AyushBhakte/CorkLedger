import { useCallback, useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatDateTime, formatINR } from '../../utils/format';

export default function AdminInventoryPage() {
  const toast = useToast();
  const [tab, setTab] = useState('product');
  const [summary, setSummary] = useState({ available: 0, sold: 0, damaged: 0, total: 0 });
  const [byBrand, setByBrand] = useState([]);
  const [byProduct, setByProduct] = useState([]);
  const [lowStock, setLowStock] = useState([]);
  const [movements, setMovements] = useState([]);
  const [loading, setLoading] = useState(true);

  const [search, setSearch] = useState('');
  const [movementType, setMovementType] = useState('');

  const loadData = useCallback(() => {
    setLoading(true);
    const promises = [
      api.get('/admin/inventory/summary'),
      api.get('/admin/inventory/by-brand'),
      api.get('/admin/inventory/by-product', { params: { search: search.trim() || undefined } }),
      api.get('/admin/inventory/low-stock'),
      api.get('/admin/inventory/movements', {
        params: {
          type: movementType || undefined,
          search: search.trim() || undefined,
        },
      }),
    ];
    Promise.all(promises)
      .then(([sumRes, brRes, prRes, lowRes, mvRes]) => {
        setSummary(sumRes.data);
        setByBrand(brRes.data);
        setByProduct(prRes.data);
        setLowStock(lowRes.data);
        setMovements(mvRes.data);
      })
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [search, movementType, toast]);

  useEffect(() => {
    const t = setTimeout(loadData, 200);
    return () => clearTimeout(t);
  }, [loadData]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Inventory &amp; Stock Movements</h2>
          <p>Real-time bottle counts grouped by brand and product, plus immutable audit logs.</p>
        </div>
      </div>

      <div className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-label">Total Physical Bottles</div>
          <div className="kpi-value">{summary.total}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Available For Sale</div>
          <div className="kpi-value" style={{ color: 'var(--success)' }}>{summary.available}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Sold Bottles</div>
          <div className="kpi-value">{summary.sold}</div>
        </div>
        <div className={`kpi-card ${lowStock.length > 0 ? 'alert' : ''}`}>
          <div className="kpi-label">Low-Stock Products</div>
          <div className="kpi-value">{lowStock.length}</div>
        </div>
      </div>

      <div className="toolbar" style={{ justifyContent: 'space-between' }}>
        <div className="tabs" style={{ marginBottom: 0 }}>
          <button type="button" className={`tab-btn ${tab === 'product' ? 'active' : ''}`} onClick={() => setTab('product')}>
            By Product
          </button>
          <button type="button" className={`tab-btn ${tab === 'brand' ? 'active' : ''}`} onClick={() => setTab('brand')}>
            By Brand
          </button>
          <button type="button" className={`tab-btn ${tab === 'low' ? 'active' : ''}`} onClick={() => setTab('low')}>
            Low Stock ({lowStock.length})
          </button>
          <button type="button" className={`tab-btn ${tab === 'movements' ? 'active' : ''}`} onClick={() => setTab('movements')}>
            Stock Movements
          </button>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {(tab === 'product' || tab === 'movements') && (
            <div className="search-box" style={{ minWidth: 200 }}>
              <Search size={15} />
              <input
                type="text"
                className="input"
                placeholder="Search product, brand or QR..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
          )}
          {tab === 'movements' && (
            <select className="select" style={{ width: 150 }} value={movementType} onChange={(e) => setMovementType(e.target.value)}>
              <option value="">All Types</option>
              <option value="STOCK_IN">Stock In</option>
              <option value="SALE">Sale</option>
              <option value="DAMAGED">Damaged</option>
              <option value="ADJUSTMENT">Adjustment</option>
            </select>
          )}
        </div>
      </div>

      <div className="card-tight">
        {loading ? (
          <LoadingSpinner />
        ) : tab === 'brand' ? (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Brand</th>
                  <th className="right">Available</th>
                  <th className="right">Sold</th>
                  <th className="right">Damaged</th>
                  <th className="right">Total</th>
                </tr>
              </thead>
              <tbody>
                {byBrand.length === 0 ? (
                  <tr><td colSpan={5} className="table-empty">No bottle inventory yet.</td></tr>
                ) : (
                  byBrand.map((b) => (
                    <tr key={b.brandId}>
                      <td style={{ fontWeight: 600 }}>{b.brandName}</td>
                      <td className="right tabular"><span className="badge badge-success">{b.availableCount}</span></td>
                      <td className="right tabular">{b.soldCount}</td>
                      <td className="right tabular">{b.damagedCount}</td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{b.totalCount}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        ) : tab === 'product' || tab === 'low' ? (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Product</th>
                  <th className="right">Size</th>
                  <th className="right">MRP</th>
                  <th className="right">Available</th>
                  <th className="right">Sold</th>
                  <th className="right">Min Threshold</th>
                  <th>Stock State</th>
                </tr>
              </thead>
              <tbody>
                {(tab === 'low' ? lowStock : byProduct).length === 0 ? (
                  <tr><td colSpan={7} className="table-empty">No matching products.</td></tr>
                ) : (
                  (tab === 'low' ? lowStock : byProduct).map((p) => (
                    <tr key={p.id}>
                      <td>
                        <div style={{ fontWeight: 600 }}>{p.name}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{p.brandName}</div>
                      </td>
                      <td className="right tabular">{p.volumeMl} ml</td>
                      <td className="right tabular">{formatINR(p.mrpPrice)}</td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{p.availableQuantity}</td>
                      <td className="right tabular">{p.soldQuantity}</td>
                      <td className="right tabular" style={{ color: 'var(--text-muted)' }}>{p.effectiveLowStockThreshold}</td>
                      <td>
                        {p.lowStock ? <span className="badge badge-warning">LOW STOCK</span> : <span className="badge badge-success">OK</span>}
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
                  <th>Date &amp; Time</th>
                  <th>Type</th>
                  <th>QR Code</th>
                  <th>Product</th>
                  <th>Invoice</th>
                  <th>By</th>
                  <th>Note</th>
                </tr>
              </thead>
              <tbody>
                {movements.length === 0 ? (
                  <tr><td colSpan={7} className="table-empty">No stock movements recorded yet.</td></tr>
                ) : (
                  movements.map((m) => (
                    <tr key={m.id}>
                      <td style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{formatDateTime(m.createdAt)}</td>
                      <td><StatusBadge value={m.movementType} /></td>
                      <td className="mono">{m.qrCode}</td>
                      <td>
                        <div style={{ fontWeight: 500 }}>{m.productName}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{m.brandName} · {m.volumeMl}ml</div>
                      </td>
                      <td className="mono">{m.invoiceNumber || '—'}</td>
                      <td>{m.performedByName}</td>
                      <td style={{ color: 'var(--text-secondary)', fontSize: 12.5 }}>{m.note || '—'}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
