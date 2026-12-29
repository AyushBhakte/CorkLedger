import { useCallback, useEffect, useMemo, useState } from 'react';
import { Camera, Plus, Printer, QrCode, Search, X } from 'lucide-react';
import api, { getErrorMessage } from '../../api/client';
import { ConfirmDialog, LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import QrScannerModal from '../../components/QrScannerModal';
import { useToast } from '../../context/ToastContext';
import { CATEGORIES, formatDateTime, formatINR } from '../../utils/format';

function AuthorizedQrImg({ bottleId, alt }) {
  const [src, setSrc] = useState('');
  useEffect(() => {
    let active = true;
    let url = '';
    api
      .get(`/admin/bottles/${bottleId}/qr-image`, { params: { size: 220 }, responseType: 'blob' })
      .then((res) => {
        if (!active) return;
        url = URL.createObjectURL(res.data);
        setSrc(url);
      })
      .catch(() => {});
    return () => {
      active = false;
      if (url) URL.revokeObjectURL(url);
    };
  }, [bottleId]);
  if (!src) return <div style={{ width: 140, height: 140, margin: '0 auto 8px', background: '#f2eeea' }} />;
  return <img src={src} alt={alt} />;
}

export default function AdminBottlesPage() {
  const toast = useToast();
  const [tab, setTab] = useState('single');
  const [brands, setBrands] = useState([]);
  const [products, setProducts] = useState([]);
  const [bottles, setBottles] = useState([]);
  const [loading, setLoading] = useState(true);

  // Shared Brand -> Product selector for fast monthly restocking
  const [selectedBrandId, setSelectedBrandId] = useState('');
  const [selectedProductId, setSelectedProductId] = useState('');

  // Filters for bottle table
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [sourceFilter, setSourceFilter] = useState('');

  // Single QR registration
  const [singleQr, setSingleQr] = useState('');
  const [singleNote, setSingleNote] = useState('');
  const [qrCheck, setQrCheck] = useState(null);
  const [autoRegisterOnScan, setAutoRegisterOnScan] = useState(false);

  // Scanner modal
  const [scannerOpen, setScannerOpen] = useState(false);
  const [scannerTarget, setScannerTarget] = useState('single');
  const [lastScanMsg, setLastScanMsg] = useState(null);

  // Bulk QR registration
  const [bulkText, setBulkText] = useState('');
  const [bulkNote, setBulkNote] = useState('');

  // Shop-generated QR stickers
  const [genQty, setGenQty] = useState(5);
  const [genNote, setGenNote] = useState('');
  const [stickerPreview, setStickerPreview] = useState([]);

  // Quick-Add modals (never leave the QR page!)
  const [brandModalOpen, setBrandModalOpen] = useState(false);
  const [brandForm, setBrandForm] = useState({ name: '', description: '' });
  const [productModalOpen, setProductModalOpen] = useState(false);
  const [productForm, setProductForm] = useState({
    brandId: '',
    name: '',
    category: 'WINE',
    volumeMl: 750,
    purchasePrice: '',
    mrpPrice: '',
  });

  const [submitting, setSubmitting] = useState(false);
  const [damageTarget, setDamageTarget] = useState(null);
  const [qrModalBottle, setQrModalBottle] = useState(null);

  const loadCatalog = useCallback((preferBrandId = null, preferProductId = null) => {
    Promise.all([
      api.get('/admin/brands', { params: { status: 'ACTIVE' } }),
      api.get('/admin/products', { params: { status: 'ACTIVE' } }),
    ])
      .then(([bRes, pRes]) => {
        const bList = bRes.data;
        const pList = pRes.data;
        setBrands(bList);
        setProducts(pList);

        if (preferProductId) {
          const match = pList.find((p) => String(p.id) === String(preferProductId));
          if (match) {
            setSelectedBrandId(String(match.brandId));
            setSelectedProductId(String(match.id));
            return;
          }
        }
        if (preferBrandId) {
          setSelectedBrandId(String(preferBrandId));
          const firstForBrand = pList.find((p) => String(p.brandId) === String(preferBrandId));
          setSelectedProductId(firstForBrand ? String(firstForBrand.id) : '');
          return;
        }
        setSelectedBrandId((prev) => {
          if (prev && bList.some((b) => String(b.id) === prev)) return prev;
          return '';
        });
        setSelectedProductId((prev) => {
          if (prev && pList.some((p) => String(p.id) === prev)) return prev;
          return pList.length > 0 ? String(pList[0].id) : '';
        });
      })
      .catch((err) => toast.error(getErrorMessage(err)));
  }, [toast]);

  useEffect(() => {
    loadCatalog();
  }, [loadCatalog]);

  const filteredProducts = useMemo(() => {
    if (!selectedBrandId) return products;
    return products.filter((p) => String(p.brandId) === selectedBrandId);
  }, [products, selectedBrandId]);

  const handleBrandChange = (newBrandId) => {
    setSelectedBrandId(newBrandId);
    const matches = newBrandId
      ? products.filter((p) => String(p.brandId) === newBrandId)
      : products;
    setSelectedProductId(matches.length > 0 ? String(matches[0].id) : '');
  };

  const loadBottles = useCallback(() => {
    setLoading(true);
    api
      .get('/admin/bottles', {
        params: {
          search: search.trim() || undefined,
          status: statusFilter || undefined,
          qrSource: sourceFilter || undefined,
        },
      })
      .then((res) => setBottles(res.data))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [search, statusFilter, sourceFilter, toast]);

  useEffect(() => {
    const t = setTimeout(loadBottles, 200);
    return () => clearTimeout(t);
  }, [loadBottles]);

  const checkQrAvailability = async (code) => {
    if (!code.trim()) return null;
    try {
      const res = await api.get('/admin/bottles/check-qr', { params: { qr: code.trim() } });
      setQrCheck(res.data);
      if (res.data.exists) {
        toast.warning('This bottle is already registered');
      }
      return res.data;
    } catch (err) {
      toast.error(getErrorMessage(err));
      return null;
    }
  };

  const registerOne = async (qrCode, note = '') => {
    await api.post('/admin/bottles', {
      productId: Number(selectedProductId),
      qrCode: qrCode.trim(),
      note: note.trim() || null,
    });
    loadBottles();
  };

  const bulkLines = useMemo(
    () => bulkText.split(/\r?\n/).map((l) => l.trim()).filter(Boolean),
    [bulkText]
  );

  const handleScanned = async (code) => {
    if (scannerTarget === 'bulk') {
      const currentLines = bulkText.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
      if (currentLines.includes(code)) {
        setLastScanMsg({ type: 'warning', text: `Already in list (skipped): ${code}` });
        toast.warning(`Already in batch: ${code}`);
        return;
      }
      try {
        const check = await api.get('/admin/bottles/check-qr', { params: { qr: code } });
        if (check.data.exists) {
          setLastScanMsg({ type: 'error', text: `Already registered in shop: ${code}` });
          toast.warning(`Already registered: ${code}`);
          return;
        }
      } catch {
        // Still allow user to inspect on submit
      }
      setBulkText((prev) => (prev.trim() ? `${prev.trim()}\n${code}` : code));
      setLastScanMsg({ type: 'success', text: `Added: ${code}` });
      toast.success(`Added QR: ${code}`);
      return;
    }

    // Single mode
    if (autoRegisterOnScan && selectedProductId) {
      try {
        await registerOne(code, singleNote);
        setLastScanMsg({ type: 'success', text: `Registered: ${code}` });
        toast.success(`Registered bottle: ${code}`);
        setSingleQr('');
        setQrCheck(null);
      } catch (err) {
        const msg = getErrorMessage(err);
        setLastScanMsg({ type: 'error', text: msg });
        toast.error(msg);
      }
      return;
    }

    setScannerOpen(false);
    setSingleQr(code);
    checkQrAvailability(code);
  };

  const submitSingle = async (e) => {
    e.preventDefault();
    if (!selectedProductId) {
      toast.error('Please select or add a product first.');
      return;
    }
    setSubmitting(true);
    try {
      await registerOne(singleQr, singleNote);
      toast.success('Bottle registered successfully.');
      setSingleQr('');
      setSingleNote('');
      setQrCheck(null);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const submitBulk = async (e) => {
    e.preventDefault();
    if (!selectedProductId) {
      toast.error('Please select or add a product first.');
      return;
    }
    if (bulkLines.length === 0) {
      toast.error('Scan or enter at least one QR code (one per line).');
      return;
    }
    setSubmitting(true);
    try {
      const res = await api.post('/admin/bottles/bulk', {
        productId: Number(selectedProductId),
        qrCodes: bulkLines,
        note: bulkNote.trim() || null,
      });
      toast.success(`Registered ${res.data.length} unique bottles.`);
      setBulkText('');
      setBulkNote('');
      loadBottles();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const submitGenerate = async (e) => {
    e.preventDefault();
    if (!selectedProductId) {
      toast.error('Please select or add a product first.');
      return;
    }
    setSubmitting(true);
    try {
      const res = await api.post('/admin/bottles/generate', {
        productId: Number(selectedProductId),
        quantity: Number(genQty),
        note: genNote.trim() || null,
      });
      setStickerPreview(res.data);
      toast.success(`Generated ${res.data.length} unique shop QR stickers.`);
      setGenNote('');
      loadBottles();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleQuickAddBrand = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await api.post('/admin/brands', brandForm);
      toast.success(`Brand "${res.data.name}" added.`);
      setBrandModalOpen(false);
      setBrandForm({ name: '', description: '' });
      loadCatalog(res.data.id, null);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const openQuickProductModal = () => {
    setProductForm({
      brandId: selectedBrandId || (brands[0] ? String(brands[0].id) : ''),
      name: '',
      category: 'WINE',
      volumeMl: 750,
      purchasePrice: '',
      mrpPrice: '',
    });
    setProductModalOpen(true);
  };

  const handleQuickAddProduct = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await api.post('/admin/products', {
        brandId: Number(productForm.brandId),
        name: productForm.name.trim(),
        category: productForm.category,
        volumeMl: Number(productForm.volumeMl),
        purchasePrice: Number(productForm.purchasePrice),
        mrpPrice: Number(productForm.mrpPrice),
      });
      toast.success(`Product "${res.data.name}" added & selected!`);
      setProductModalOpen(false);
      loadCatalog(res.data.brandId, res.data.id);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const confirmMarkDamaged = async () => {
    try {
      await api.patch(`/admin/bottles/${damageTarget.id}/damaged`, { note: 'Marked damaged by Admin' });
      toast.success('Bottle marked as DAMAGED.');
      setDamageTarget(null);
      loadBottles();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header no-print">
        <div>
          <h2>Physical Bottles &amp; QR Registration</h2>
          <p>Select a brand once (add new brands/products inline if needed), then scan single or whole crates continuously.</p>
        </div>
      </div>

      <div className="card no-print" style={{ marginBottom: 20 }}>
        {/* Shared Brand -> Product Picker (persists across scans & tabs!) */}
        <div
          style={{
            background: 'var(--bg-subtle)',
            border: '1px solid var(--border)',
            borderRadius: 'var(--radius-sm)',
            padding: 14,
            marginBottom: 16,
          }}
        >
          <div className="form-grid" style={{ alignItems: 'end' }}>
            <div className="field">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <label>Brand (set once for a delivery)</label>
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  style={{ padding: '2px 6px', color: 'var(--accent)' }}
                  onClick={() => setBrandModalOpen(true)}
                >
                  <Plus size={13} /> New Brand
                </button>
              </div>
              <select
                className="select"
                value={selectedBrandId}
                onChange={(e) => handleBrandChange(e.target.value)}
              >
                <option value="">All Brands ({brands.length})</option>
                {brands.map((b) => (
                  <option key={b.id} value={b.id}>{b.name}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <label>Product / Bottle SKU *</label>
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  style={{ padding: '2px 6px', color: 'var(--accent)' }}
                  onClick={openQuickProductModal}
                  disabled={brands.length === 0}
                >
                  <Plus size={13} /> New Product
                </button>
              </div>
              <select
                className="select"
                value={selectedProductId}
                onChange={(e) => setSelectedProductId(e.target.value)}
                required
              >
                {filteredProducts.length === 0 ? (
                  <option value="">No active products yet — click + New Product</option>
                ) : (
                  filteredProducts.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.brandName} — {p.name} ({p.volumeMl}ml · {formatINR(p.mrpPrice)})
                    </option>
                  ))
                )}
              </select>
            </div>
          </div>

          {brands.length === 0 && (
            <div className="notice notice-warning" style={{ marginTop: 12 }}>
              Start by clicking <strong>+ New Brand</strong> above (you only need to add each brand once).
            </div>
          )}
          {brands.length > 0 && filteredProducts.length === 0 && (
            <div className="notice notice-warning" style={{ marginTop: 12 }}>
              No products under this brand yet. Click <strong>+ New Product</strong> above to add one in seconds.
            </div>
          )}
        </div>

        <div className="tabs">
          <button type="button" className={`tab-btn ${tab === 'single' ? 'active' : ''}`} onClick={() => setTab('single')}>
            Scan Single QR
          </button>
          <button type="button" className={`tab-btn ${tab === 'bulk' ? 'active' : ''}`} onClick={() => setTab('bulk')}>
            Bulk / Continuous Scan
          </button>
          <button type="button" className={`tab-btn ${tab === 'generate' ? 'active' : ''}`} onClick={() => setTab('generate')}>
            Generate Shop Stickers
          </button>
        </div>

        {tab === 'single' && (
          <form onSubmit={submitSingle} className="form-grid">
            <div className="field">
              <label>Bottle QR Code *</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="text"
                  className="input"
                  placeholder="Scan or type QR..."
                  value={singleQr}
                  onChange={(e) => {
                    setSingleQr(e.target.value);
                    setQrCheck(null);
                  }}
                  required
                />
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => {
                    setLastScanMsg(null);
                    setScannerTarget('single');
                    setScannerOpen(true);
                  }}
                  title="Open camera scanner"
                >
                  <Camera size={16} />
                </button>
                <button type="button" className="btn btn-secondary" onClick={() => checkQrAvailability(singleQr)}>
                  Check
                </button>
              </div>
            </div>
            <div className="field">
              <label>Note (optional)</label>
              <input
                type="text"
                className="input"
                placeholder="Batch / supplier ref"
                value={singleNote}
                onChange={(e) => setSingleNote(e.target.value)}
              />
            </div>

            <div className="field full" style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer', color: 'var(--text-primary)' }}>
                <input
                  type="checkbox"
                  checked={autoRegisterOnScan}
                  onChange={(e) => setAutoRegisterOnScan(e.target.checked)}
                />
                Fast Restock: auto-register immediately on camera scan
              </label>

              <button
                type="submit"
                className="btn btn-primary"
                disabled={submitting || qrCheck?.exists || !selectedProductId}
              >
                {submitting ? 'Registering...' : 'Register Bottle'}
              </button>
            </div>

            {qrCheck && (
              <div className="field full">
                <div className={`notice ${qrCheck.exists ? 'notice-error' : 'notice-success'}`}>
                  {qrCheck.message}
                </div>
              </div>
            )}
          </form>
        )}

        {tab === 'bulk' && (
          <form onSubmit={submitBulk} className="form-grid">
            <div className="field full">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                <label>Unique QR Codes ({bulkLines.length} ready — one per line) *</label>
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  disabled={!selectedProductId}
                  onClick={() => {
                    setLastScanMsg(null);
                    setScannerTarget('bulk');
                    setScannerOpen(true);
                  }}
                >
                  <Camera size={14} /> Continuous Camera Scan
                </button>
              </div>
              <textarea
                className="textarea mono"
                style={{ minHeight: 120 }}
                placeholder={'QR-BATCH-001\nQR-BATCH-002\nQR-BATCH-003'}
                value={bulkText}
                onChange={(e) => setBulkText(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label>Note (optional)</label>
              <input
                type="text"
                className="input"
                placeholder="Monthly delivery / crate ref"
                value={bulkNote}
                onChange={(e) => setBulkNote(e.target.value)}
              />
            </div>
            <div className="field" style={{ justifyContent: 'flex-end', alignItems: 'flex-end' }}>
              <button type="submit" className="btn btn-primary" disabled={submitting || !selectedProductId}>
                {submitting ? 'Validating & Saving...' : `Register ${bulkLines.length || ''} Bottles`}
              </button>
            </div>
          </form>
        )}

        {tab === 'generate' && (
          <form onSubmit={submitGenerate} className="form-grid">
            <div className="field">
              <label>Number of Bottles (without printed QR) *</label>
              <input
                type="number"
                min="1"
                max="500"
                className="input"
                value={genQty}
                onChange={(e) => setGenQty(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label>Note (optional)</label>
              <input
                type="text"
                className="input"
                placeholder="Shelf label batch"
                value={genNote}
                onChange={(e) => setGenNote(e.target.value)}
              />
            </div>
            <div className="field full" style={{ flexDirection: 'row', justifyContent: 'flex-end' }}>
              <button type="submit" className="btn btn-primary" disabled={submitting || !selectedProductId}>
                <QrCode size={15} /> {submitting ? 'Generating...' : 'Generate Unique QR Stickers'}
              </button>
            </div>
          </form>
        )}
      </div>

      {stickerPreview.length > 0 && (
        <div className="card" style={{ marginBottom: 20 }}>
          <div className="card-header no-print">
            <h3 className="card-title">Printable QR Stickers ({stickerPreview.length})</h3>
            <div className="btn-group">
              <button type="button" className="btn btn-primary btn-sm" onClick={() => window.print()}>
                <Printer size={14} /> Print Stickers
              </button>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setStickerPreview([])}>
                Clear
              </button>
            </div>
          </div>
          <div className="sticker-grid">
            {stickerPreview.map((b) => (
              <div key={b.id} className="sticker-card">
                <div style={{ fontSize: 11.5, fontWeight: 600, marginBottom: 4 }}>
                  {b.brandName} · {b.volumeMl}ml
                </div>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginBottom: 6 }}>
                  {b.productName} ({formatINR(b.mrpPrice)})
                </div>
                <AuthorizedQrImg bottleId={b.id} alt={b.qrCode} />
                <div className="sticker-code">{b.qrCode}</div>
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="toolbar no-print">
        <div className="search-box">
          <Search size={15} />
          <input
            type="text"
            className="input"
            placeholder="Search QR code, brand or product..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select className="select" style={{ width: 150 }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
          <option value="">All Status</option>
          <option value="AVAILABLE">Available</option>
          <option value="SOLD">Sold</option>
          <option value="DAMAGED">Damaged</option>
        </select>
        <select className="select" style={{ width: 180 }} value={sourceFilter} onChange={(e) => setSourceFilter(e.target.value)}>
          <option value="">All QR Sources</option>
          <option value="MANUFACTURER">Manufacturer QR</option>
          <option value="SHOP_GENERATED">Shop Generated</option>
        </select>
      </div>

      <div className="card-tight no-print">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>QR Code</th>
                  <th>Product</th>
                  <th className="right">MRP</th>
                  <th>QR Source</th>
                  <th>Status</th>
                  <th>Added</th>
                  <th className="right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {bottles.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="table-empty">
                      No physical bottles registered yet.
                    </td>
                  </tr>
                ) : (
                  bottles.map((b) => (
                    <tr key={b.id}>
                      <td className="mono">{b.qrCode}</td>
                      <td>
                        <div style={{ fontWeight: 500 }}>{b.productName}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                          {b.brandName} · {b.volumeMl}ml
                        </div>
                      </td>
                      <td className="right tabular">{formatINR(b.mrpPrice)}</td>
                      <td><StatusBadge value={b.qrSource} /></td>
                      <td><StatusBadge value={b.status} /></td>
                      <td style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{formatDateTime(b.createdAt)}</td>
                      <td className="right">
                        <div className="btn-group" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setQrModalBottle(b)}>
                            <QrCode size={13} /> Sticker
                          </button>
                          {b.status === 'AVAILABLE' && (
                            <button type="button" className="btn btn-secondary btn-sm" onClick={() => setDamageTarget(b)}>
                              Damaged
                            </button>
                          )}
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

      <QrScannerModal
        open={scannerOpen}
        title={
          scannerTarget === 'bulk'
            ? 'Bulk / Continuous Scan'
            : autoRegisterOnScan
            ? 'Fast Auto-Register Scan'
            : 'Scan Bottle QR Code'
        }
        continuous={scannerTarget === 'bulk' || autoRegisterOnScan}
        scannedCount={scannerTarget === 'bulk' ? bulkLines.length : bottles.length}
        scannedSummary={scannerTarget === 'bulk' ? 'Review list & click Register after Done' : ''}
        scannedItems={
          scannerTarget === 'bulk'
            ? bulkLines.map((qr) => ({ key: qr, label: qr }))
            : []
        }
        onRemoveItem={
          scannerTarget === 'bulk'
            ? (qr) => setBulkText((prev) => prev.split(/\r?\n/).map((l) => l.trim()).filter((l) => l && l !== qr).join('\n'))
            : undefined
        }
        lastFeedback={lastScanMsg}
        onScan={handleScanned}
        onClose={() => setScannerOpen(false)}
      />

      {/* Quick Add Brand Modal */}
      {brandModalOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 440 }}>
            <div className="modal-header">
              <h3>Quick Add Brand</h3>
              <button type="button" className="btn-ghost" onClick={() => setBrandModalOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleQuickAddBrand}>
              <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div className="field">
                  <label>Brand Name *</label>
                  <input
                    type="text"
                    className="input"
                    value={brandForm.name}
                    onChange={(e) => setBrandForm({ ...brandForm, name: e.target.value })}
                    required
                    autoFocus
                  />
                </div>
                <div className="field">
                  <label>Description (optional)</label>
                  <input
                    type="text"
                    className="input"
                    value={brandForm.description}
                    onChange={(e) => setBrandForm({ ...brandForm, description: e.target.value })}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setBrandModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>Add Brand</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Quick Add Product Modal */}
      {productModalOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal modal-lg">
            <div className="modal-header">
              <h3>Quick Add Product</h3>
              <button type="button" className="btn-ghost" onClick={() => setProductModalOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleQuickAddProduct}>
              <div className="modal-body form-grid">
                <div className="field">
                  <label>Brand *</label>
                  <select
                    className="select"
                    value={productForm.brandId}
                    onChange={(e) => setProductForm({ ...productForm, brandId: e.target.value })}
                    required
                  >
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
                    value={productForm.name}
                    onChange={(e) => setProductForm({ ...productForm, name: e.target.value })}
                    required
                    autoFocus
                  />
                </div>
                <div className="field">
                  <label>Category *</label>
                  <select
                    className="select"
                    value={productForm.category}
                    onChange={(e) => setProductForm({ ...productForm, category: e.target.value })}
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
                    value={productForm.volumeMl}
                    onChange={(e) => setProductForm({ ...productForm, volumeMl: e.target.value })}
                    required
                  />
                </div>
                <div className="field">
                  <label>Purchase Cost (INR) *</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    className="input"
                    value={productForm.purchasePrice}
                    onChange={(e) => setProductForm({ ...productForm, purchasePrice: e.target.value })}
                    required
                  />
                </div>
                <div className="field">
                  <label>MRP Price (INR, Tax-Inclusive) *</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    className="input"
                    value={productForm.mrpPrice}
                    onChange={(e) => setProductForm({ ...productForm, mrpPrice: e.target.value })}
                    required
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setProductModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>Add &amp; Select Product</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {qrModalBottle && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 340 }}>
            <div className="modal-header">
              <h3>QR Label</h3>
              <button type="button" className="btn-ghost" onClick={() => setQrModalBottle(null)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body" style={{ textAlign: 'center' }}>
              <div style={{ fontWeight: 600, marginBottom: 4 }}>
                {qrModalBottle.brandName} — {qrModalBottle.productName}
              </div>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginBottom: 14 }}>
                {qrModalBottle.volumeMl}ml · {formatINR(qrModalBottle.mrpPrice)}
              </div>
              <AuthorizedQrImg bottleId={qrModalBottle.id} alt={qrModalBottle.qrCode} />
              <div className="sticker-code" style={{ marginTop: 8 }}>{qrModalBottle.qrCode}</div>
            </div>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(damageTarget)}
        title="Mark Bottle as Damaged?"
        message={`Mark QR "${damageTarget?.qrCode}" as DAMAGED? It will be removed from sellable inventory and logged in stock movements.`}
        confirmText="Mark Damaged"
        danger
        onConfirm={confirmMarkDamaged}
        onCancel={() => setDamageTarget(null)}
      />
    </div>
  );
}
