import { Loader2 } from 'lucide-react';

export function LoadingSpinner({ label = 'Loading...' }) {
  return (
    <div className="loading-block">
      <Loader2 size={18} className="spin" />
      <span>{label}</span>
    </div>
  );
}

export function StatusBadge({ value }) {
  const v = String(value || '').toUpperCase();
  let cls = 'badge-neutral';
  if (
    v === 'ACTIVE' || v === 'AVAILABLE' || v === 'STOCK_IN' ||
    v === 'COMPLETED' || v === 'APPROVED' || v === 'PAID' ||
    v === 'RETURN_IN' || v === 'CANCEL_RESTORE'
  ) cls = 'badge-success';
  else if (
    v === 'SOLD' || v === 'SALE' || v === 'INACTIVE' || v === 'DAMAGED' ||
    v === 'CANCELLED' || v === 'REJECTED' || v === 'DAMAGED_RETURN'
  ) cls = 'badge-danger';
  else if (
    v === 'LOW' || v === 'SHOP_GENERATED' || v === 'ADJUSTMENT' ||
    v === 'PENDING' || v === 'PARTIALLY_RETURNED' || v === 'PARTIAL' || v === 'RETURNED'
  ) cls = 'badge-warning';
  else if (v === 'MANUFACTURER' || v === 'UPI' || v === 'CARD' || v === 'SPLIT' || v === 'BULK_BARCODE' || v === 'QR_UNIT') cls = 'badge-info';

  const label = v.replace(/_/g, ' ');
  return <span className={`badge ${cls}`}>{label}</span>;
}

export function ConfirmDialog({ open, title, message, confirmText = 'Confirm', danger = false, loading = false, onConfirm, onCancel }) {
  if (!open) return null;
  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal" style={{ maxWidth: 420 }}>
        <div className="modal-header">
          <h3>{title}</h3>
        </div>
        <div className="modal-body">
          <p style={{ margin: 0, color: 'var(--text-secondary)', lineHeight: 1.5 }}>{message}</p>
        </div>
        <div className="modal-footer">
          <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={loading}>
            Cancel
          </button>
          <button
            type="button"
            className={`btn ${danger ? 'btn-danger' : 'btn-primary'}`}
            onClick={onConfirm}
            disabled={loading}
          >
            {loading ? 'Processing...' : confirmText}
          </button>
        </div>
      </div>
    </div>
  );
}
