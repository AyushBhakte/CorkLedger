import { useEffect, useRef, useState } from 'react';
import { BrowserMultiFormatReader } from '@zxing/browser';
import { Camera, CheckCircle2, X } from 'lucide-react';

function playBeep(ok = true) {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = ok ? 'sine' : 'square';
    osc.frequency.value = ok ? 920 : 280;
    gain.gain.value = 0.06;
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + (ok ? 0.09 : 0.16));
    osc.onended = () => ctx.close().catch(() => {});
  } catch {
    // Ignore audio restrictions
  }
}

export default function QrScannerModal({
  open,
  title = 'Scan Bottle QR Code',
  continuous = false,
  scannedCount = 0,
  scannedSummary = '',
  scannedItems = [],
  onRemoveItem,
  lastFeedback = null,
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
        if (controls) {
          controlsRef.current = controls;
          if (cancelled) {
            try {
              controls.stop();
            } catch {
              // Already stopped
            }
            return;
          }
        }
        if (cancelled) return;
        if (result) {
          const text = result.getText()?.trim();
          const now = Date.now();
          const isSameRecent =
            text === lastScanRef.current.code && now - lastScanRef.current.time < 2200;
          if (text && !isSameRecent) {
            lastScanRef.current = { code: text, time: now };
            playBeep(true);
            if (!continuous && controlsRef.current) {
              try {
                controlsRef.current.stop();
              } catch {
                // Ignore
              }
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

  const feedbackText = typeof lastFeedback === 'string' ? lastFeedback : lastFeedback?.text || '';
  const feedbackType = typeof lastFeedback === 'string' ? 'success' : lastFeedback?.type || 'success';

  const submitManual = (e) => {
    e.preventDefault();
    const code = manualQr.trim();
    if (!code) return;
    playBeep(true);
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
      <div className="modal" style={{ maxWidth: 500 }}>
        <div className="modal-header">
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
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

        <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div className="scanner-box">
            <video ref={videoRef} muted playsInline />
          </div>

          {continuous && (
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 6 }}>
              <span>Keep showing bottles — camera stays open until you click <strong>Done</strong>.</span>
              {scannedSummary && <strong style={{ color: 'var(--accent)' }}>{scannedSummary}</strong>}
            </div>
          )}

          {feedbackText && (
            <div className={`notice notice-${feedbackType === 'error' ? 'error' : feedbackType === 'warning' ? 'warning' : 'success'}`}>
              {feedbackText}
            </div>
          )}
          {error && <div className="notice notice-warning">{error}</div>}

          <form onSubmit={submitManual} style={{ display: 'flex', gap: 8 }}>
            <input
              type="text"
              className="input mono"
              placeholder={continuous ? 'Or type/USB-scan and press Enter...' : 'Or enter / scan QR code manually...'}
              value={manualQr}
              onChange={(e) => setManualQr(e.target.value)}
            />
            <button type="submit" className="btn btn-secondary">
              {continuous ? 'Add' : 'Use Code'}
            </button>
          </form>

          {continuous && scannedItems.length > 0 && (
            <div
              style={{
                maxHeight: 130,
                overflowY: 'auto',
                border: '1px solid var(--border)',
                borderRadius: 'var(--radius-sm)',
                padding: 8,
                background: 'var(--bg-subtle)',
                display: 'flex',
                flexDirection: 'column',
                gap: 5,
              }}
            >
              {scannedItems.slice().reverse().map((it) => (
                <div
                  key={it.key}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: 8,
                    fontSize: 12.5,
                    background: '#fff',
                    border: '1px solid var(--border)',
                    borderRadius: 8,
                    padding: '4px 8px',
                  }}
                >
                  <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {it.label}
                  </span>
                  {onRemoveItem && (
                    <button
                      type="button"
                      className="btn-ghost"
                      style={{ padding: 2 }}
                      onClick={() => onRemoveItem(it.key)}
                      aria-label="Remove scanned item"
                    >
                      <X size={13} />
                    </button>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>

        {continuous && (
          <div className="modal-footer">
            <button type="button" className="btn btn-primary" style={{ width: '100%' }} onClick={onClose}>
              <CheckCircle2 size={16} />
              Done ({scannedCount} {scannedCount === 1 ? 'item' : 'items'})
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
