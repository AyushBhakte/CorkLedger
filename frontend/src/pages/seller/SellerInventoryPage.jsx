import { useCallback, useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { LoadingSpinner } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { formatINR } from '../../utils/format';

export default function SellerInventoryPage() {
  const toast = useToast();
  const [tab, setTab] = useState('product');
  const [search, setSearch] = useState('');
  const [byBrand, setByBrand] = useState([]);
  const [byProduct, setByProduct] = useState([]);
  const [loading, setLoading] = useState(true);

  const loadStock = useCallback(() => {
    setLoading(true);
    Promise.all([
      api.get('/seller/inventory/by-brand'),
      api.get('/seller/inventory/by-product', { params: { search: search.trim() || undefined } }),
    ])
      .then(([bRes, pRes]) => {
        setByBrand(bRes.data);
        setByProduct(pRes.data);
      })
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [search, toast]);

  useEffect(() => {
    const t = setTimeout(loadStock, 200);
    return () => clearTimeout(t);
  }, [loadStock]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Available Stock (Read-Only)</h2>
          <p>View live shelf availability and printed MRP. Only the shop owner can register or modify stock.</p>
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
        </div>
        {tab === 'product' && (
          <div className="search-box">
            <Search size={15} />
            <input
              type="text"
              className="input"
              placeholder="Search brand or product..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
        )}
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
                  <th className="right">Available Bottles</th>
                </tr>
              </thead>
              <tbody>
                {byBrand.length === 0 ? (
                  <tr><td colSpan={2} className="table-empty">No stock available yet.</td></tr>
                ) : (
                  byBrand.map((b) => (
                    <tr key={b.brandId}>
                      <td style={{ fontWeight: 600 }}>{b.brandName}</td>
                      <td className="right tabular">
                        <span className={`badge ${b.availableCount > 0 ? 'badge-success' : 'badge-danger'}`}>
                          {b.availableCount}
                        </span>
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
                  <th>Product</th>
                  <th>Category</th>
                  <th className="right">Size</th>
                  <th className="right">MRP</th>
                  <th className="right">Available</th>
                </tr>
              </thead>
              <tbody>
                {byProduct.length === 0 ? (
                  <tr><td colSpan={5} className="table-empty">No matching products.</td></tr>
                ) : (
                  byProduct.map((p) => (
                    <tr key={p.id}>
                      <td>
                        <div style={{ fontWeight: 600 }}>{p.name}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{p.brandName}</div>
                      </td>
                      <td>{p.category}</td>
                      <td className="right tabular">{p.volumeMl} ml</td>
                      <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(p.mrpPrice)}</td>
                      <td className="right tabular">
                        <span className={`badge ${p.availableQuantity === 0 ? 'badge-danger' : p.lowStock ? 'badge-warning' : 'badge-success'}`}>
                          {p.availableQuantity}
                        </span>
                      </td>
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
