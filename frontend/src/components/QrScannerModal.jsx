import { useEffect, useRef, useState } from 'react';
import { BrowserMultiFormatReader } from '@zxing/browser';
import { Camera, X } from 'lucide-react';

export default function QrScannerModal({
  open,
  title = 'Scan Bottle QR Code',
  continuous = false,
  scannedCount = 0,
  lastFeedback = '',
  onScan,
  onClose,
}) {
  const videoRef = useRef(null);
  const controlsRef = useRef(null);
  const lastScanRef = useRef({ code: '', time: 0 });
  const onScanRef = useRef(onScan);
  const [error, setError] = useState('');
  const [manualQr, setManualQr] = useState('');

  useEffect(() => {
    onScanRef.current = onScan;
  }, [onScan]);

  useEffect(() => {
    if (!open) return undefined;
    setError('');
    setManualQr('');
    lastScanRef.current = { code: '', time: 0 };
    let cancelled = false;

    const reader = new BrowserMultiFormatReader();
    reader
      .decodeFromVideoDevice(undefined, videoRef.current, (result, err, controls) => {
        if (controls) controlsRef.current = controls;
        if (cancelled) return;
        if (result) {
          const text = result.getText()?.trim();
          const now = Date.now();
          const isSameRecent =
            text === lastScanRef.current.code && now - lastScanRef.current.time < 2200;
          if (text && !isSameRecent) {
            lastScanRef.current = { code: text, time: now };
            if (!continuous && controlsRef.current) {
              controlsRef.current.stop();
            }
            onScanRef.current(text);
          }
        }
        if (err && err.name !== 'NotFoundException') {
          // Ignore continuous frame-decode misses
        }
      })
      .catch((camErr) => {
        if (!cancelled) {
          setError(
            camErr?.message ||
              'Camera access unavailable. Allow camera permission (HTTPS/localhost) or type/scan via USB scanner below.'
          );
        }
      });

    return () => {
      cancelled = true;
      if (controlsRef.current) {
        try {
          controlsRef.current.stop();
        } catch {
          // Already stopped
        }
        controlsRef.current = null;
      }
    };
  }, [open, continuous]);

  if (!open) return null;

  const submitManual = (e) => {
    e.preventDefault();
    const code = manualQr.trim();
    if (!code) return;
    if (!continuous && controlsRef.current) {
      try {
        controlsRef.current.stop();
      } catch {
        // Ignore
      }
    }
    onScanRef.current(code);
    if (continuous) setManualQr('');
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal">
        <div className="modal-header">
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <Camera size={18} />
            {title}
            {continuous && (
              <span className="badge badge-info">{scannedCount} scanned</span>
            )}
          </h3>
          <button type="button" className="btn-ghost" onClick={onClose} aria-label="Close scanner">
            <X size={18} />
          </button>
        </div>
        <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div className="scanner-box">
            <video ref={videoRef} muted playsInline />
          </div>
          {continuous && (
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
              Continuous mode active — keep showing bottles one by one, then click <strong>Done</strong>.
            </div>
          )}
          {lastFeedback && <div className="notice notice-success">{lastFeedback}</div>}
          {error && <div className="notice notice-warning">{error}</div>}
          <form onSubmit={submitManual} style={{ display: 'flex', gap: 8 }}>
            <input
              type="text"
              className="input"
              placeholder="Or enter / scan QR code manually..."
              value={manualQr}
              onChange={(e) => setManualQr(e.target.value)}
            />
            <button type="submit" className="btn btn-primary">
              {continuous ? 'Add' : 'Use Code'}
            </button>
          </form>
        </div>
        {continuous && (
          <div className="modal-footer">
            <button type="button" className="btn btn-primary" onClick={onClose}>
              Done Scanning
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
